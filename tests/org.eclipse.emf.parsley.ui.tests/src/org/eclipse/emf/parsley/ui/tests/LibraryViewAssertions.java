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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.VideoCassette;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Item;

/**
 * Checks the model and rendered rows of the contributed Library fixtures.
 *
 * @author Lorenzo Bettini
 */
final class LibraryViewAssertions {

	private LibraryViewAssertions() {
	}

	static void assertBookRows(TableViewer table, Book... books) {
		assertSameElementsIgnoringOrder(List.of(books),
				Arrays.stream(table.getTable().getItems()).map(Item::getData).toList());
	}

	static void assertBookTitle(TableViewer table, Book book, String title) {
		assertCellText(findUniqueItemByData(table.getTable().getItems(), book), "title", title);
	}

	static void assertWriterDisplayed(TreeViewer tree, Library library, Writer writer) {
		var root = findUniqueItemByData(tree.getTree().getItems(), library);
		assertEquals("Writer Lorenzo Bettini", findUniqueItemByData(root.getItems(), writer).getText());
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
