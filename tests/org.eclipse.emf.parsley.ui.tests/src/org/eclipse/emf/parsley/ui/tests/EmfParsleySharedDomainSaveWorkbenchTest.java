/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.resource.impl.URIHandlerImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.SharedLibraryView;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.widgets.Control;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.handlers.IHandlerService;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Verifies persistence and displayed dirty state for contributed views on a shared stack.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySharedDomainSaveWorkbenchTest extends AbstractLibraryWorkbenchTest {
	private static final String VIEW_ID = "org.eclipse.emf.parsley.tests.views.sharedLibrary";
	private static final String ORIGINAL = "My Library";
	private static final String FIRST_EDIT = "Edited first Library";
	private static final String SECOND_EDIT = "Edited second Library";
	private static final int TIMEOUT_MILLIS = 5000;

	private final List<Command> edits = new ArrayList<>();
	private final BasicCommandStack stack = new BasicCommandStack();
	private final BasicCommandStack separateStack = new BasicCommandStack();
	private IFile template;
	private Part first;
	private Part second;

	private record Part(IFile file, SharedLibraryView view, Library library) {
	}

	@Before
	public void openSharedViews() throws Exception {
		template = importLibraryModel();
		var domain = domain(stack);
		first = open("first", domain);
		second = open("second", domain);
		assertSame(first.view().getEditingDomain(), second.view().getEditingDomain());
		assertNotSame(first.library().eResource(), second.library().eResource());
		assertFalse(stack.isSaveNeeded());
	}

	@After
	public void undoOwnedEditsOnFailure() {
		for (var edit : edits.reversed()) {
			if (!stack.isSaveNeeded() || stack.getUndoCommand() != edit) {
				break;
			}
			stack.undo();
		}
		while (separateStack.canUndo() && separateStack.isSaveNeeded()) {
			separateStack.undo();
		}
		processPendingEvents();
	}

	@Test
	public void savesBothEditedFilesThroughTheActiveView() throws Exception {
		editBoth();

		activatePart(first.view());
		getWorkbenchWindow().getService(IHandlerService.class)
				.executeCommand("org.eclipse.ui.file.save", null);

		assertEquals(1, first.view().getSaveHookCalls());
		assertFalse(stack.isSaveNeeded());
		assertEquals(FIRST_EDIT, reload(first));
		assertEquals(SECOND_EDIT, reload(second));
	}

	@Test
	public void clearsBothDirtyTabsWithoutRefreshingAnotherStack() throws Exception {
		var isolated = open("isolated", domain(separateStack));
		executeEdit(isolated, separateStack, "Unrelated edit");
		editBoth();
		waitUntil("unrelated dirty tab", TIMEOUT_MILLIS, () -> tabIsDirty(isolated));
		drainCommandCallbacks();

		List<Boolean> peerNotifications = new ArrayList<>();
		second.view().addPropertyListener((source, property) -> {
			if (property == ISaveablePart.PROP_DIRTY) {
				peerNotifications.add(second.view().isDirty());
			}
		});
		save(first);

		assertFalse(first.view().isDirty());
		assertFalse(second.view().isDirty());
		assertEquals(List.of(false), peerNotifications);
		waitUntil("both saved tabs lose their dirty marker", TIMEOUT_MILLIS,
				() -> !tabIsDirty(first) && !tabIsDirty(second));
		assertTrue(isolated.view().isDirty());
		assertTrue(tabIsDirty(isolated));
		assertEquals(ORIGINAL, reload(isolated));
	}

	@Test
	public void keepsBothViewsDirtyAfterPartialPersistenceAndAllowsRetry() throws Exception {
		editBoth();

		var failed = failSecondWriteDuringSave();

		assertTrue(failed.isCanceled());
		assertTrue(stack.isSaveNeeded());
		assertTrue(first.view().isDirty());
		assertTrue(second.view().isDirty());
		assertTrue(tabIsDirty(first));
		assertTrue(tabIsDirty(second));
		assertEquals(FIRST_EDIT, reload(first));
		assertEquals(ORIGINAL, reload(second));

		save(first);

		assertFalse(stack.isSaveNeeded());
		assertEquals(FIRST_EDIT, reload(first));
		assertEquals(SECOND_EDIT, reload(second));
	}

	@Test
	public void cancelsAReentrantSaveWhileTheOuterSaveCompletes() throws Exception {
		editBoth();
		var nested = new NullProgressMonitor();

		var outer = saveWithSecondWriter(() -> first.view().doSave(nested));

		assertTrue(nested.isCanceled());
		assertFalse(outer.isCanceled());
		assertFalse(stack.isSaveNeeded());
		assertEquals(FIRST_EDIT, reload(first));
		assertEquals(SECOND_EDIT, reload(second));
	}

	@Test
	public void cancelsASaveInterruptedByUndoAndPreservesRedoHistory() throws Exception {
		editBoth();

		var monitor = saveWithSecondWriter(() -> {
			stack.undo();
			stack.undo();
		});

		assertTrue(monitor.isCanceled());
		assertSame(edits.getFirst(), stack.getRedoCommand());
		assertEquals(ORIGINAL, first.library().getName());
		assertEquals(FIRST_EDIT, reload(first));
		assertFalse("Undo returned to the existing save index", stack.isSaveNeeded());
	}

	@Test
	public void doesNotNotifyAViewDisposedDuringTheSaveNotification() throws Exception {
		editBoth();
		drainCommandCallbacks();
		var disposed = second.view().getViewer().getControl();
		var notifications = new ArrayList<Boolean>();
		second.view().addPropertyListener((source, property) -> {
			if (property == ISaveablePart.PROP_DIRTY) {
				notifications.add(second.view().isDirty());
			}
		});
		first.view().addPropertyListener((source, property) -> {
			if (property == ISaveablePart.PROP_DIRTY && !first.view().isDirty()) {
				closeView(VIEW_ID, "second");
			}
		});

		save(first);

		assertTrue(disposed.isDisposed());
		assertTrue(notifications.isEmpty());
	}

	private Part open(String name, AdapterFactoryEditingDomain domain) throws Exception {
		var file = template.getProject().getFile(name + ".extlibrary");
		template.copy(file.getFullPath(), false, null);
		assertNull(findView(VIEW_ID, name));
		SharedLibraryView view;
		try (var binding = SharedLibraryView.bindDomain(domain)) {
			view = openView(VIEW_ID, name, SharedLibraryView.class);
		}
		assertSame(domain, view.getEditingDomain());
		var viewer = requireLiveViewer(view.getViewer(), TreeViewer.class, view);
		assertTrue(viewer.getInput() instanceof Resource);
		var resource = (Resource) viewer.getInput();
		assertEquals(platformResourceURI(file), resource.getURI());
		assertSame(domain.getResourceSet(), resource.getResourceSet());
		assertTrue(resource.isLoaded());
		assertTrue(resource.getErrors().toString(), resource.getErrors().isEmpty());
		return new Part(file, view, (Library) resource.getContents().getFirst());
	}

	private static AdapterFactoryEditingDomain domain(BasicCommandStack stack) {
		return new AdapterFactoryEditingDomain(
				new ComposedAdapterFactory(ComposedAdapterFactory.Descriptor.Registry.INSTANCE), stack, new HashMap<>());
	}

	private void editBoth() {
		edits.add(executeEdit(first, stack, FIRST_EDIT));
		waitUntil("first dirty tab", TIMEOUT_MILLIS, () -> tabIsDirty(first));
		edits.add(executeEdit(second, stack, SECOND_EDIT));
		waitUntil("second dirty tab", TIMEOUT_MILLIS, () -> tabIsDirty(second));
		assertEquals(FIRST_EDIT, first.library().getName());
		assertEquals(SECOND_EDIT, second.library().getName());
		assertTrue(stack.isSaveNeeded());
		assertEquals(ORIGINAL, reload(first));
		assertEquals(ORIGINAL, reload(second));
	}

	private void drainCommandCallbacks() {
		var reached = new boolean[1];
		getDisplay().asyncExec(() -> getDisplay().asyncExec(() -> reached[0] = true));
		waitUntil("stack callbacks to finish", TIMEOUT_MILLIS, () -> reached[0]);
	}

	private static Command executeEdit(Part part, BasicCommandStack stack, String name) {
		var command = SetCommand.create(part.view().getEditingDomain(), part.library(),
				EXTLibraryPackage.Literals.LIBRARY__NAME, name);
		assertTrue(command.canExecute());
		stack.execute(command);
		assertSame(command, stack.getUndoCommand());
		return command;
	}

	private static void save(Part part) {
		var monitor = new NullProgressMonitor();
		part.view().doSave(monitor);
		assertFalse(monitor.isCanceled());
	}

	private NullProgressMonitor failSecondWriteDuringSave() {
		return saveWithSecondWriter(() -> {
			throw new IOException("Fixture refused the second Library write");
		});
	}

	@FunctionalInterface
	private interface BeforeWrite {
		void run() throws IOException;
	}

	private NullProgressMonitor saveWithSecondWriter(BeforeWrite beforeWrite) {
		var uri = second.library().eResource().getURI();
		var converter = first.view().getEditingDomain().getResourceSet().getURIConverter();
		var handlers = converter.getURIHandlers();
		var delegate = converter.getURIHandler(converter.normalize(uri));
		var writer = new URIHandlerImpl() {
			@Override
			public boolean canHandle(URI candidate) {
				return uri.equals(candidate);
			}

			@Override
			public OutputStream createOutputStream(URI candidate, Map<?, ?> options) throws IOException {
				beforeWrite.run();
				return delegate.createOutputStream(candidate, options);
			}
		};
		var monitor = new NullProgressMonitor();
		handlers.addFirst(writer);
		try {
			first.view().doSave(monitor);
			return monitor;
		} finally {
			handlers.remove(writer);
		}
	}

	private String reload(Part part) {
		var resource = new ResourceSetImpl().getResource(platformResourceURI(part.file()), true);
		assertNotSame(part.library().eResource(), resource);
		assertTrue(resource.getErrors().toString(), resource.getErrors().isEmpty());
		return ((Library) resource.getContents().getFirst()).getName();
	}

	private static boolean tabIsDirty(Part part) {
		for (Control control = part.view().getViewer().getControl(); control != null; control = control.getParent()) {
			if (control.getParent() instanceof CTabFolder folder) {
				for (var item : folder.getItems()) {
					if (item.getControl() == control) {
						return item.getShowDirty() || item.getText().startsWith("*");
					}
				}
			}
		}
		throw new AssertionError("Could not locate the tab for " + part.file());
	}
}
