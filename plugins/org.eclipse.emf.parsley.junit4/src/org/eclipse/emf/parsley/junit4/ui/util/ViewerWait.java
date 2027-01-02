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

import java.util.Arrays;
import java.util.List;

import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;

/**
 * Waits for materialized viewer items, cells and selections on the owning
 * SWT display thread.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class ViewerWait {

	private static final int TIMEOUT_MILLIS = 5000;

	private ViewerWait() {
	}

	/**
	 * Waits up to five seconds for a table row or tree root with the given data.
	 * Call on the live viewer's display thread.
	 *
	 * @param viewer the live table or tree viewer
	 * @param data the expected widget data, compared by identity
	 * @throws IllegalArgumentException if the viewer is neither a table nor a tree viewer
	 * @throws AssertionError if the item is not observed before the deadline
	 */
	public static void awaitItemPresent(StructuredViewer viewer, Object data) {
		awaitItem(viewer, data, true);
	}

	/**
	 * Waits up to five seconds for a table row or tree root to be absent.
	 * Call on the live viewer's display thread, after a known item was acted on.
	 *
	 * @param viewer the live table or tree viewer
	 * @param data the widget data of the prior item, compared by identity
	 * @throws IllegalArgumentException if the viewer is neither a table nor a tree viewer
	 * @throws AssertionError if the item is still present when the deadline expires
	 */
	public static void awaitItemAbsent(StructuredViewer viewer, Object data) {
		awaitItem(viewer, data, false);
	}

	/**
	 * Waits up to five seconds for a direct child of an expanded root.
	 * Call on the live viewer's display thread.
	 *
	 * @param viewer the live tree viewer
	 * @param parent the root's widget data, compared by identity
	 * @param child the expected child's widget data, compared by identity
	 * @throws AssertionError if the child under the expanded root is not observed before the deadline
	 */
	public static void awaitTreeChildPresent(TreeViewer viewer, Object parent, Object child) {
		awaitTreeChild(viewer, parent, child, true);
	}

	/**
	 * Waits up to five seconds for a direct child to be absent from an expanded
	 * root. Call on the live viewer's display thread, after verifying the child
	 * was displayed. An absent or collapsed root does not satisfy the wait.
	 *
	 * @param viewer the live tree viewer
	 * @param parent the root's widget data, compared by identity
	 * @param child the prior child's widget data, compared by identity
	 * @throws AssertionError if an expanded root without the child is not observed before the deadline
	 */
	public static void awaitTreeChildAbsent(TreeViewer viewer, Object parent, Object child) {
		awaitTreeChild(viewer, parent, child, false);
	}

	/**
	 * Waits up to five seconds for a materialized table row or tree item, at
	 * any depth, with the given data. Call on the live viewer's display thread.
	 *
	 * @param viewer the live table or tree viewer
	 * @param element the expected widget data, compared by identity
	 * @throws IllegalArgumentException if the viewer is neither a table nor a tree viewer
	 * @throws AssertionError if the item is not observed before the deadline
	 */
	public static void awaitElementDisplayed(StructuredViewer viewer, Object element) {
		awaitElement(viewer, element, true);
	}

	/**
	 * Waits up to five seconds until no materialized table row or tree item,
	 * at any depth, has the given data. A collapsed tree does not materialize
	 * its children, so first observe the element with
	 * {@link #awaitElementDisplayed(StructuredViewer, Object)} or an immediate
	 * check. Call on the live viewer's display thread.
	 *
	 * @param viewer the live table or tree viewer
	 * @param element the widget data of the prior item, compared by identity
	 * @throws IllegalArgumentException if the viewer is neither a table nor a tree viewer
	 * @throws AssertionError if an item is still present when the deadline expires
	 */
	public static void awaitElementNotDisplayed(StructuredViewer viewer, Object element) {
		awaitElement(viewer, element, false);
	}

	/**
	 * Waits up to five seconds until the viewer's selection consists of exactly
	 * the given element. Call on the live viewer's display thread.
	 *
	 * @param viewer the live viewer
	 * @param element the expected selected element, compared by identity
	 * @throws AssertionError if the selection is not observed before the deadline
	 */
	public static void awaitSingleSelection(StructuredViewer viewer, Object element) {
		SwtEventWait.waitUntil(viewer.getControl().getDisplay(), "single selection of " + element, TIMEOUT_MILLIS,
				() -> {
					var selection = viewer.getStructuredSelection();
					return selection.size() == 1 && selection.getFirstElement() == element;
				});
	}

	/**
	 * Waits up to five seconds for the cell of a materialized row or tree item
	 * to render the expected text. The item is looked up by identity at each
	 * observation, so it can be recreated by a refresh. Call on the live
	 * viewer's display thread.
	 *
	 * @param viewer the live table or tree viewer
	 * @param element the item's widget data, compared by identity
	 * @param header the unique header of the column
	 * @param expected the expected cell text
	 * @throws IllegalArgumentException if the viewer is neither a table nor a tree viewer
	 * @throws AssertionError if the header is not unique or the text is not
	 *         observed before the deadline
	 */
	public static void awaitCellText(StructuredViewer viewer, Object element, String header, String expected) {
		int column = switch (viewer) {
		case TableViewer table -> ViewerAssertions.assertAndGetColumnIndex(table.getTable(), header);
		case TreeViewer tree -> ViewerAssertions.assertAndGetColumnIndex(tree.getTree(), header);
		default -> throw new IllegalArgumentException("Expected a table or tree viewer: " + viewer);
		};
		SwtEventWait.waitUntil(viewer.getControl().getDisplay(),
				header + " cell of " + element + " to render " + expected, TIMEOUT_MILLIS,
				() -> expected.equals(cellText(findItem(ViewerAssertions.topLevelItems(viewer), element), column)));
	}

	/**
	 * Waits up to five seconds for a materialized table row or tree item, at
	 * any depth, to render the expected text through {@link Item#getText()},
	 * that is, the first column of a table or the main label of a tree. The
	 * item is looked up by identity at each observation, so it can be
	 * recreated by a refresh. Call on the live viewer's display thread.
	 *
	 * @param viewer the live table or tree viewer
	 * @param element the item's widget data, compared by identity
	 * @param expected the expected item text
	 * @throws IllegalArgumentException if the viewer is neither a table nor a tree viewer
	 * @throws AssertionError if the text is not observed before the deadline
	 */
	public static void awaitElementText(StructuredViewer viewer, Object element, String expected) {
		SwtEventWait.waitUntil(viewer.getControl().getDisplay(), "item of " + element + " to render " + expected,
				TIMEOUT_MILLIS, () -> {
					var item = findItem(ViewerAssertions.topLevelItems(viewer), element);
					return item != null && expected.equals(item.getText());
				});
	}

	/**
	 * Waits up to five seconds until exactly one top-level row of a property
	 * tree has the given label and displays the expected value, as checked
	 * immediately by {@link ViewerAssertions#assertProperty(Tree, String, String)}.
	 * Rows are looked up at each observation, so they can be recreated by a
	 * refresh. Call on the tree's display thread.
	 *
	 * @param tree the live two-column property tree
	 * @param name the property label
	 * @param value the expected value text
	 * @throws AssertionError if the value is not observed before the deadline
	 */
	public static void awaitProperty(Tree tree, String name, String value) {
		SwtEventWait.waitUntil(tree.getDisplay(), "property " + name + " to display " + value, TIMEOUT_MILLIS,
				() -> Arrays.stream(tree.getItems()).filter(item -> name.equals(item.getText(0)))
						.map(item -> item.getText(1)).toList().equals(List.of(value)));
	}

	private static String cellText(Item item, int column) {
		return switch (item) {
		case TableItem row -> row.getText(column);
		case TreeItem treeItem -> treeItem.getText(column);
		case null, default -> null;
		};
	}

	private static void awaitElement(StructuredViewer viewer, Object element, boolean present) {
		var description = "viewer item for " + element + (present ? " to be displayed" : " to be removed");
		SwtEventWait.waitUntil(viewer.getControl().getDisplay(), description, TIMEOUT_MILLIS,
				() -> (findItem(ViewerAssertions.topLevelItems(viewer), element) != null) == present);
	}

	private static Item findItem(Item[] items, Object element) {
		for (var item : items) {
			if (item.getData() == element) {
				return item;
			}
			if (item instanceof TreeItem treeItem) {
				var child = findItem(treeItem.getItems(), element);
				if (child != null) {
					return child;
				}
			}
		}
		return null;
	}

	private static void awaitItem(StructuredViewer viewer, Object data, boolean present) {
		var description = "viewer item for " + data + (present ? " to appear" : " to disappear");
		SwtEventWait.waitUntil(viewer.getControl().getDisplay(), description, TIMEOUT_MILLIS,
				() -> hasItemWithData(ViewerAssertions.topLevelItems(viewer), data) == present);
	}

	private static void awaitTreeChild(TreeViewer viewer, Object parent, Object child, boolean present) {
		var tree = viewer.getTree();
		var description = "tree child " + child + " under " + parent + (present ? " to appear" : " to disappear");
		SwtEventWait.waitUntil(tree.getDisplay(), description, TIMEOUT_MILLIS,
				() -> Arrays.stream(tree.getItems()).anyMatch(root -> root.getData() == parent && root.getExpanded()
						&& hasItemWithData(root.getItems(), child) == present));
	}

	private static boolean hasItemWithData(Item[] items, Object data) {
		return Arrays.stream(items).anyMatch(item -> item.getData() == data);
	}
}
