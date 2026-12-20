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

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findColumnIndex;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryTreeViewWithResourceURI;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.junit.Test;

/**
 * Exercises EMF Parsley views and editors contributed to the running
 * workbench, together with the workbench selection service.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyOnSelectionWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String LIBRARY_TREE_VIEW_ID = "org.eclipse.emf.parsley.tests.swtbot.views.libraryview";

	private static final String BOOKS_TABLE_VIEW_ID = "org.eclipse.emf.parsley.tests.swtbot.views.librarybookstableviewcustomcontentprovider";

	private static final String TREE_EDITOR_ID = "org.eclipse.emf.parsley.editors.treeEditor";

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
		assertEquals(SHARED_LIBRARY_URI, resourceItem.getText());
		viewer.expandToLevel(resource, 1);
		var libraryItem = findUniqueItemByData(resourceItem.getItems(), library);
		assertEquals(LIBRARY_LABEL, libraryItem.getText());
		viewer.expandToLevel(library, 1);
		var writerItem = findUniqueItemByData(libraryItem.getItems(), writer);
		assertEquals(WRITER_LABEL, writerItem.getText());
	}

	@Test
	public void testOnSelectionLibraryBooksTableViewWithCustomContentProvider() throws Exception {
		var file = importLibraryProject();
		var view = openView(BOOKS_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		var table = viewTableViewer(view);
		// as in the original test, the headers are shown before any selection
		findColumnIndex(table.getTable(), AUTHOR_HEADER);
		findColumnIndex(table.getTable(), TITLE_HEADER);

		var editor = openEditor(file, TREE_EDITOR_ID, EmfTreeEditor.class);
		var editorTree = editorTreeViewer(editor);
		var resource = getLoadedResource(editorTree, platformResourceURI(file));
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
		var file = importLibraryProject();
		var firstView = openView(BOOKS_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		var firstTable = viewTableViewer(firstView);
		var editor = openEditor(file, TREE_EDITOR_ID, EmfTreeEditor.class);
		var editorTree = editorTreeViewer(editor);
		var resource = getLoadedResource(editorTree, platformResourceURI(file));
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

	private IFile importLibraryProject() throws Exception {
		var project = importProject(LibraryFixtures.bundle(), LibraryFixtures.PROJECT_DIRECTORY);
		assertEquals(LibraryFixtures.PROJECT_NAME, project.getName());
		var file = project.getFile(LibraryFixtures.MODEL_FILENAME);
		assertTrue(file + " was not imported", file.isAccessible());
		return file;
	}

	private static List<Book> libraryBooks(Library library) {
		var books = new ArrayList<Book>();
		library.getStock().stream().filter(Book.class::isInstance).map(Book.class::cast).forEach(books::add);
		assertEquals(2, books.size());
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
		var table = viewer.getTable();
		var titleColumn = findColumnIndex(table, TITLE_HEADER);
		var authorColumn = findColumnIndex(table, AUTHOR_HEADER);
		var items = table.getItems();
		assertEquals("Displayed book count", expectedBooks.size(), items.length);
		for (String title : BOOK_TITLES) {
			var book = expectedBooks.stream()
					.filter(candidate -> title.equals(candidate.getTitle()))
					.findFirst()
					.orElseThrow(() -> new AssertionError("Missing fixture book with title " + title));
			var row = findUniqueItemByData(items, book);
			assertEquals("Title for " + book, title, row.getText(titleColumn));
			assertEquals("Author for " + book, WRITER_LABEL, row.getText(authorColumn));
		}
	}
}
