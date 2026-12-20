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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Map;

import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.Table;

/**
 * Immediate assertions on JFace selections, SWT widgets and object identities.
 * Read live widgets on their owning SWT thread.
 *
 * @author Lorenzo Bettini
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
	 * Finds a unique exact column header on the table's SWT thread.
	 *
	 * @param table the live table
	 * @param header the exact header text
	 * @return the column's zero-based creation index, used by SWT item accessors
	 * @throws AssertionError if no column or multiple columns match
	 */
	public static int findColumnIndex(Table table, String header) {
		var headers = new ArrayList<String>();
		for (var column : table.getColumns()) {
			headers.add(column.getText());
		}
		int index = headers.indexOf(header);
		assertTrue("No column '" + header + "' in " + headers, index >= 0);
		assertEquals("More than one column '" + header + "' in " + headers, index, headers.lastIndexOf(header));
		return index;
	}

	/**
	 * Finds the unique item whose data is the given object. Searches only the
	 * supplied materialized items on their SWT thread.
	 *
	 * @param <T> the SWT item type
	 * @param items the live items to inspect
	 * @param data the expected widget data, compared by identity
	 * @return the matching item
	 * @throws AssertionError if no item or multiple items match
	 */
	public static <T extends Item> T findUniqueItemByData(T[] items, Object data) {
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
}
