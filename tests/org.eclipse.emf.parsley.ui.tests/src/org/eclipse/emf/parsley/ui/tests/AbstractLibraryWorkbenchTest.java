/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.expandTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.URIHandlerImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.editors.EmfEditorContentOutlinePage;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.PartInitException;

/**
 * Shared Library fixture setup and observations for workbench tests.
 *
 * @author Lorenzo Bettini
 */
abstract class AbstractLibraryWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	static final String TREE_EDITOR_ID = "org.eclipse.emf.parsley.editors.treeEditor";

	static final String WRITE_FAILURE = "Fixture write failed before writing any bytes";

	private static final String FORM_VIEW_ID = "org.eclipse.emf.parsley.formview";

	/**
	 * The imported fixture and the live objects loaded by its contributed editor.
	 * The workbench harness owns the editor and workspace project.
	 *
	 * @author Lorenzo Bettini
	 */
	record LibraryEditorFixture(IFile file, EmfTreeEditor editor, TreeViewer tree, Resource resource, Library library) {

		/**
		 * @return the command stack of the editor's editing domain
		 */
		CommandStack commandStack() {
			return editor.getEditingDomain().getCommandStack();
		}
	}

	final LibraryEditorFixture openLibraryEditorFixture() throws CoreException {
		var file = importLibraryModel();
		var editor = openLibraryTreeEditor(file);
		var tree = editorTreeViewer(editor);
		var resource = loadedLibraryResource(tree, file);
		return new LibraryEditorFixture(file, editor, tree, resource, (Library) resource.getContents().getFirst());
	}

	/**
	 * Renames the fixture's Library through a command on the editor's stack,
	 * leaving the editor dirty.
	 */
	final void editLibraryName(LibraryEditorFixture source, String name) {
		var command = SetCommand.create(source.editor().getEditingDomain(), source.library(), LIBRARY__NAME, name);
		assertTrue(command.canExecute());
		source.commandStack().execute(command);
		assertEquals(name, source.library().getName());
		assertTrue(source.editor().isDirty());
	}

	/**
	 * Waits until a write gets a later time stamp than the resource's, as it
	 * ordinarily does for a user: the editor recognizes its own save by a changed
	 * time stamp, which can have a resolution of whole seconds.
	 */
	final void awaitLaterTimeStamp(Resource resource) {
		var timeStamp = resource.getTimeStamp();
		waitUntil("a time stamp later than the one of " + resource.getURI(), 10_000,
				() -> System.currentTimeMillis() >= timeStamp + 1000);
	}

	/**
	 * The workspace notifies the editor while a file is changed, and the
	 * editor queues its handling on the display. Runnables queued there run in
	 * order, so a marker queued afterward is reached only once that handling
	 * has run.
	 */
	final void awaitQueuedWorkspaceHandling() {
		var reached = new boolean[1];
		getDisplay().asyncExec(() -> reached[0] = true);
		waitUntil("queued handling of workspace changes", 5000, () -> reached[0]);
	}

	/**
	 * Refuses every write to the resource's URI while the operation runs, before
	 * any byte is written, and reports the resource as writable. Other URIs of
	 * its resource set are not affected.
	 *
	 * @return the URIs of the refused write attempts
	 */
	static List<URI> failWritesDuring(Resource resource, Runnable operation) {
		var handlers = resource.getResourceSet().getURIConverter().getURIHandlers();
		var writeAttempts = new ArrayList<URI>();
		var failingWriter = new URIHandlerImpl() {
			@Override
			public boolean canHandle(URI uri) {
				return resource.getURI().equals(uri);
			}

			@Override
			public Map<String, ?> getAttributes(URI uri, Map<?, ?> options) {
				// the default implementation reports a platform resource as read-only
				return Map.of();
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

	final TreeItem outlineLibraryItem(EmfEditorContentOutlinePage page, LibraryEditorFixture source) {
		var resourceItem = assertAndGetUniqueItemByData(((Tree) page.getControl()).getItems(), source.resource());
		expandTreeItem(resourceItem);
		return assertAndGetUniqueItemByData(resourceItem.getItems(), source.library());
	}

	final OnSelectionFormView openWritableDetailView() throws PartInitException {
		assertNull("The test requires its own form view", getActivePage().findViewReference(FORM_VIEW_ID));
		return openView(FORM_VIEW_ID, OnSelectionFormView.class);
	}

	final IFile importLibraryModel() throws CoreException {
		var project = importProject(LibraryFixtures.bundle(), LibraryFixtures.PROJECT_DIRECTORY);
		assertEquals(LibraryFixtures.PROJECT_NAME, project.getName());
		var file = project.getFile(LibraryFixtures.MODEL_FILENAME);
		assertTrue(file + " was not imported", file.isAccessible());
		return file;
	}

	final EmfTreeEditor openLibraryTreeEditor(IFile file) throws PartInitException {
		return openEditor(file, TREE_EDITOR_ID, EmfTreeEditor.class);
	}

	final Resource loadedLibraryResource(TreeViewer viewer, IFile file) {
		return assertAndGetLoadedResource(viewer, platformResourceURI(file));
	}

	final <T extends FormDetailComposite> T detailForm(IViewPart view, Class<T> type) {
		var id = view.getSite().getId();
		var context = view.getSite().getService(IEclipseContext.class);
		assertNotNull(id + " has no part context", context);
		// The compatibility workbench stores the part parent in its local context.
		var root = context.getLocal(Composite.class);
		return assertAndGetUniqueDescendant(root, type, form -> true, id + " detail form");
	}
}
