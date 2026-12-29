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

import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Item;

/**
 * Waits for materialized viewer items on the owning SWT display thread.
 *
 * @author Lorenzo Bettini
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

	private static void awaitItem(StructuredViewer viewer, Object data, boolean present) {
		var description = "viewer item for " + data + (present ? " to appear" : " to disappear");
		SwtEventWait.waitUntil(viewer.getControl().getDisplay(), description, TIMEOUT_MILLIS,
				() -> hasItemWithData(rootItems(viewer), data) == present);
	}

	private static Item[] rootItems(StructuredViewer viewer) {
		return switch (viewer) {
		case TableViewer table -> table.getTable().getItems();
		case TreeViewer tree -> tree.getTree().getItems();
		default -> throw new IllegalArgumentException("Expected a table or tree viewer: " + viewer);
		};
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
