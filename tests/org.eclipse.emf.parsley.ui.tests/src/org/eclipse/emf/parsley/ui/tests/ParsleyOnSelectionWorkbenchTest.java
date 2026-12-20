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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryTreeViewWithResourceURI;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.Test;

/**
 * Exercises EMF Parsley views and editors contributed to the running
 * workbench, together with the workbench selection service.
 *
 * @author Lorenzo Bettini
 */
public class ParsleyOnSelectionWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String LIBRARY_TREE_VIEW_ID = "org.eclipse.emf.parsley.tests.swtbot.views.libraryview";

	private static final String BOOKS_TABLE_VIEW_ID = "org.eclipse.emf.parsley.tests.swtbot.views.librarybookstableviewcustomcontentprovider";

	private static final String TREE_EDITOR_ID = "org.eclipse.emf.parsley.editors.treeEditor";

	private static final String SHARED_LIBRARY_URI = "platform:/plugin/org.eclipse.emf.parsley.tests.views/fixtures/MyTestProject/My.extlibrary";

	private static final String LIBRARY_LABEL = "Library My Library";

	private static final String WRITER_LABEL = "Writer Lorenzo Bettini";

	private static final String TITLE_HEADER = "title";

	private static final String AUTHOR_HEADER = "author";

	private static final List<String> EXPECTED_BOOK_ROWS = sorted(Arrays.asList(
			"Lorenzo's Book | " + WRITER_LABEL,
			"Another Book | " + WRITER_LABEL));

	@Test
	public void testOnSelectionLibraryTreeViewWithResourceURI() throws Exception {
		var view = openView(LIBRARY_TREE_VIEW_ID, TestOnSelectionLibraryTreeViewWithResourceURI.class);
		var viewer = viewViewer(view, TreeViewer.class);
		assertEquals(SHARED_LIBRARY_URI, TestOnSelectionLibraryTreeViewWithResourceURI.resourceUri);
		var resource = getLoadedResource(viewer, URI.createURI(SHARED_LIBRARY_URI));
		var library = (Library) resource.getContents().get(0);
		var writer = library.getWriters().get(0);

		var resourceItem = itemWithData(viewer.getTree().getItems(), resource);
		assertEquals(SHARED_LIBRARY_URI, resourceItem.getText());
		viewer.expandToLevel(resource, 1);
		var libraryItem = itemWithData(resourceItem.getItems(), library);
		assertEquals(LIBRARY_LABEL, libraryItem.getText());
		viewer.expandToLevel(library, 1);
		var writerItem = itemWithData(libraryItem.getItems(), writer);
		assertEquals(WRITER_LABEL, writerItem.getText());
	}

	@Test
	public void testOnSelectionLibraryBooksTableViewWithCustomContentProvider() throws Exception {
		var file = importLibraryProject();
		var view = openView(BOOKS_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		var table = viewViewer(view, TableViewer.class);
		// as in the original test, the headers are shown before any selection
		columnIndex(table.getTable(), AUTHOR_HEADER);
		columnIndex(table.getTable(), TITLE_HEADER);

		var editor = openEditor(file, TREE_EDITOR_ID, EmfTreeEditor.class);
		var editorTree = editorViewer(editor, TreeViewer.class);
		var resource = getLoadedResource(editorTree, platformResourceURI(file));
		var library = (Library) resource.getContents().get(0);
		var writer = library.getWriters().get(0);
		var books = libraryBooks(library);
		assertSameElements(books, writer.getBooks());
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
		var firstTable = viewViewer(firstView, TableViewer.class);
		var editor = openEditor(file, TREE_EDITOR_ID, EmfTreeEditor.class);
		var editorTree = editorViewer(editor, TreeViewer.class);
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
		assertEditorSelection(editor, editorTree, resource);

		var reopenedView = openView(BOOKS_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		assertNotSame(firstView, reopenedView);
		var reopenedTable = viewViewer(reopenedView, TableViewer.class);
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

	private static URI platformResourceURI(IFile file) {
		return URI.createPlatformResourceURI(file.getFullPath().toString(), true);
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
		editorTree.setSelection(StructuredSelection.EMPTY);
		assertTrue(getWorkbenchWindow().getSelectionService().getSelection().isEmpty());
		assertNull(table.getInput());
		assertEquals(0, table.getTable().getItemCount());

		select(editorTree, element);
		assertEditorSelection(editor, editorTree, element);
		assertSame(element, table.getInput());
		assertBooksDisplayed(table, expectedBooks);
	}

	private static void select(TreeViewer viewer, Object element) {
		viewer.setSelection(new StructuredSelection(element), true);
	}

	private void assertEditorSelection(EmfTreeEditor editor, TreeViewer editorTree, Object expected) {
		assertSingleSelection("editor viewer", expected, editorTree.getSelection());
		ISelectionProvider provider = editor.getSite().getSelectionProvider();
		assertNotNull("The editor has no registered selection provider", provider);
		assertSingleSelection("registered selection provider", expected, provider.getSelection());
		assertSingleSelection("workbench selection service", expected,
				getWorkbenchWindow().getSelectionService().getSelection());
	}

	private static void assertSingleSelection(String source, Object expected, ISelection selection) {
		assertTrue(source + " selection is not structured: " + selection,
				selection instanceof IStructuredSelection);
		var structured = (IStructuredSelection) selection;
		assertEquals(source + " selection: " + structured, 1, structured.size());
		assertSame(source + " selection", expected, structured.getFirstElement());
	}

	private static void assertBooksDisplayed(TableViewer viewer, List<Book> expectedBooks) {
		var table = viewer.getTable();
		var titleColumn = columnIndex(table, TITLE_HEADER);
		var authorColumn = columnIndex(table, AUTHOR_HEADER);
		var displayedBooks = new ArrayList<Object>();
		var displayedRows = new ArrayList<String>();
		for (TableItem item : table.getItems()) {
			displayedBooks.add(item.getData());
			displayedRows.add(item.getText(titleColumn) + " | " + item.getText(authorColumn));
		}
		assertSameElements(expectedBooks, displayedBooks);
		assertEquals(EXPECTED_BOOK_ROWS, sorted(displayedRows));
	}

	private static int columnIndex(Table table, String header) {
		TableColumn[] columns = table.getColumns();
		var headers = new ArrayList<String>();
		for (int i = 0; i < columns.length; i++) {
			if (header.equals(columns[i].getText())) {
				return i;
			}
			headers.add(columns[i].getText());
		}
		throw new AssertionError("No column '" + header + "' in " + headers);
	}

	private static TreeItem itemWithData(TreeItem[] items, Object data) {
		TreeItem found = null;
		for (TreeItem item : items) {
			if (item.getData() == data) {
				assertNull("More than one tree item shows " + data, found);
				found = item;
			}
		}
		assertNotNull("No tree item shows " + data, found);
		return found;
	}

	/**
	 * Compares by identity, ignoring the order, which is not part of the
	 * contract.
	 */
	private static void assertSameElements(List<?> expected, List<?> actual) {
		assertEquals("Elements: " + actual, expected.size(), actual.size());
		for (Object element : expected) {
			assertTrue("Missing " + element + " in " + actual, actual.stream().anyMatch(e -> e == element));
		}
	}

	private static List<String> sorted(List<String> strings) {
		var result = new ArrayList<>(strings);
		Collections.sort(result);
		return result;
	}
}
