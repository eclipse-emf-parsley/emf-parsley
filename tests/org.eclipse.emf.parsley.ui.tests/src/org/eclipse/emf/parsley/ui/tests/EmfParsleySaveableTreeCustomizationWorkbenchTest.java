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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsInOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.displayedElements;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemPresent;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;

import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView2;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeViewWithSpecificColumns;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.Test;

/**
 * Specifies the customization points of the saveable tree view: a contributed
 * content provider supplying the roots, and a subclass overriding
 * {@code createAndInitializeTreeViewer}. Each test opens only the customized
 * contribution it specifies.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeCustomizationWorkbenchTest extends AbstractSaveableViewWorkbenchTest {

	private static final String CUSTOM_ROOTS_ID = VIEW_PREFIX + ".testsaveabletreeviewelementscontentprovider";
	private static final String SPECIFIC_COLUMNS_ID = VIEW_PREFIX + ".testsaveabletreeviewwithSpecificColumns";

	@Test
	public void usesContributedContentProviderForRoots() throws CoreException {
		var roots = openCustomRootsView();

		assertEquals(List.of("Book: First Book", "Book: Second Book", "Book: Third Book"),
				Arrays.stream(roots.viewer().getTree().getItems()).map(TreeItem::getText).toList());
		assertSameElementsInOrder(roots.model().getStock(), displayedElements(roots.viewer()));
	}

	@Test
	public void insertsCreatedSiblingAtItsPositionAmongContributedRoots() throws CoreException {
		var roots = openCustomRootsView();
		var original = List.copyOf(roots.model().getStock());
		var tree = roots.viewer().getTree();
		select(roots.viewer(), original.getFirst());

		runContextMenuAction(roots.viewer(), "New Sibling", "Book");

		var added = assertAndGetSingleCommandResult(assertAndGetUndoCommand(roots.stack(), CreateChildCommand.class), Book.class);
		awaitItemPresent(roots.viewer(), added);
		assertSameElementsInOrder(List.of(original.get(0), added, original.get(1), original.get(2)),
				displayedElements(roots.viewer()));
		assertEquals("Book: null", tree.getItem(1).getText());
	}

	@Test
	public void removesDeletedElementFromContributedRoots() throws CoreException {
		var roots = openCustomRootsView();
		var original = List.copyOf(roots.model().getStock());
		var deleted = original.getFirst();
		assertSame(deleted, roots.viewer().getTree().getItem(0).getData());

		selectAndRunContextMenuAction(roots.viewer(), deleted, "Delete");

		awaitItemAbsent(roots.viewer(), deleted);
		assertSameElementsInOrder(original.subList(1, 3), displayedElements(roots.viewer()));
	}

	@Test
	public void rendersOverriddenTreeViewerCellsBeforeExpansion() throws CoreException {
		var columns = openSpecificColumnsView();
		var tree = columns.viewer().getTree();
		var model = columns.model();
		var root = assertAndGetUniqueItemByData(tree.getItems(), model);
		assertFalse(root.getExpanded());

		assertEquals(List.of("", "name", "address"), columnHeaders(tree));
		assertCellText(root, "address", "Library's address");

		columns.viewer().expandToLevel(model, 1);

		var writer = assertAndGetUniqueItemByData(root.getItems(), model.getWriters().getFirst());
		assertCellText(writer, "name", "Writer Lorenzo Bettini");
		assertCellText(writer, "address", "writer's address");
	}

	@Test
	public void wiresTreeViewerFromOverriddenFactoryMethod() throws CoreException {
		var columns = openSpecificColumnsView();
		var view = columns.view();
		var tree = columns.viewer();

		assertSame(tree, view.getSite().getSelectionProvider());
		assertNotNull("Expected the part popup on the overriding tree", tree.getTree().getMenu());
		assertOpenDialogMouseAdapterRegistered(tree);
	}

	private SaveableViewFixture<TreeViewer, Library> openCustomRootsView() throws CoreException {
		var missing = createProject(LibraryFixtures.PROJECT_NAME).getFile("My2.extlibrary");
		assertFalse(missing.exists());
		return openSaveableView(missing, CUSTOM_ROOTS_ID, TestSaveableTreeView2.class, TreeViewer.class,
				Library.class);
	}

	private SaveableViewFixture<TreeViewer, Library> openSpecificColumnsView() throws CoreException {
		return openLibraryView(SPECIFIC_COLUMNS_ID, TestSaveableTreeViewWithSpecificColumns.class, TreeViewer.class);
	}
}
