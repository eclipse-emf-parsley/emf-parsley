/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.ui.util;

import org.eclipse.swt.widgets.TreeItem;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Objects;
import java.util.stream.IntStream;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;

/**
 * Selection actions for live SWT controls.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class SwtControlActions {

	private SwtControlActions() {
	}

	/**
	 * Selects an exact item label and delivers one SWT selection event.
	 *
	 * @param combo the live, enabled combo on the caller's SWT thread
	 * @param label the item label, which may be empty
	 * @throws AssertionError if the control is unavailable or the label is not unique
	 * @throws NullPointerException if the label is null
	 */
	public static void selectComboItem(Combo combo, String label) {
		Objects.requireNonNull(label);
		requireEnabledControl(combo);
		var items = combo.getItems();
		var matches = IntStream.range(0, items.length).filter(index -> label.equals(items[index])).toArray();
		assertEquals("Expected one combo item labeled '" + label + "'", 1, matches.length);
		combo.select(matches[0]);
		combo.notifyListeners(SWT.Selection, new Event());
	}

	/**
	 * Delivers one SWT selection event to a push button.
	 *
	 * @param button the live, enabled push button on the caller's SWT thread
	 * @throws AssertionError if the button is unavailable or is not a push button
	 */
	public static void pressButton(Button button) {
		requireEnabledControl(button);
		assertTrue("Expected a push button", (button.getStyle() & SWT.PUSH) != 0);
		button.notifyListeners(SWT.Selection, new Event());
	}

	/**
	 * Delivers one SWT double-click event of the first mouse button.
	 *
	 * This is not a complete mouse gesture: it delivers no mouse down or up, and
	 * changes neither the selection, the focus nor the active shell. Establish any
	 * of these that the listeners under test depend on before calling it, for
	 * example with {@link #selectTreeItem(TreeItem)}. The event has no location.
	 * If a listener opens a blocking dialog, this method returns after it closes.
	 *
	 * @param control the live, enabled control on the caller's SWT thread
	 * @throws AssertionError if the control is unavailable
	 */
	public static void doubleClick(Control control) {
		requireEnabledControl(control);
		var event = new Event();
		event.button = 1;
		control.notifyListeners(SWT.MouseDoubleClick, event);
	}

	/**
	 * Delivers one SWT key-down event for a character, as if it was typed with the
	 * given modifiers.
	 *
	 * The event reaches the listeners of the control only. The native widget does
	 * not handle the key, so no text is inserted, and no traversal or key up
	 * follows. The focus does not change and is not required.
	 *
	 * @param control the live, enabled control on the caller's SWT thread
	 * @param stateMask the pressed modifiers, such as {@link SWT#CTRL}, or {@link SWT#NONE}
	 * @param character the character of the key, such as {@link SWT#ESC}
	 * @throws AssertionError if the control is unavailable
	 */
	public static void sendKeyDown(Control control, int stateMask, char character) {
		requireEnabledControl(control);
		var event = new Event();
		event.stateMask = stateMask;
		event.keyCode = character;
		event.character = character;
		control.notifyListeners(SWT.KeyDown, event);
	}

	/**
	 * Selects a live tree item as the only selection and delivers one SWT
	 * selection event for it, as a click on the item would.
	 *
	 * @param item the live item of an enabled tree on the caller's SWT thread
	 * @throws AssertionError if the item or its tree is unavailable, or the
	 *         item is not the only selected item afterward
	 */
	public static void selectTreeItem(TreeItem item) {
		assertTrue("Expected a live tree item", item != null && !item.isDisposed());
		var tree = item.getParent();
		requireEnabledControl(tree);
		tree.setSelection(item);
		var event = new Event();
		event.item = item;
		tree.notifyListeners(SWT.Selection, event);
		assertArrayEquals("Selected tree items", new TreeItem[] { item }, tree.getSelection());
	}

	private static void requireEnabledControl(Control control) {
		assertTrue("Expected a live control", control != null && !control.isDisposed());
		assertSame("Expected the control's SWT thread", control.getDisplay(), Display.getCurrent());
		assertTrue("Expected an enabled control: " + control, control.isEnabled());
	}
	/**
	 * Expands a live tree item, delivering SWT Expand to materialize JFace children.
	 * Call on the owning SWT thread. Already expanded items receive no event.
	 * @param item the live item
	 * @throws AssertionError if the item is not expanded afterward
	 */
	public static void expandTreeItem(TreeItem item) {
		if (!item.getExpanded()) {
			var event = new Event();
			event.item = item;
			// SWT's setter alone does not materialize JFace children.
			item.getParent().notifyListeners(SWT.Expand, event);
			item.setExpanded(true);
		}
		assertTrue("Expanded tree item " + item.getText(), item.getExpanded());
	}


}
