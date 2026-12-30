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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemPresent;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertWriterRemoved;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.parsley.examples.library.AudioVisualItem;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.BookOnTape;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView2;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.Test;

/**
 * Exercises popup behavior, automatic refresh and explicit Save in the
 * contributed saveable trees.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeViewWorkbenchTest extends AbstractSaveableViewWorkbenchTest {

	private static final String BOOK_ROOTS_ID = VIEW_PREFIX + ".testsaveabletreeviewelementscontentprovider";
	private static final List<String> ORIGINAL_TITLES = List.of(
			"Lorenzo's Book", "Another Book", "My Video", "My Damaged Video");

	@Test
	public void registersOpenDialogMouseAdapter() throws Exception {
		var fixture = openLibraryTree();
		assertOpenDialogMouseAdapterRegistered(fixture.viewer());
	}

	@Test
	public void revealsAndSelectsChildCreatedThroughPopup() throws Exception {
		var fixture = openLibraryTree();
		var viewer = fixture.viewer();
		var library = fixture.model();
		select(viewer, library);
		assertPartSelection(fixture.view(), viewer, library);
		assertEquals("Library My Library", libraryItem(viewer, library).getText());
		assertFalse("Library must be collapsed before New Child", libraryItem(viewer, library).getExpanded());

		runContextMenuAction(viewer, "New Child", "Book On Tape");

		var creation = requireUndoCommand(fixture.stack(), CreateChildCommand.class);
		var added = requireSingleCommandResult(creation, BookOnTape.class);
		waitUntil("Library expanded and new Book On Tape selected in " + fixture.file().getFullPath(), TIMEOUT_MILLIS,
				() -> libraryItem(viewer, library).getExpanded()
						&& viewer.getStructuredSelection().getFirstElement() == added);
		var child = findUniqueItemByData(libraryItem(viewer, library).getItems(), added);
		assertEquals("Book On Tape", child.getText());
		assertSingleSelectedItem("saveable Library tree", viewer.getTree(), child);
		assertPartSelection(fixture.view(), viewer, added);
	}

	@Test
	public void persistsDeletionOnExplicitSave() throws Exception {
		var fixture = openLibraryTree();
		var library = fixture.model();
		var view = fixture.view();
		var stack = fixture.stack();
		var writer = library.getWriters().getFirst();
		var deletion = DeleteCommand.create(view.getEditingDomain(), writer);
		assertTrue(deletion.canExecute());
		stack.execute(deletion);
		assertTrue(view.isDirty());
		awaitQueuedSaveableViewCallbacks("queued Writer deletion", TIMEOUT_MILLIS);

		var monitor = new NullProgressMonitor();
		view.doSave(monitor);

		assertFalse(monitor.isCanceled());
		assertFalse(view.isDirty());
		assertFalse(stack.isSaveNeeded());
		var resource = reloadPersistedModel(fixture.file());
		assertTrue("Reload warnings: " + resource.getWarnings(), resource.getWarnings().isEmpty());
		var persisted = (Library) resource.getContents().getFirst();
		assertWriterRemoved(persisted);
		assertEquals("My Library", persisted.getName());
		assertEquals(ORIGINAL_TITLES, existingStockTitles(persisted));
		assertEquals(List.of("Foo"), persisted.getBorrowers().stream().map(borrower -> borrower.getFirstName()).toList());
	}

	@Test
	public void refreshesCustomRootsAfterCreatingSibling() throws Exception {
		var fixture = openBookRoots();
		var viewer = fixture.viewer();
		var tree = viewer.getTree();
		var original = List.copyOf(fixture.model().getBooks());
		assertEquals(3, tree.getItemCount());
		assertSame(original.getFirst(), tree.getItem(0).getData());

		select(viewer, original.getFirst());
		runContextMenuAction(viewer, "New Sibling", "Book");

		var added = requireSingleCommandResult(requireUndoCommand(fixture.stack(), CreateChildCommand.class), Book.class);
		awaitItemPresent(viewer, added);
		assertEquals(4, tree.getItemCount());
		assertSame(added, tree.getItem(1).getData());
		assertEquals("Book: null", tree.getItem(1).getText());
	}

	@Test
	public void refreshesCustomRootsAfterDeletingItem() throws Exception {
		var fixture = openBookRoots();
		var viewer = fixture.viewer();
		var tree = viewer.getTree();
		var library = fixture.model();
		var deleted = library.getBooks().getFirst();
		assertEquals(3, tree.getItemCount());
		assertSame(deleted, tree.getItem(0).getData());

		selectAndRunContextMenuAction(viewer, deleted, "Delete");

		awaitItemAbsent(viewer, deleted);
		assertEquals(2, tree.getItemCount());
		assertSameElementsIgnoringOrder(library.getBooks(),
				Arrays.stream(tree.getItems()).map(Item::getData).toList());
	}

	private SaveableViewFixture<TreeViewer, Library> openLibraryTree() throws CoreException {
		return openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class, TreeViewer.class);
	}

	private SaveableViewFixture<TreeViewer, Library> openBookRoots() throws CoreException {
		var file = createProject(LibraryFixtures.PROJECT_NAME).getFile("My2.extlibrary");
		assertFalse(file.exists());
		return openSaveableView(file, BOOK_ROOTS_ID, TestSaveableTreeView2.class, TreeViewer.class, Library.class);
	}

	private static TreeItem libraryItem(TreeViewer viewer, Library library) {
		return findUniqueItemByData(viewer.getTree().getItems(), library);
	}

	private static List<String> existingStockTitles(Library model) {
		return model.getStock().stream().filter(item -> !(item instanceof BookOnTape))
				.map(item -> item instanceof Book book ? book.getTitle() : ((AudioVisualItem) item).getTitle()).toList();
	}
}
