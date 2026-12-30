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

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableRowDataIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findColumnIndex;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableFormView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryTreeViewWithResourceURI;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.junit.Test;

/**
 * Exercises EMF Parsley views and editors contributed to the running
 * workbench, together with the workbench selection service.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyOnSelectionWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String LIBRARY_TREE_VIEW_ID = "org.eclipse.emf.parsley.tests.views.libraryview";

	private static final String BOOKS_TABLE_VIEW_ID = "org.eclipse.emf.parsley.tests.views.librarybookstableviewcustomcontentprovider";

	private static final String SHARED_LIBRARY_URI = "platform:/plugin/org.eclipse.emf.parsley.tests.views/fixtures/MyTestProject/My.extlibrary";

	private static final String LIBRARY_LABEL = "Library My Library";

	private static final String WRITER_LABEL = "Writer Lorenzo Bettini";

	private static final String TITLE_HEADER = "title";

	private static final String AUTHOR_HEADER = "author";

	private static final List<String> BOOK_TITLES = List.of("Lorenzo's Book", "Another Book");

	@Test
	public void testOnSelectionLibraryTreeViewWithResourceURI() throws Exception {
		var view = openView(LIBRARY_TREE_VIEW_ID, TestOnSelectionLibraryTreeViewWithResourceURI.class);
		var viewer = viewTreeViewer(view);
		assertEquals(SHARED_LIBRARY_URI, TestOnSelectionLibraryTreeViewWithResourceURI.resourceUri);
		var resource = getLoadedResource(viewer, URI.createURI(SHARED_LIBRARY_URI));
		var library = (Library) resource.getContents().get(0);
		var writer = library.getWriters().get(0);

		var resourceItem = findUniqueItemByData(viewer.getTree().getItems(), resource);
		assertCellText(resourceItem, 0, SHARED_LIBRARY_URI);
		viewer.expandToLevel(resource, 1);
		var libraryItem = findUniqueItemByData(resourceItem.getItems(), library);
		assertCellText(libraryItem, 0, LIBRARY_LABEL);
		viewer.expandToLevel(library, 1);
		var writerItem = findUniqueItemByData(libraryItem.getItems(), writer);
		assertCellText(writerItem, 0, WRITER_LABEL);

		var tree = viewer.getTree();
		closeView(LIBRARY_TREE_VIEW_ID);
		assertNull(findView(LIBRARY_TREE_VIEW_ID));
		assertTrue("The closed view tree is not disposed", tree.isDisposed());
	}

	@Test
	public void testOnSelectionLibraryBooksTableViewWithCustomContentProvider() throws Exception {
		var file = importLibraryModel();
		var view = openView(BOOKS_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		var table = viewTableViewer(view);
		// as in the original test, the headers are shown before any selection
		findColumnIndex(table.getTable(), AUTHOR_HEADER);
		findColumnIndex(table.getTable(), TITLE_HEADER);

		var editor = openLibraryTreeEditor(file);
		var editorTree = editorTreeViewer(editor);
		var resource = loadedLibraryResource(editorTree, file);
		var library = (Library) resource.getContents().get(0);
		var writer = library.getWriters().get(0);
		var books = libraryBooks(library);
		assertSameElementsIgnoringOrder(books, writer.getBooks());
		activatePart(editor);

		selectAndAssertBooksDisplayed(editor, editorTree, table, library, books);
		selectAndAssertBooksDisplayed(editor, editorTree, table, resource, books);
		// the custom content provider shows the books of the selected writer
		selectAndAssertBooksDisplayed(editor, editorTree, table, writer, books);
	}

	@Test
	public void testReopenedBooksTableViewReceivesNewEditorSelection() throws Exception {
		var file = importLibraryModel();
		var firstView = openView(BOOKS_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		var firstTable = viewTableViewer(firstView);
		var editor = openLibraryTreeEditor(file);
		var editorTree = editorTreeViewer(editor);
		var resource = loadedLibraryResource(editorTree, file);
		var library = (Library) resource.getContents().get(0);
		var writer = library.getWriters().get(0);
		var books = libraryBooks(library);
		activatePart(editor);
		selectAndAssertBooksDisplayed(editor, editorTree, firstTable, library, books);

		var firstControl = firstTable.getControl();
		closeView(BOOKS_TABLE_VIEW_ID);
		assertNull(findView(BOOKS_TABLE_VIEW_ID));
		assertTrue("The closed view control is not disposed", firstControl.isDisposed());
		select(editorTree, resource);
		assertPartSelection(editor, editorTree, resource);

		var reopenedView = openView(BOOKS_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		assertNotSame(firstView, reopenedView);
		var reopenedTable = viewTableViewer(reopenedView);
		activatePart(editor);
		selectAndAssertBooksDisplayed(editor, editorTree, reopenedTable, writer, books);
	}

	@Test
	public void routesEditorSelectionToDefaultTable() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableView.DEFAULT_VIEW_ID,
				TestOnSelectionLibraryBooksTableView.class);
		assertDefaultTableTracksEditorSelection(viewTableViewer(view));
	}

	@Test
	public void routesEditorSelectionToDefaultTableFormMaster() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableFormView.DEFAULT_VIEW_ID,
				TestOnSelectionLibraryBooksTableFormView.class);
		assertDefaultTableTracksEditorSelection(viewTableViewer(view));
	}

	@Test
	public void usesCustomContentProviderForExternalSelection() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableFormView.CUSTOM_PROVIDER_VIEW_ID,
				TestOnSelectionLibraryBooksTableFormView.class);
		var table = viewTableViewer(view);
		var file = importLibraryModel();
		var editor = openLibraryTreeEditor(file);
		var tree = editorTreeViewer(editor);
		var library = (Library) loadedLibraryResource(tree, file).getContents().getFirst();
		var writer = library.getWriters().getFirst();
		assertEquals(2, writer.getBooks().size());

		activatePart(editor);
		assertRowsForEditorSelection(editor, tree, table, writer, writer.getBooks().toArray());
	}

	private void assertDefaultTableTracksEditorSelection(TableViewer table) throws Exception {
		var file = importLibraryModel();
		var editor = openLibraryTreeEditor(file);
		var tree = editorTreeViewer(editor);
		var resource = loadedLibraryResource(tree, file);
		var library = (Library) resource.getContents().getFirst();
		var books = libraryBooks(library).toArray();
		activatePart(editor);

		assertRowsForEditorSelection(editor, tree, table, library, books);
		assertRowsForEditorSelection(editor, tree, table, resource, books);
		assertRowsForEditorSelection(editor, tree, table, library.getWriters().getFirst());
	}

	private void assertRowsForEditorSelection(EmfTreeEditor editor, TreeViewer tree,
			TableViewer table, Object input, Object... expectedRows) {
		select(tree, input);
		assertPartSelection(editor, tree, input);
		assertSame(input, table.getInput());
		assertTableRowDataIgnoringOrder(table, expectedRows);
	}

	private static List<Book> libraryBooks(Library library) {
		var books = new ArrayList<Book>();
		library.getStock().stream().filter(Book.class::isInstance).map(Book.class::cast).forEach(books::add);
		assertEquals("Fixture book count", BOOK_TITLES.size(), books.size());
		return books;
	}

	/**
	 * Clears the editor selection, so that the following selection must
	 * repopulate the empty table, then selects the element in the editor tree
	 * and checks the selection reached the table view through the workbench.
	 */
	private void selectAndAssertBooksDisplayed(EmfTreeEditor editor, TreeViewer editorTree, TableViewer table,
			Object element, List<Book> expectedBooks) {
		clearSelection(editorTree);
		assertTrue(getWorkbenchWindow().getSelectionService().getSelection().isEmpty());
		assertNull(table.getInput());
		assertEquals(0, table.getTable().getItemCount());

		select(editorTree, element);
		assertPartSelection(editor, editorTree, element);
		assertSame(element, table.getInput());
		assertBooksDisplayed(table, expectedBooks);
	}

	private static void assertBooksDisplayed(TableViewer viewer, List<Book> expectedBooks) {
		var items = viewer.getTable().getItems();
		assertEquals("Displayed book count", BOOK_TITLES.size(), items.length);
		for (String title : BOOK_TITLES) {
			var matches = expectedBooks.stream().filter(book -> title.equals(book.getTitle())).toList();
			assertEquals("Fixture books with title " + title, 1, matches.size());
			var row = findUniqueItemByData(items, matches.get(0));
			assertCellText(row, TITLE_HEADER, title);
			assertCellText(row, AUTHOR_HEADER, WRITER_LABEL);
		}
	}
}
