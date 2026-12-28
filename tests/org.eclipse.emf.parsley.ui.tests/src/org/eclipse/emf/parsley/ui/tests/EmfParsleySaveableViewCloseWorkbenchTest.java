/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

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

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.resource.impl.URIHandlerImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForDefaultValidation;
import org.eclipse.emf.parsley.tests.models.testmodels.TestContainer;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsFactory;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage;
import org.eclipse.emf.parsley.tests.views.TestConfirmingValidationView;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestConfirmingLibraryView;
import org.eclipse.emf.parsley.views.AbstractSaveableViewerView;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.handlers.IHandlerService;
import org.junit.After;
import org.junit.Test;

/**
 * Exercises save and cancellation for contributed Parsley views that opt into save on close.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableViewCloseWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String LIBRARY_ID = "org.eclipse.emf.parsley.tests.views.confirmingLibrary";
	private static final String VALIDATION_ID = "org.eclipse.emf.parsley.tests.views.confirmingValidation";
	private static final String ORIGINAL_NAME = "My Library";
	private static final String EDITED_NAME = "Edited Library";
	private static final String VALID_VALUE = "Original valid value";
	private static final String FIXED_VALUE = "Corrected valid value";
	private static final String WRITE_FAILURE = "Fixture write failed before writing any bytes";
	private static final int TIMEOUT_MILLIS = 5000;

	private IFile file;
	private byte[] originalBytes;
	private String viewId;
	private AbstractSaveableViewerView view;
	private IViewReference reference;
	private Control viewer;
	private Resource resource;
	private BasicCommandStack stack;
	private final List<Boolean> dirtyNotifications = new ArrayList<>();
	private final List<IWorkbenchPartReference> closedParts = new ArrayList<>();
	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partClosed(IWorkbenchPartReference part) {
			if (part == reference) {
				closedParts.add(part);
			}
		}
	};

	@After
	public void restoreOwnedFixture() {
		getActivePage().removePartListener(partListener);
		if (stack != null && reference == getActivePage().findViewReference(viewId) && view.isDirty()) {
			while (stack.isSaveNeeded() && stack.canUndo()) {
				stack.undo();
			}
			assertFalse("Undo should leave the test-owned view clean", view.isDirty());
		}
	}

	@Test
	public void closesCleanLibraryWithoutPrompting() throws Exception {
		openLibraryView();
		close(null, false);
		assertClosed();
		assertUnchangedFile();
		assertEquals(ORIGINAL_NAME, persistedLibraryName());
	}

	@Test
	public void permitsCleanCloseAfterExplicitWorkbenchSave() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
		getWorkbenchWindow().getService(IHandlerService.class).executeCommand("org.eclipse.ui.file.save", null);
		assertFalse(view.isDirty());
		assertFalse(stack.isSaveNeeded());
		assertEquals(List.of(true, false), dirtyNotifications);
		assertEquals(EDITED_NAME, persistedLibraryName());
		close(null, false);
		assertClosed();
		assertEquals(EDITED_NAME, persistedLibraryName());
	}

	@Test
	public void savesDirtyLibraryWhenConfirmed() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
		close("Save", false);
		assertClosed();
		assertFalse(stack.isSaveNeeded());
		assertEquals(List.of(true, false), dirtyNotifications);
		assertEquals(EDITED_NAME, persistedLibraryName());
	}

	@Test
	public void discardsDirtyLibraryOnlyWhenRequested() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
		close("Don't Save", false);
		assertClosed();
		assertUnchangedFile();
		assertEquals(ORIGINAL_NAME, persistedLibraryName());
	}

	@Test
	public void cancelLeavesDirtyLibraryOpen() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
		close("Cancel", false);
		assertStillOpenAndDirty(library);
		assertEquals(EDITED_NAME, library.getName());
		assertUnchangedFile();
		assertEquals(ORIGINAL_NAME, persistedLibraryName());
	}

	@Test
	public void validationRefusalLeavesViewOpenAndAllowsSavingAfterCorrection() throws Exception {
		var model = openValidatingView();
		var feature = TestmodelsPackage.Literals.CLASS_FOR_DEFAULT_VALIDATION__NOT_EMPTY;
		edit(model, feature, null);
		assertNull(model.getNotEmpty());
		assertEquals(VALID_VALUE, persistedValidationValue());

		close("Save", true);
		boolean live = reportUnsuccessfulSave("validation refusal", model.getNotEmpty(), persistedValidationValue());
		assertUnchangedFile();
		assertEquals(VALID_VALUE, persistedValidationValue());
		assertTrue("Validation refused Save but the workbench disposed the view", live);
		assertStillOpenAndDirty(model);
		assertNull(model.getNotEmpty());

		edit(model, feature, FIXED_VALUE);
		close("Save", false);
		assertClosed();
		assertFalse(stack.isSaveNeeded());
		assertEquals(FIXED_VALUE, persistedValidationValue());
	}

	@Test
	public void writeFailureLeavesViewOpenAndAllowsSavingAfterRecovery() throws Exception {
		var library = openLibraryView();
		editLibrary(library);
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
			close("Save", false);
		} finally {
			handlers.remove(failingWriter);
		}
		assertEquals(List.of(resource.getURI()), writeAttempts);
		boolean live = reportUnsuccessfulSave("IOException", library.getName(), persistedLibraryName());
		assertUnchangedFile();
		assertEquals(ORIGINAL_NAME, persistedLibraryName());
		assertTrue("The write failed but the workbench disposed the view", live);
		assertStillOpenAndDirty(library);
		assertEquals(EDITED_NAME, library.getName());

		close("Save", false);
		assertClosed();
		assertFalse(stack.isSaveNeeded());
		assertEquals(EDITED_NAME, persistedLibraryName());
	}

	private Library openLibraryView() throws Exception {
		file = importLibraryModel();
		openFixture(LIBRARY_ID, TestConfirmingLibraryView.class);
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
		openFixture(VALIDATION_ID, TestConfirmingValidationView.class);
		var loaded = validationObject(resource);
		assertEquals(VALID_VALUE, loaded.getNotEmpty());
		return loaded;
	}

	private void openFixture(String id, Class<? extends AbstractSaveableViewerView> type) throws Exception {
		viewId = id;
		assertTrue("Expected an accessible fixture file: " + file, file.isAccessible());
		originalBytes = read(file);
		assertNull("The test requires its own view", getActivePage().findViewReference(viewId));
		view = openView(viewId, type);
		activatePart(view);
		reference = getActivePage().findViewReference(viewId);
		assertSame(view, reference.getView(false));
		viewer = view.getViewer().getControl();
		assertTrue(view.getViewer().getInput() instanceof Resource);
		resource = (Resource) view.getViewer().getInput();
		assertEquals(platformResourceURI(file), resource.getURI());
		assertTrue(resource.isLoaded());
		assertTrue(resource.getErrors().toString(), resource.getErrors().isEmpty());
		assertEquals(1, resource.getContents().size());
		assertSame(view.getEditingDomain().getResourceSet(), resource.getResourceSet());
		stack = (BasicCommandStack) view.getEditingDomain().getCommandStack();
		assertFalse(view.isDirty());
		assertFalse(stack.isSaveNeeded());
		view.addPropertyListener((source, property) -> {
			if (source == view && property == ISaveablePart.PROP_DIRTY) {
				dirtyNotifications.add(view.isDirty());
			}
		});
		getActivePage().addPartListener(partListener);
	}

	private void editLibrary(Library library) throws Exception {
		edit(library, EXTLibraryPackage.Literals.LIBRARY__NAME, EDITED_NAME);
		assertEquals(EDITED_NAME, library.getName());
		assertUnchangedFile();
		assertEquals(ORIGINAL_NAME, persistedLibraryName());
	}

	private void edit(EObject model, EStructuralFeature feature, Object value) {
		var command = SetCommand.create(view.getEditingDomain(), model, feature, value);
		int before = dirtyNotifications.size();
		assertTrue(command.canExecute());
		stack.execute(command);
		assertSame(command, stack.getUndoCommand());
		assertTrue(view.isDirty());
		assertTrue(stack.isSaveNeeded());
		waitUntil("Dirty notification from " + viewId, TIMEOUT_MILLIS, () -> dirtyNotifications.size() > before);
		assertTrue(dirtyNotifications.getLast());
	}

	private void close(String choice, boolean validationExpected) {
		var display = getDisplay();
		var owner = getWorkbenchWindow().getShell();
		var before = List.of(display.getShells());
		var partName = view.getPartName();
		var answered = new ArrayList<String>();
		long deadline = System.nanoTime() + TIMEOUT_MILLIS * 1_000_000L;
		Runnable respond = new Runnable() {
			@Override
			public void run() {
				for (var shell : display.getShells()) {
					if (shell.isDisposed() || !shell.isVisible() || shell.getParent() != owner || before.contains(shell)) {
						continue;
					}
					var controls = descendants(shell);
					boolean savePrompt = "Save Resource".equals(shell.getText()) && hasLabel(controls, partName);
					boolean validation = "Validation Errors".equals(shell.getText())
							&& hasLabel(controls, "Problems encountered during validation");
					if (savePrompt && answered.isEmpty()) {
						String label = choice == null ? "Cancel" : choice;
						if (press(controls, label)) {
							answered.addFirst(label);
						}
					} else if (validation && !answered.contains("Validation Errors") && press(controls, "OK")) {
						answered.add("Validation Errors");
					}
					if (System.nanoTime() >= deadline && !shell.isDisposed() && (savePrompt || validation)) {
						shell.close();
					}
				}
				if (System.nanoTime() < deadline) {
					display.timerExec(20, this);
				}
			}
		};
		display.timerExec(0, respond);
		try {
			getActivePage().hideView(reference);
		} finally {
			display.timerExec(-1, respond);
		}
		assertEquals(choice == null ? List.of() : validationExpected ? List.of(choice, "Validation Errors")
				: List.of(choice), answered);
	}

	private static List<Control> descendants(Composite parent) {
		var result = new ArrayList<Control>();
		for (var child : parent.getChildren()) {
			result.add(child);
			if (child instanceof Composite composite) {
				result.addAll(descendants(composite));
			}
		}
		return result;
	}

	private static boolean hasLabel(List<Control> controls, String text) {
		return controls.stream().filter(Label.class::isInstance).map(Label.class::cast)
				.anyMatch(label -> label.getText().contains(text));
	}

	private static boolean press(List<Control> controls, String text) {
		var match = controls.stream().filter(Button.class::isInstance).map(Button.class::cast)
				.filter(button -> button.isEnabled() && text.equals(button.getText().replace("&", ""))).findFirst();
		match.ifPresent(button -> button.notifyListeners(SWT.Selection, new Event()));
		return match.isPresent();
	}

	private boolean reportUnsuccessfulSave(String outcome, Object liveValue, String persistedValue) {
		boolean open = reference == getActivePage().findViewReference(viewId);
		System.out.printf("Save on close (%s): same part=%s, viewer disposed=%s, closeEvents=%d, dirty=%s, live=%s, disk=%s%n",
				outcome, open && reference.getView(false) == view, viewer.isDisposed(), closedParts.size(),
				stack.isSaveNeeded(), liveValue, persistedValue);
		return open;
	}

	private void assertStillOpenAndDirty(EObject model) {
		assertSame(reference, getActivePage().findViewReference(viewId));
		assertSame(view, reference.getView(false));
		assertSame(viewer, view.getViewer().getControl());
		assertFalse(viewer.isDisposed());
		assertTrue(closedParts.isEmpty());
		assertTrue(view.isDirty());
		assertTrue(stack.isSaveNeeded());
		assertSame(resource, model.eResource());
	}

	private void assertClosed() {
		assertNull(getActivePage().findViewReference(viewId));
		assertTrue("The viewer must be disposed", viewer.isDisposed());
		assertEquals(List.of(reference), closedParts);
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
