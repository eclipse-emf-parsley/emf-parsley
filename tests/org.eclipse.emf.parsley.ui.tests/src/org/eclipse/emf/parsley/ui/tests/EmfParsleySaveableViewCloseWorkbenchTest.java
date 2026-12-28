/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogs;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.resource.impl.URIHandlerImpl;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.Expectation;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForDefaultValidation;
import org.eclipse.emf.parsley.tests.models.testmodels.TestContainer;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsFactory;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage;
import org.eclipse.emf.parsley.tests.views.ViewsSaveableEditableTableView;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView;
import org.eclipse.emf.parsley.views.AbstractSaveableViewerView;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchCommandConstants;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.handlers.IHandlerService;
import org.junit.After;
import org.junit.Test;

/**
 * Exercises save and cancellation for contributed Parsley views using the default close policy.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableViewCloseWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String LIBRARY_ID = "org.eclipse.emf.parsley.tests.views.testsaveabletreeview";
	private static final String VALIDATION_ID = "org.eclipse.emf.parsley.tests.editabletable";
	private static final String OTHER_LIBRARY_VIEW_ID = "org.eclipse.emf.parsley.tests.views.libraryview";
	private static final String ORIGINAL_NAME = "My Library";
	private static final String EDITED_NAME = "Edited Library";
	private static final String VALID_VALUE = "Original valid value";
	private static final String FIXED_VALUE = "Corrected valid value";
	private static final String WRITE_FAILURE = "Fixture write failed before writing any bytes";
	private static final int TIMEOUT_MILLIS = 5000;
	private static final Expectation VALIDATION_ERRORS =
			new Expectation("Validation Errors", "Problems encountered during validation", "OK");

	private IFile file;
	private byte[] originalBytes;
	private AbstractSaveableViewerView view;
	private IViewReference reference;
	private Control viewer;
	private Resource resource;
	private BasicCommandStack stack;
	private final List<Command> edits = new ArrayList<>();
	private final List<Boolean> dirtyNotifications = new ArrayList<>();
	private int closeEvents;
	private final IPropertyListener dirtyListener = (source, property) -> {
		if (source == view && property == ISaveablePart.PROP_DIRTY) {
			dirtyNotifications.add(view.isDirty());
		}
	};
	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partClosed(IWorkbenchPartReference part) {
			if (part == reference) {
				closeEvents++;
			}
		}
	};

	@After
	public void cleanUpOwnedFixture() {
		getActivePage().removePartListener(partListener);
		if (view == null) {
			return;
		}
		view.removePropertyListener(dirtyListener);
		if (stack == null || reference != getActivePage().findViewReference(reference.getId())) {
			return;
		}
		for (var edit : edits.reversed()) {
			if (!stack.isSaveNeeded()) {
				break;
			}
			assertSame("Cleanup may undo only the test's edits", edit, stack.getUndoCommand());
			stack.undo();
		}
		assertFalse("Undo should leave the test-owned view clean", view.isDirty());
	}

	@Test
	public void closesCleanLibraryWithoutPrompting() throws Exception {
		openLibraryView();
		close();
		assertClosed();
		assertOriginalLibraryOnDisk();
	}

	@Test
	public void ignoresCommandCallbackAfterViewClose() throws Exception {
		var library = openLibraryView();
		checkQueuedCallbacks(() -> {
			addWriter(library);
			view.doSave(null);
			assertEquals("Only the explicit save should have notified the workbench", List.of(false), dirtyNotifications);
			closeView(LIBRARY_ID);
			assertClosed();
		});
	}

	@Test
	public void ignoresDeferredSelectionAfterViewClose() throws Exception {
		var library = openLibraryView();
		checkQueuedCallbacks(() -> {
			var writer = addWriter(library);
			// The command stage is ahead of this close. The selection it queues is behind it.
			getDisplay().asyncExec(() -> {
				assertEquals(List.of(true), dirtyNotifications);
				var selection = view.getViewer().getStructuredSelection();
				assertFalse("Selection should still be queued", selection.toList().contains(writer));
				view.doSave(null);
				closeView(LIBRARY_ID);
			});
		});
		assertClosed();
	}

	@Test
	public void permitsCleanCloseAfterExplicitWorkbenchSave() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
		getWorkbenchWindow().getService(IHandlerService.class)
				.executeCommand(IWorkbenchCommandConstants.FILE_SAVE, null);
		assertFalse(view.isDirty());
		assertFalse(stack.isSaveNeeded());
		assertEquals(List.of(true, false), dirtyNotifications);
		assertEquals(EDITED_NAME, persistedLibraryName());
		close();
		assertClosed();
		assertEquals(EDITED_NAME, persistedLibraryName());
	}

	@Test
	public void savesDirtyLibraryWhenConfirmed() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
		close(confirm("Save"));
		assertClosed();
		assertFalse(stack.isSaveNeeded());
		assertEquals(List.of(true, false), dirtyNotifications);
		assertEquals(EDITED_NAME, persistedLibraryName());
	}

	@Test
	public void discardsDirtyLibraryOnlyWhenRequested() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
		close(confirm("Don't Save"));
		assertClosed();
		assertOriginalLibraryOnDisk();
	}

	@Test
	public void cancelLeavesDirtyLibraryOpen() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
		close(confirm("Cancel"));
		assertUnsavedLibrary(library);
	}

	@Test
	public void switchingAwayFromDirtyLibraryKeepsItsUnsavedEdit() throws Exception {
		var library = openLibraryView();
		var editor = openLibraryTreeEditor(file);
		assertNull("The test requires its own alternate view", getActivePage().findViewReference(OTHER_LIBRARY_VIEW_ID));
		var alternateView = openView(OTHER_LIBRARY_VIEW_ID);
		activatePart(view);
		editLibrary(library);

		switchTo(editor, true);
		assertUnsavedLibrary(library);
		switchTo(alternateView, false);
		assertUnsavedLibrary(library);
		switchTo(view, true);
		assertUnsavedLibrary(library);
	}

	@Test
	public void validationRefusalLeavesViewOpenAndAllowsSavingAfterCorrection() throws Exception {
		var model = openValidatingView();
		var feature = TestmodelsPackage.Literals.CLASS_FOR_DEFAULT_VALIDATION__NOT_EMPTY;
		edit(model, feature, null);
		assertNull(model.getNotEmpty());
		assertEquals(VALID_VALUE, persistedValidationValue());

		close(confirm("Save"), VALIDATION_ERRORS);
		assertUnchangedFile();
		assertEquals(VALID_VALUE, persistedValidationValue());
		assertStillOpenAndDirty(model);
		assertNull(model.getNotEmpty());

		edit(model, feature, FIXED_VALUE);
		close(confirm("Save"));
		assertClosed();
		assertFalse(stack.isSaveNeeded());
		assertEquals(FIXED_VALUE, persistedValidationValue());
	}

	@Test
	public void writeFailureLeavesViewOpenAndAllowsSavingAfterRecovery() throws Exception {
		var library = openLibraryView();
		editLibrary(library);

		assertEquals(List.of(resource.getURI()), failWritesDuring(() -> close(confirm("Save"))));
		assertUnsavedLibrary(library);

		close(confirm("Save"));
		assertClosed();
		assertFalse(stack.isSaveNeeded());
		assertEquals(EDITED_NAME, persistedLibraryName());
	}

	private List<URI> failWritesDuring(Runnable operation) {
		var handlers = resource.getResourceSet().getURIConverter().getURIHandlers();
		var writeAttempts = new ArrayList<URI>();
		var failingWriter = new URIHandlerImpl() {
			@Override
			public boolean canHandle(URI uri) {
				return resource.getURI().equals(uri);
			}

			@Override
			public OutputStream createOutputStream(URI uri, Map<?, ?> options) throws IOException {
				writeAttempts.add(uri);
				throw new IOException(WRITE_FAILURE);
			}
		};
		handlers.add(0, failingWriter);
		try {
			operation.run();
		} finally {
			handlers.remove(failingWriter);
		}
		return writeAttempts;
	}

	private Library openLibraryView() throws Exception {
		file = importLibraryModel();
		openFixture(LIBRARY_ID, TestSaveableTreeView.class);
		var library = (Library) resource.getContents().getFirst();
		assertEquals(ORIGINAL_NAME, library.getName());
		return library;
	}

	private ClassForDefaultValidation openValidatingView() throws Exception {
		var project = createProject(LibraryFixtures.PROJECT_NAME);
		file = project.getFile("TestContainer.xmi");
		var factory = TestmodelsFactory.eINSTANCE;
		var container = factory.createTestContainer();
		var related = factory.createClassWithName();
		related.setName("Related object");
		container.getClassesWithName().add(related);
		var model = factory.createClassForDefaultValidation();
		model.setNotEmpty(VALID_VALUE);
		model.setNotNullReference(related);
		container.getObjectsForDefaultValidation().add(model);
		var baseline = new ResourceSetImpl().createResource(platformResourceURI(file));
		baseline.getContents().add(container);
		baseline.save(null);
		openFixture(VALIDATION_ID, ViewsSaveableEditableTableView.class);
		var loaded = validationObject(resource);
		assertEquals(VALID_VALUE, loaded.getNotEmpty());
		return loaded;
	}

	private void openFixture(String id, Class<? extends AbstractSaveableViewerView> type) throws Exception {
		assertTrue("Expected an accessible fixture file: " + file, file.isAccessible());
		originalBytes = read(file);
		assertNull("The test requires its own view", getActivePage().findViewReference(id));
		view = openView(id, type);
		reference = getActivePage().findViewReference(id);
		assertSame(view, reference.getView(false));
		var liveViewer = requireLiveViewer(view.getViewer(), StructuredViewer.class, view);
		viewer = liveViewer.getControl();
		assertTrue(liveViewer.getInput() instanceof Resource);
		resource = (Resource) liveViewer.getInput();
		assertEquals(platformResourceURI(file), resource.getURI());
		assertTrue(resource.isLoaded());
		assertTrue(resource.getErrors().toString(), resource.getErrors().isEmpty());
		assertEquals(1, resource.getContents().size());
		assertSame(view.getEditingDomain().getResourceSet(), resource.getResourceSet());
		stack = (BasicCommandStack) view.getEditingDomain().getCommandStack();
		assertFalse(view.isDirty());
		assertFalse(stack.isSaveNeeded());
		view.addPropertyListener(dirtyListener);
		getActivePage().addPartListener(partListener);
	}

	private void editLibrary(Library library) throws Exception {
		edit(library, EXTLibraryPackage.Literals.LIBRARY__NAME, EDITED_NAME);
		assertEquals(EDITED_NAME, library.getName());
		assertOriginalLibraryOnDisk();
	}

	private EObject addWriter(Library library) {
		var writer = EXTLibraryFactory.eINSTANCE.createWriter();
		writer.setName("New Writer");
		var command = AddCommand.create(view.getEditingDomain(), library, EXTLibraryPackage.Literals.LIBRARY__WRITERS,
				writer);
		assertTrue(command.canExecute());
		edits.add(command);
		stack.execute(command);
		assertSame(library, writer.eContainer());
		assertTrue(view.isDirty());
		assertTrue("Command notification should still be queued", dirtyNotifications.isEmpty());
		return writer;
	}

	private void checkQueuedCallbacks(Runnable operation) {
		var problems = new ConcurrentLinkedQueue<IStatus>();
		ILogListener listener = (status, plugin) -> {
			if (isViewCallbackProblem(status)) {
				problems.add(status);
			}
		};
		Platform.addLogListener(listener);
		try {
			operation.run();
			var display = getDisplay();
			var reachedMarker = new boolean[1];
			display.asyncExec(() -> display.asyncExec(() -> reachedMarker[0] = true));
			waitUntil("queued command and selection stages for " + LIBRARY_ID, TIMEOUT_MILLIS, () -> reachedMarker[0]);
			assertTrue("Unexpected view callback diagnostics: " + problems, problems.isEmpty());
		} finally {
			Platform.removeLogListener(listener);
		}
	}

	private static boolean isViewCallbackProblem(IStatus status) {
		var message = status.getMessage();
		if (message.contains("IWorkbenchSite.getShell() was called after part disposal") && message.contains(LIBRARY_ID)) {
			return true;
		}
		for (Throwable failure = status.getException(); failure != null; failure = failure.getCause()) {
			for (var frame : failure.getStackTrace()) {
				if (frame.getClassName().equals(AbstractSaveableViewerView.class.getName())
						&& frame.getMethodName().contains("setSelectionToViewer")) {
					return true;
				}
			}
		}
		return false;
	}

	private void edit(EObject model, EStructuralFeature feature, Object value) {
		var command = SetCommand.create(view.getEditingDomain(), model, feature, value);
		int before = dirtyNotifications.size();
		assertTrue(command.canExecute());
		edits.add(command);
		stack.execute(command);
		assertSame(command, stack.getUndoCommand());
		assertTrue(view.isDirty());
		assertTrue(stack.isSaveNeeded());
		waitUntil("Dirty notification from " + reference.getId(), TIMEOUT_MILLIS,
				() -> dirtyNotifications.size() > before);
		assertTrue(dirtyNotifications.getLast());
	}

	private Expectation confirm(String button) {
		return new Expectation("Save Resource", view.getPartName(), button);
	}

	private void close(Expectation... expected) {
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS,
				() -> getActivePage().hideView(reference), expected);
	}

	private void switchTo(IWorkbenchPart part, boolean libraryVisible) {
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> {
			activatePart(part);
			processPendingEvents();
		});
		assertSame(part, getActivePage().getActivePart());
		assertEquals("Library view visibility after activating " + part.getTitle(),
				libraryVisible, getActivePage().isPartVisible(view));
	}

	private void assertUnsavedLibrary(Library library) throws Exception {
		assertStillOpenAndDirty(library);
		assertEquals(EDITED_NAME, library.getName());
		assertOriginalLibraryOnDisk();
	}

	private void assertOriginalLibraryOnDisk() throws Exception {
		assertUnchangedFile();
		assertEquals(ORIGINAL_NAME, persistedLibraryName());
	}

	private void assertStillOpenAndDirty(EObject model) {
		assertSame(reference, getActivePage().findViewReference(reference.getId()));
		assertSame(view, reference.getView(false));
		assertSame(viewer, view.getViewer().getControl());
		assertFalse(viewer.isDisposed());
		assertEquals("No close event for the live view", 0, closeEvents);
		assertTrue(view.isDirty());
		assertTrue(stack.isSaveNeeded());
		assertSame(resource, model.eResource());
		assertSame(resource, view.getViewer().getInput());
	}

	private void assertClosed() {
		assertNull(getActivePage().findViewReference(reference.getId()));
		assertTrue("The viewer must be disposed", viewer.isDisposed());
		assertEquals("One close event for the owned reference", 1, closeEvents);
	}

	private void assertUnchangedFile() throws Exception {
		assertArrayEquals(originalBytes, read(file));
	}

	private String persistedLibraryName() {
		return ((Library) reload().getContents().getFirst()).getName();
	}

	private String persistedValidationValue() {
		return validationObject(reload()).getNotEmpty();
	}

	private static ClassForDefaultValidation validationObject(Resource loaded) {
		return ((TestContainer) loaded.getContents().getFirst()).getObjectsForDefaultValidation().getFirst();
	}

	private Resource reload() {
		var saved = new ResourceSetImpl().getResource(platformResourceURI(file), true);
		assertNotSame(resource, saved);
		assertTrue(saved.getErrors().toString(), saved.getErrors().isEmpty());
		assertEquals(1, saved.getContents().size());
		return saved;
	}

	private static byte[] read(IFile modelFile) throws Exception {
		try (var input = modelFile.getContents()) {
			return input.readAllBytes();
		}
	}
}
