/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableRowDataIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.VideoCassette;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;

/**
 * Checks the model and rendered rows of the contributed Library fixtures.
 *
 * @author Lorenzo Bettini
 */
final class LibraryViewAssertions {

	private LibraryViewAssertions() {
	}

	static void assertBookTitle(TableViewer table, Book book, String title) {
		assertCellText(assertAndGetUniqueItemByData(table.getTable().getItems(), book), "title", title);
	}

	static void assertInitialBookTitles(TableViewer table, Library library) {
		var books = library.getBooks();
		assertBookTitle(table, books.getFirst(), "Lorenzo's Book");
		assertBookTitle(table, books.getLast(), "Another Book");
	}

	/**
	 * Checks the columns of the configured Book type and that the rows are
	 * exactly the Library's Books, with their titles already rendered.
	 */
	static void assertBookTable(TableViewer table, Library library) {
		assertBookColumns(table);
		assertBookRows(table, library);
	}

	/**
	 * Checks that the columns are the features of the configured Book type.
	 */
	static void assertBookColumns(TableViewer table) {
		assertEquals(List.of("publicationDate", "copies", "borrowers", "title", "pages", "category", "author"),
				columnHeaders(table.getTable()));
	}

	/**
	 * Checks that the rows are exactly the Library's Books, with their titles
	 * already rendered.
	 */
	static void assertBookRows(TableViewer table, Library library) {
		assertTableRowDataIgnoringOrder(table, library.getBooks().toArray());
		assertInitialBookTitles(table, library);
	}

	static void assertWriterDisplayed(TreeViewer tree, Library library, Writer writer) {
		var root = assertAndGetUniqueItemByData(tree.getTree().getItems(), library);
		assertEquals("Writer Lorenzo Bettini", assertAndGetUniqueItemByData(root.getItems(), writer).getText());
	}

	static void assertWriterRemoved(Library library) {
		assertTrue(library.getWriters().isEmpty());
		for (var item : library.getStock()) {
			if (item instanceof Book book) {
				assertNull(book.getAuthor());
			} else if (item instanceof VideoCassette video) {
				assertTrue(video.getCast().isEmpty());
			}
		}
	}
}
