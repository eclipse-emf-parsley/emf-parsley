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

import java.util.List;

import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableFormView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableView;
import org.eclipse.emf.parsley.views.OnSelectionTreeFormView;
import org.eclipse.jface.viewers.TableViewer;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises selection delivery from the contributed editor to workbench viewers.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyOnSelectionWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String CUSTOM_TABLE_VIEW_ID = "org.eclipse.emf.parsley.tests.views.librarybookstableviewcustomcontentprovider";
	private static final String TREE_FORM_VIEW_ID = "org.eclipse.emf.parsley.treeformview";
	private static final String TITLE_HEADER = "title";
	private static final String AUTHOR_HEADER = "author";

	private LibraryEditorFixture source;

	@Before
	public void openSourceEditor() throws Exception {
		source = openLibraryEditorFixture();
	}

	@Test
	public void rendersCustomTableRowsForEditorSelections() throws Exception {
		var view = openView(CUSTOM_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		var table = viewTableViewer(view);
		findColumnIndex(table.getTable(), AUTHOR_HEADER);
		findColumnIndex(table.getTable(), TITLE_HEADER);
		var library = source.library();
		var writer = library.getWriters().getFirst();
		var books = libraryBooks();
		assertSameElementsIgnoringOrder(books, writer.getBooks());
		activatePart(source.editor());

		select(source.tree(), library);
		assertRenderedBooks(table, library, books);

		clearSelection(source.tree());
		assertTrue(getWorkbenchWindow().getSelectionService().getSelection().isEmpty());
		assertNull(table.getInput());
		assertEquals(0, table.getTable().getItemCount());

		select(source.tree(), source.resource());
		assertRenderedBooks(table, source.resource(), books);

		select(source.tree(), writer);
		assertRenderedBooks(table, writer, books);
	}

	@Test
	public void reopenedTableReceivesNewEditorSelection() throws Exception {
		var firstView = openView(CUSTOM_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		var firstTable = viewTableViewer(firstView);
		var library = source.library();
		var writer = library.getWriters().getFirst();
		var books = libraryBooks().toArray();
		activatePart(source.editor());
		select(source.tree(), library);
		assertTableSelection(firstTable, library, books);

		var firstControl = firstTable.getControl();
		closeView(CUSTOM_TABLE_VIEW_ID);
		assertNull(findView(CUSTOM_TABLE_VIEW_ID));
		assertTrue("The closed view control is not disposed", firstControl.isDisposed());
		select(source.tree(), source.resource());
		assertPartSelection(source.editor(), source.tree(), source.resource());

		var reopenedView = openView(CUSTOM_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class);
		assertNotSame(firstView, reopenedView);
		var reopenedTable = viewTableViewer(reopenedView);
		activatePart(source.editor());
		clearSelection(source.tree());
		assertTableRowDataIgnoringOrder(reopenedTable);

		select(source.tree(), writer);

		assertTableSelection(reopenedTable, writer, books);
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
		var writer = source.library().getWriters().getFirst();
		assertEquals(2, writer.getBooks().size());
		activatePart(source.editor());

		select(source.tree(), writer);

		assertTableSelection(table, writer, writer.getBooks().toArray());
	}

	@Test
	public void deliversEditorSelectionToTreeFormMaster() throws Exception {
		var treeForm = openView(TREE_FORM_VIEW_ID, OnSelectionTreeFormView.class);
		var master = viewTreeViewer(treeForm);
		var library = source.library();
		activatePart(source.editor());

		select(source.tree(), library);

		assertPartSelection(source.editor(), source.tree(), library);
		assertSame(library, master.getInput());
		var writer = library.getWriters().getFirst();
		assertEquals("Writer Lorenzo Bettini", findUniqueItemByData(master.getTree().getItems(), writer).getText());
	}

	private void assertDefaultTableTracksEditorSelection(TableViewer table) {
		var library = source.library();
		var books = libraryBooks().toArray();
		var writer = library.getWriters().getFirst();
		activatePart(source.editor());

		select(source.tree(), library);
		assertTableSelection(table, library, books);

		select(source.tree(), source.resource());
		assertTableSelection(table, source.resource(), books);

		select(source.tree(), writer);
		assertTableSelection(table, writer);
	}

	private void assertTableSelection(TableViewer table, Object input, Object... expectedRows) {
		assertPartSelection(source.editor(), source.tree(), input);
		assertSame(input, table.getInput());
		assertTableRowDataIgnoringOrder(table, expectedRows);
	}

	private List<Book> libraryBooks() {
		var books = source.library().getBooks();
		assertEquals("Fixture book count", 2, books.size());
		return books;
	}

	private void assertRenderedBooks(TableViewer table, Object input, List<Book> books) {
		assertTableSelection(table, input, books.toArray());
		for (String title : List.of("Lorenzo's Book", "Another Book")) {
			var matches = books.stream().filter(book -> title.equals(book.getTitle())).toList();
			assertEquals("Fixture books with title " + title, 1, matches.size());
			var row = findUniqueItemByData(table.getTable().getItems(), matches.getFirst());
			assertCellText(row, TITLE_HEADER, title);
			assertCellText(row, AUTHOR_HEADER, "Writer Lorenzo Bettini");
		}
	}
}
