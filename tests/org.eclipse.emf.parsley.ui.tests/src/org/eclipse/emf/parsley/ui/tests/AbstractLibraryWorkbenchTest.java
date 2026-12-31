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
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.expandTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.ecore.resource.Resource;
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

	final TreeItem outlineLibraryItem(EmfEditorContentOutlinePage page, LibraryEditorFixture source) {
		var resourceItem = findUniqueItemByData(((Tree) page.getControl()).getItems(), source.resource());
		expandTreeItem(resourceItem);
		return findUniqueItemByData(resourceItem.getItems(), source.library());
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
		return getLoadedResource(viewer, platformResourceURI(file));
	}

	final <T extends FormDetailComposite> T detailForm(IViewPart view, Class<T> type) {
		var id = view.getSite().getId();
		var context = view.getSite().getService(IEclipseContext.class);
		assertNotNull(id + " has no part context", context);
		// The compatibility workbench stores the part parent in its local context.
		var root = context.getLocal(Composite.class);
		return requireUniqueDescendant(root, type, form -> true, id + " detail form");
	}
}
