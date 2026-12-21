/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelection;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findColumnIndex;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyShellBasedTest;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.Test;

/**
 * Exercises the common viewer assertions with standalone SWT and JFace.
 *
 * @author Lorenzo Bettini
 */
public class ViewerAssertionsTest extends AbstractEmfParsleyShellBasedTest {

	@Test
	public void singleSelectionRequiresStructuredSelectionOfOneIdenticalObject() {
		var expected = new String("book");
		var equal = new String("book");
		assertSingleSelection("viewer", expected, new StructuredSelection(expected));
		for (ISelection selection : List.of((ISelection) () -> false, StructuredSelection.EMPTY,
				new StructuredSelection(List.of(expected, equal)), new StructuredSelection(equal))) {
			var failure = assertThrows(AssertionError.class,
					() -> assertSingleSelection("viewer", expected, selection));
			assertTrue(failure.getMessage(), failure.getMessage().contains("viewer selection"));
		}
	}

	@Test
	public void comparesIdentityCountsRegardlessOfOrder() {
		var first = new String("book");
		var second = new String("book");
		var expected = List.of(first, second, first);
		assertSameElementsIgnoringOrder(expected, List.of(first, first, second));
		var wrongCounts = assertThrows(AssertionError.class,
				() -> assertSameElementsIgnoringOrder(expected, List.of(second, first, second)));
		assertTrue(wrongCounts.getMessage(), wrongCounts.getMessage().contains("Occurrences of book"));
		assertThrows(AssertionError.class,
				() -> assertSameElementsIgnoringOrder(List.of(first), List.of(second)));
		assertThrows(AssertionError.class,
				() -> assertSameElementsIgnoringOrder(expected, List.of(first, first, second, second)));
	}

	@Test
	public void findsUniqueExactHeaderByCreationIndex() {
		syncExecVoid(() -> {
			var table = new Table(getShell(), SWT.NONE);
			new TableColumn(table, SWT.NONE).setText("title");
			new TableColumn(table, SWT.NONE).setText("author");
			table.setColumnOrder(new int[] { 1, 0 });
			assertEquals(1, findColumnIndex(table, "author"));
			var missing = assertThrows(AssertionError.class, () -> findColumnIndex(table, "Author"));
			assertTrue(missing.getMessage(), missing.getMessage().contains("No column 'Author' in [title, author]"));
			new TableColumn(table, SWT.NONE).setText("author");
			var ambiguous = assertThrows(AssertionError.class, () -> findColumnIndex(table, "author"));
			assertTrue(ambiguous.getMessage(), ambiguous.getMessage().contains("More than one column 'author'"));
		});
	}

	@Test
	public void findsUniqueItemByIdentityOnlyAmongSuppliedItems() {
		syncExecVoid(() -> {
			var tree = new Tree(getShell(), SWT.NONE);
			var root = new TreeItem(tree, SWT.NONE);
			var equal = new TreeItem(tree, SWT.NONE);
			var expected = new String("book");
			root.setData(expected);
			equal.setData(new String("book"));
			assertSame(root, findUniqueItemByData(tree.getItems(), expected));

			var child = new TreeItem(root, SWT.NONE);
			child.setData("chapter");
			var missing = assertThrows(AssertionError.class, () -> findUniqueItemByData(tree.getItems(), "chapter"));
			assertTrue(missing.getMessage(), missing.getMessage().contains("No item shows chapter"));
			assertSame(child, findUniqueItemByData(root.getItems(), "chapter"));

			equal.setData(expected);
			var ambiguous = assertThrows(AssertionError.class, () -> findUniqueItemByData(tree.getItems(), expected));
			assertTrue(ambiguous.getMessage(), ambiguous.getMessage().contains("More than one item shows book"));
		});
	}
}
