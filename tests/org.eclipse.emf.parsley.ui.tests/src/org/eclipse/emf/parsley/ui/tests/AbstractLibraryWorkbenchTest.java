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

import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.editors.EmfEditorContentOutlinePage;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.part.IContributedContentsView;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.eclipse.ui.views.contentoutline.IContentOutlinePage;

/**
 * Shared Library fixture setup and observations for workbench tests.
 *
 * @author Lorenzo Bettini
 */
abstract class AbstractLibraryWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String FORM_VIEW_ID = "org.eclipse.emf.parsley.formview";

	/**
	 * The imported fixture and the live objects loaded by its contributed editor.
	 * The workbench harness owns the editor and workspace project.
	 *
	 * @author Lorenzo Bettini
	 */
	record LibraryEditorFixture(IFile file, EmfTreeEditor editor, TreeViewer tree, Resource resource, Library library) {
	}

	final LibraryEditorFixture openLibraryEditorFixture() throws CoreException {
		var file = importLibraryModel();
		var editor = openLibraryTreeEditor(file);
		var tree = editorTreeViewer(editor);
		var resource = loadedLibraryResource(tree, file);
		return new LibraryEditorFixture(file, editor, tree, resource, (Library) resource.getContents().getFirst());
	}

	final EmfEditorContentOutlinePage displayedOutlinePage(ContentOutline outline, EmfTreeEditor expectedEditor) {
		assertSame("Active editor", expectedEditor, getActivePage().getActiveEditor());
		var contributor = outline.getAdapter(IContributedContentsView.class);
		assertNotNull("Outline contributing-part adapter", contributor);
		assertSame("Outline contributing editor", expectedEditor, contributor.getContributingPart());
		var page = requireCurrentPage(outline, EmfEditorContentOutlinePage.class);
		assertSame("Displayed Outline and cached editor adapter", page, expectedEditor.getAdapter(IContentOutlinePage.class));
		assertDisplayedTree(outline, page.getControl());
		return page;
	}

	final TreeItem outlineLibraryItem(EmfEditorContentOutlinePage page, LibraryEditorFixture source) {
		var resourceItem = findUniqueItemByData(((Tree) page.getControl()).getItems(), source.resource());
		expandOutlineItem(resourceItem);
		return findUniqueItemByData(resourceItem.getItems(), source.library());
	}

	final void expandOutlineItem(TreeItem item) {
		if (!item.getExpanded()) {
			var event = new Event();
			event.item = item;
			// The page hides its viewer. SWT's setter alone does not materialize JFace children.
			item.getParent().notifyListeners(SWT.Expand, event);
			item.setExpanded(true);
		}
		assertTrue("Expanded Outline item " + item.getText(), item.getExpanded());
	}

	final void assertDisplayedTree(IViewPart view, Control control) {
		assertTrue("Expected a live tree for " + view.getTitle() + " but got " + control,
				control instanceof Tree tree && !tree.isDisposed());
		if (!control.isVisible()) {
			var visibility = new ArrayList<String>();
			for (Control ancestor = control; ancestor != null; ancestor = ancestor.getParent()) {
				visibility.add(ancestor.getClass().getSimpleName() + "=" + ancestor.getVisible());
			}
			waitUntil(view.getTitle() + " tree to become visible (initially " + visibility
					+ ", active part " + getActivePage().getActivePart() + ")", 2000, control::isVisible);
		}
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
		return openEditor(file, "org.eclipse.emf.parsley.editors.treeEditor", EmfTreeEditor.class);
	}

	final Resource loadedLibraryResource(TreeViewer viewer, IFile file) {
		return getLoadedResource(viewer, platformResourceURI(file));
	}

	final void assertLoadedFixtureResource(Resource resource) {
		assertTrue("Fixture resource is not loaded: " + resource.getURI(), resource.isLoaded());
		assertTrue("Fixture load errors: " + resource.getErrors(), resource.getErrors().isEmpty());
	}

	final Resource reloadPersistedModel(IFile file) {
		var resource = new ResourceSetImpl().getResource(platformResourceURI(file), true);
		assertTrue("Reload errors: " + resource.getErrors(), resource.getErrors().isEmpty());
		assertEquals("Expected a single persisted root in " + file.getFullPath(), 1, resource.getContents().size());
		return resource;
	}

	final <T extends FormDetailComposite> T detailForm(IViewPart view, Class<T> type) {
		var id = view.getSite().getId();
		var context = view.getSite().getService(IEclipseContext.class);
		assertNotNull(id + " has no part context", context);
		// The compatibility workbench stores the part parent in its local context.
		var root = context.getLocal(Composite.class);
		return requireUniqueDescendant(root, type, form -> true, id + " detail form");
	}

	final void awaitQueuedSaveableViewCallbacks(String description, int timeoutMillis) {
		var display = getDisplay();
		var reachedMarker = new boolean[1];
		// The command callback can enqueue a second callback to update selection.
		display.asyncExec(() -> display.asyncExec(() -> reachedMarker[0] = true));
		waitUntil(description, timeoutMillis, () -> reachedMarker[0]);
	}
}
