/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.ui.util;


import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;

/**
 * Immediate assertions on JFace selections, SWT widgets and object identities.
 * Read live widgets on their owning SWT thread.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class ViewerAssertions {

	private ViewerAssertions() {
	}

	/**
	 * Checks that a structured selection contains exactly the expected object.
	 *
	 * @param source a description of the selection's source
	 * @param expected the expected element, compared by identity
	 * @param selection the selection to check
	 * @throws AssertionError if the selection is missing or unstructured, has
	 *         a size other than one, or contains a different object
	 */
	public static void assertSingleSelection(String source, Object expected, ISelection selection) {
		assertTrue(source + " selection is not structured: " + selection,
				selection instanceof IStructuredSelection);
		var structured = (IStructuredSelection) selection;
		assertEquals(source + " selection: " + structured, 1, structured.size());
		assertSame(source + " selection", expected, structured.getFirstElement());
	}

	/**
	 * Checks that exactly one column has the expected header on the table's SWT thread.
	 *
	 * @param table the live table
	 * @param header the exact header text
	 * @return the column's zero-based creation index, used by SWT item accessors
	 * @throws AssertionError if no column or multiple columns match
	 */
	public static int assertAndGetColumnIndex(Table table, String header) {
		return assertAndGetColumnIndex(columnHeaders(table), header);
	}

	/**
	 * Checks that exactly one column has the expected header on the tree's SWT thread.
	 *
	 * @param tree the live tree
	 * @param header the exact header text
	 * @return the zero-based creation index, used by SWT item accessors
	 * @throws AssertionError if no column or multiple columns match
	 */
	public static int assertAndGetColumnIndex(Tree tree, String header) {
		return assertAndGetColumnIndex(columnHeaders(tree), header);
	}

	/**
	 * Reads explicit headers in creation order, including empty and repeated text.
	 *
	 * @param table the live table, accessed on its owning SWT thread
	 * @return an immutable snapshot, empty if there are no explicit columns
	 */
	public static List<String> columnHeaders(Table table) {
		return Arrays.stream(table.getColumns()).map(TableColumn::getText).toList();
	}

	/**
	 * Reads explicit headers in creation order, including empty and repeated text.
	 *
	 * @param tree the live tree, accessed on its owning SWT thread
	 * @return an immutable snapshot, empty if there are no explicit columns
	 */
	public static List<String> columnHeaders(Tree tree) {
		return Arrays.stream(tree.getColumns()).map(TreeColumn::getText).toList();
	}

	private static int assertAndGetColumnIndex(List<String> headers, String header) {
		int index = headers.indexOf(header);
		assertTrue("No column '" + header + "' in " + headers, index >= 0);
		assertEquals("More than one column '" + header + "' in " + headers, index, headers.lastIndexOf(header));
		return index;
	}

	/**
	 * Reads first-column text in the supplied item order.
	 *
	 * @param items live, already populated table items on their owning SWT thread
	 * @return raw text with a newline after each row, or an empty string
	 */
	public static String tableItemsRepresentation(TableItem[] items) {
		var buffer = new StringBuilder();
		for (TableItem item : items) {
			buffer.append(item.getText()).append('\n');
		}
		return buffer.toString();
	}

	/**
	 * Reads first-column text in depth-first preorder, in SWT sibling order.
	 * Includes existing items under collapsed nodes. This traversal is for
	 * populated nonvirtual trees and performs no expansion or population.
	 *
	 * @param items live starting items at depth zero on their owning SWT thread
	 * @param indentWidth spaces added at each level
	 * @return raw text with a newline after each item, or an empty string
	 */
	public static String treeItemsRepresentation(TreeItem[] items, int indentWidth) {
		var buffer = new StringBuilder();
		appendTreeItems(items, buffer, 0, indentWidth);
		return buffer.toString();
	}

	private static void appendTreeItems(TreeItem[] items, StringBuilder buffer, int indent, int indentWidth) {
		for (TreeItem item : items) {
			for (int i = 0; i < indent; i++) {
				buffer.append(' ');
			}
			buffer.append(item.getText()).append('\n');
			appendTreeItems(item.getItems(), buffer, indent + indentWidth, indentWidth);
		}
	}

	/**
	 * Compares the first-column labels of the supplied rows in order.
	 *
	 * @param items live, already populated table items on their owning SWT thread
	 * @param expected the expected snapshot, trimmed with carriage returns removed
	 * @throws AssertionError if the normalized snapshots differ
	 */
	public static void assertTableLabels(TableItem[] items, CharSequence expected) {
		assertLabelSnapshot(expected, () -> tableItemsRepresentation(items));
	}

	/**
	 * Compares the first-column labels of existing tree items in depth-first
	 * preorder, with two spaces per level.
	 *
	 * @param items live starting items in a populated nonvirtual tree on its owning SWT thread
	 * @param expected the expected snapshot, trimmed with carriage returns removed
	 * @throws AssertionError if the normalized snapshots differ
	 */
	public static void assertTreeLabels(TreeItem[] items, CharSequence expected) {
		assertLabelSnapshot(expected, () -> treeItemsRepresentation(items, 2));
	}

	/**
	 * Compares snapshots after trimming each whole string and removing carriage
	 * returns. Normalizes the expected value before invoking the supplier once
	 * on the caller's thread.
	 *
	 * @param expected the expected snapshot
	 * @param actual supplies the observed snapshot synchronously
	 * @throws AssertionError if the normalized snapshots differ
	 */
	public static void assertLabelSnapshot(CharSequence expected, Supplier<String> actual) {
		assertEquals(normalizeSnapshot(expected.toString()), normalizeSnapshot(actual.get()));
	}

	private static String normalizeSnapshot(String text) {
		return text.trim().replace("\r", "");
	}

	/**
	 * Checks exact text at a table item's zero-based creation column.
	 *
	 * @param item the live, populated item on its owning SWT thread
	 * @param columnIndex the creation index, or zero for an implicit column
	 * @param expected the exact cell text
	 * @throws AssertionError if the index is invalid or the text differs
	 */
	public static void assertCellText(TableItem item, int columnIndex, String expected) {
		assertCellText(item, columnIndex, expected, null);
	}

	/**
	 * Checks exact text at a uniquely named table column.
	 *
	 * @param item the live, populated item on its owning SWT thread
	 * @param header the exact explicit header
	 * @param expected the exact cell text
	 * @throws AssertionError if the header is missing or ambiguous, or the text differs
	 */
	public static void assertCellText(TableItem item, String header, String expected) {
		assertCellText(item, assertAndGetColumnIndex(item.getParent(), header), expected, header);
	}

	private static void assertCellText(TableItem item, int columnIndex, String expected, String header) {
		assertValidColumnIndex(columnIndex, item.getParent().getColumnCount());
		assertEquals(cellDescription(item, columnIndex, header), expected, item.getText(columnIndex));
	}

	/**
	 * Checks exact text at a tree item's zero-based creation column.
	 *
	 * @param item the live, populated item on its owning SWT thread
	 * @param columnIndex the creation index, or zero for an implicit column
	 * @param expected the exact cell text
	 * @throws AssertionError if the index is invalid or the text differs
	 */
	public static void assertCellText(TreeItem item, int columnIndex, String expected) {
		assertCellText(item, columnIndex, expected, null);
	}

	/**
	 * Checks exact text at a uniquely named tree column.
	 *
	 * @param item the live, populated item on its owning SWT thread
	 * @param header the exact explicit header
	 * @param expected the exact cell text
	 * @throws AssertionError if the header is missing or ambiguous, or the text differs
	 */
	public static void assertCellText(TreeItem item, String header, String expected) {
		assertCellText(item, assertAndGetColumnIndex(item.getParent(), header), expected, header);
	}

	private static void assertCellText(TreeItem item, int columnIndex, String expected, String header) {
		assertValidColumnIndex(columnIndex, item.getParent().getColumnCount());
		assertEquals(cellDescription(item, columnIndex, header), expected, item.getText(columnIndex));
	}

	private static void assertValidColumnIndex(int index, int columnCount) {
		assertTrue("Invalid column index " + index + " for " + columnCount
				+ " explicit columns (columnless widgets have implicit column 0)",
				index >= 0 && index < Math.max(1, columnCount));
	}

	private static String cellDescription(Item item, int index, String header) {
		return "Cell in " + item + " at column " + index + (header == null ? "" : " ('" + header + "')");
	}

	/**
	 * Checks that exactly one of the supplied materialized items holds the given
	 * object as its data. Call on the items' SWT thread.
	 *
	 * @param <T> the SWT item type
	 * @param items the live items to inspect
	 * @param data the expected widget data, compared by identity
	 * @return the matching item
	 * @throws AssertionError if no item or multiple items match
	 */
	public static <T extends Item> T assertAndGetUniqueItemByData(T[] items, Object data) {
		T found = null;
		for (T item : items) {
			if (item.getData() == data) {
				assertTrue("More than one item shows " + data + " in " + Arrays.toString(items), found == null);
				found = item;
			}
		}
		assertTrue("No item shows " + data + " in " + Arrays.toString(items), found != null);
		return found;
	}

	/**
	 * Checks that the materialized rows contain exactly the expected data
	 * objects by identity, including repeated occurrences, in any order.
	 *
	 * @param viewer the live, populated table viewer on its owning SWT thread
	 * @param expected the expected row data
	 * @throws AssertionError if the row data identities or occurrence counts differ
	 */
	public static void assertTableRowDataIgnoringOrder(TableViewer viewer, Object... expected) {
		assertSameElementsIgnoringOrder(Arrays.asList(expected), displayedElements(viewer));
	}

	/**
	 * Takes a snapshot of the data of table rows or materialized top-level
	 * tree items in display order. Includes repeated references and null data.
	 * Read a populated, nonvirtual viewer on its owning SWT thread. Tree
	 * children are outside the scope of this operation.
	 *
	 * @param viewer the live table or tree viewer
	 * @return an immutable snapshot of the item data
	 * @throws IllegalArgumentException if the viewer is neither a table nor a tree viewer
	 */
	public static List<Object> displayedElements(StructuredViewer viewer) {
		return Arrays.stream(topLevelItems(viewer)).map(Item::getData).toList();
	}

	static Item[] topLevelItems(StructuredViewer viewer) {
		return switch (viewer) {
		case TableViewer table -> table.getTable().getItems();
		case TreeViewer tree -> tree.getTree().getItems();
		default -> throw new IllegalArgumentException("Expected a table or tree viewer: " + viewer);
		};
	}

	/**
	 * Checks that two lists contain identical references in the same order,
	 * including repeated occurrences.
	 *
	 * @param expected the expected occurrences in order
	 * @param actual the observed occurrences in order
	 * @throws AssertionError if the sizes or identities at any position differ
	 */
	public static void assertSameElementsInOrder(List<?> expected, List<?> actual) {
		assertEquals("Number of elements", expected.size(), actual.size());
		var actualElements = actual.iterator();
		int index = 0;
		for (var element : expected) {
			assertSame("Element at index " + index++, element, actualElements.next());
		}
	}

	/**
	 * Checks that both collections contain each object the same number of
	 * times, regardless of iteration order.
	 *
	 * @param expected the expected occurrences
	 * @param actual the observed occurrences
	 * @throws AssertionError if any identity has different occurrence counts
	 */
	public static void assertSameElementsIgnoringOrder(Collection<?> expected, Collection<?> actual) {
		var expectedCounts = identityCounts(expected);
		var actualCounts = identityCounts(actual);
		expectedCounts.forEach((element, count) ->
				assertCount(element, count, actualCounts.getOrDefault(element, 0)));
		actualCounts.forEach((element, count) ->
				assertCount(element, expectedCounts.getOrDefault(element, 0), count));
	}

	private static Map<Object, Integer> identityCounts(Collection<?> elements) {
		Map<Object, Integer> counts = new IdentityHashMap<>();
		for (Object element : elements) {
			counts.merge(element, 1, Integer::sum);
		}
		return counts;
	}

	private static void assertCount(Object element, int expected, int actual) {
		assertEquals("Occurrences of " + element + " (identity 0x"
				+ Integer.toHexString(System.identityHashCode(element)) + ")", expected, actual);
	}

	/**
	 * Checks the identity of the sole item selected in a live tree.
	 *
	 * @param source description of the selection's source
	 * @param tree the live tree, accessed on its owning SWT thread
	 * @param expected the expected selected item
	 * @throws AssertionError if the tree is unavailable, the caller is off its
	 *         SWT thread, or the actual selection has a different count or item
	 */
	public static void assertSingleSelectedItem(String source, Tree tree, TreeItem expected) {
		assertTrue(source + ": expected a live tree", tree != null && !tree.isDisposed());
		assertTrue(source + ": expected the tree's SWT thread", Display.getCurrent() == tree.getDisplay());
		assertSelectedItem(source, tree.getSelection(), expected);
	}

	/**
	 * Checks the identity of the sole item selected in a live table.
	 *
	 * @param source description of the selection's source
	 * @param table the live table, accessed on its owning SWT thread
	 * @param expected the expected selected item
	 * @throws AssertionError if the table is unavailable, the caller is off its
	 *         SWT thread, or the actual selection has a different count or item
	 */
	public static void assertSingleSelectedItem(String source, Table table, TableItem expected) {
		assertTrue(source + ": expected a live table", table != null && !table.isDisposed());
		assertTrue(source + ": expected the table's SWT thread", Display.getCurrent() == table.getDisplay());
		assertSelectedItem(source, table.getSelection(), expected);
	}

	private static void assertSelectedItem(String source, Item[] selected, Item expected) {
		assertEquals(source + " selected item count", 1, selected.length);
		assertSame(source + " selected item", expected, selected[0]);
	}

	/**
	 * Asserts one top-level property row and its displayed value on the SWT thread.
	 * @param tree the live two-column property tree
	 * @param name the property label
	 * @param value the expected value text
	 * @throws AssertionError if the row is missing, ambiguous or has another value
	 */
	public static void assertProperty(Tree tree, String name, String value) {
		assertCellText(assertAndGetPropertyItem(tree, name), 1, value);
	}

	/**
	 * Checks that exactly one top-level property row has the given label on the SWT thread.
	 * @param tree the live two-column property tree
	 * @param name the property label
	 * @return the row's live item
	 * @throws AssertionError if the row is missing or ambiguous
	 */
	public static TreeItem assertAndGetPropertyItem(Tree tree, String name) {
		var matches = Arrays.stream(tree.getItems()).filter(item -> name.equals(item.getText(0))).toList();
		assertEquals("Expected one property named " + name + " in "
				+ Arrays.stream(tree.getItems()).map(TreeItem::getText).toList(), 1, matches.size());
		return matches.getFirst();
	}
}
