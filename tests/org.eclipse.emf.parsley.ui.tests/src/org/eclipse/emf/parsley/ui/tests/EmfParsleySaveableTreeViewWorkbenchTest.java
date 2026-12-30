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

import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemPresent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitSingleSelection;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.BookOnTape;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView2;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeViewWithSpecificColumns;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.PartInitException;
import org.junit.Test;

/**
 * Specifies the saveable tree view: its tree shows the resource contents
 * through the contributed providers, reveals created children, and applies
 * the part wiring to a tree created by an overriding subclass.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeViewWorkbenchTest extends AbstractSaveableViewerViewContractTest<TreeViewer> {

	private static final String CUSTOM_ROOTS_ID = VIEW_PREFIX + ".testsaveabletreeviewelementscontentprovider";
	private static final String SPECIFIC_COLUMNS_ID = VIEW_PREFIX + ".testsaveabletreeviewwithSpecificColumns";

	public EmfParsleySaveableTreeViewWorkbenchTest() {
		super(TREE_VIEW_ID, TestSaveableTreeView.class, TreeViewer.class);
	}

	@Test
	public void displaysResourceContentsWithContributedLabels() {
		var tree = viewer.getTree();
		assertEquals(1, tree.getItemCount());
		var root = findUniqueItemByData(tree.getItems(), library);
		assertEquals("Library My Library", root.getText());

		viewer.expandToLevel(library, 1);

		var book = library.getBooks().getFirst();
		assertEquals("Book: Lorenzo's Book", findUniqueItemByData(root.getItems(), book).getText());
	}

	@Test
	public void revealsChildCreatedUnderCollapsedParent() {
		select(viewer, library);
		assertFalse("The parent must be collapsed before New Child", rootItem().getExpanded());

		runContextMenuAction(viewer, "New Child", "Book On Tape");

		var added = requireSingleCommandResult(requireUndoCommand(stack, CreateChildCommand.class), BookOnTape.class);
		awaitSingleSelection(viewer, added);
		assertTrue(rootItem().getExpanded());
		var child = findUniqueItemByData(rootItem().getItems(), added);
		assertEquals("Book On Tape", child.getText());
		assertSingleSelectedItem("saveable tree", viewer.getTree(), child);
	}

	@Test
	public void usesContributedContentProviderForRoots() throws PartInitException {
		var roots = openCustomRootsView();

		assertEquals(List.of("Book: First Book", "Book: Second Book", "Book: Third Book"),
				Arrays.stream(roots.viewer().getTree().getItems()).map(TreeItem::getText).toList());
		assertEquals(roots.model().getStock(), rootData(roots.viewer().getTree()));
	}

	@Test
	public void insertsCreatedSiblingAtItsPositionAmongContributedRoots() throws PartInitException {
		var roots = openCustomRootsView();
		var original = List.copyOf(roots.model().getStock());
		var tree = roots.viewer().getTree();
		select(roots.viewer(), original.getFirst());

		runContextMenuAction(roots.viewer(), "New Sibling", "Book");

		var added = requireSingleCommandResult(requireUndoCommand(roots.stack(), CreateChildCommand.class), Book.class);
		awaitItemPresent(roots.viewer(), added);
		assertEquals(List.of(original.get(0), added, original.get(1), original.get(2)), rootData(tree));
		assertEquals("Book: null", tree.getItem(1).getText());
	}

	@Test
	public void removesDeletedElementFromContributedRoots() throws PartInitException {
		var roots = openCustomRootsView();
		var original = List.copyOf(roots.model().getStock());
		var deleted = original.getFirst();
		assertSame(deleted, roots.viewer().getTree().getItem(0).getData());

		selectAndRunContextMenuAction(roots.viewer(), deleted, "Delete");

		awaitItemAbsent(roots.viewer(), deleted);
		assertEquals(original.subList(1, 3), rootData(roots.viewer().getTree()));
	}

	@Test
	public void rendersOverriddenTreeViewerCellsBeforeExpansion() throws PartInitException {
		var columns = openSpecificColumnsView();
		var tree = columns.viewer().getTree();
		var model = columns.model();
		var root = findUniqueItemByData(tree.getItems(), model);
		assertFalse(root.getExpanded());

		assertEquals(List.of("", "name", "address"), columnHeaders(tree));
		assertCellText(root, "address", "Library's address");

		columns.viewer().expandToLevel(model, 1);

		var writer = findUniqueItemByData(root.getItems(), model.getWriters().getFirst());
		assertCellText(writer, "name", "Writer Lorenzo Bettini");
		assertCellText(writer, "address", "writer's address");
	}

	@Test
	public void wiresTreeViewerFromOverriddenFactoryMethod() throws PartInitException {
		var columns = openSpecificColumnsView();
		var view = columns.view();
		var tree = columns.viewer();

		assertSame(tree, view.getSite().getSelectionProvider());
		assertNotNull("Expected the part popup on the overriding tree", tree.getTree().getMenu());
		assertOpenDialogMouseAdapterRegistered(tree);
	}

	private SaveableViewFixture<TreeViewer, Library> openCustomRootsView() throws PartInitException {
		var missing = file.getProject().getFile("My2.extlibrary");
		assertFalse(missing.exists());
		return openSaveableView(missing, CUSTOM_ROOTS_ID, TestSaveableTreeView2.class, TreeViewer.class,
				Library.class);
	}

	private SaveableViewFixture<TreeViewer, Library> openSpecificColumnsView() throws PartInitException {
		return openSaveableView(file, SPECIFIC_COLUMNS_ID, TestSaveableTreeViewWithSpecificColumns.class,
				TreeViewer.class, Library.class);
	}

	private TreeItem rootItem() {
		return findUniqueItemByData(viewer.getTree().getItems(), library);
	}

	private static List<Object> rootData(Tree tree) {
		return Arrays.stream(tree.getItems()).map(Item::getData).toList();
	}
}
