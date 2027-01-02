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
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;

/**
 * Immediate assertions on live controls, called on their owning SWT thread.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class ControlAssertions {

	private ControlAssertions() {
	}

	/**
	 * Checks checkbox style and selection.
	 *
	 * @param button the live button on its owning SWT thread
	 * @param checked the expected selection state
	 * @throws AssertionError if the style or selection differs
	 */
	public static void assertCheckbox(Button button, boolean checked) {
		assertTrue("not a checkbox", (button.getStyle() & SWT.CHECK) != 0);
		assertEquals(checked, button.getSelection());
	}

	/**
	 * Checks ordered combo items and selection index.
	 *
	 * @param combo the live combo on its owning SWT thread
	 * @param expectedElements the exact item texts joined by comma and space
	 * @param selected the expected selection index, or -1 for no selection
	 * @throws AssertionError if the joined items or the selection index differ
	 */
	public static void assertCombo(Combo combo, String expectedElements, int selected) {
		assertEquals(expectedElements, String.join(", ", combo.getItems()));
		assertEquals(selected, combo.getSelectionIndex());
	}

	/**
	 * Finds exactly one matching descendant of a live composite on its SWT thread.
	 * The root itself is excluded. Visibility, enabled state and editability are
	 * independent of this lookup.
	 *
	 * @param <C> expected control type
	 * @param root the live search scope
	 * @param type expected descendant type
	 * @param matches observational predicate that must leave the widget hierarchy intact
	 * @param description description of the match for diagnostics
	 * @return the unique matching live child or deeper descendant
	 * @throws AssertionError if the scope is missing or disposed, the caller is
	 *         off its SWT thread, or the match count differs from one
	 */
	public static <C extends Control> C assertAndGetUniqueDescendant(Composite root, Class<C> type,
			Predicate<? super C> matches, String description) {
		assertTrue("Expected a live composite for " + description, root != null && !root.isDisposed());
		assertTrue("Search for " + description + " must run on the composite's SWT thread",
				Display.getCurrent() == root.getDisplay());
		var found = new ArrayList<C>();
		collectDescendants(root, type, matches, found);
		assertEquals("Expected one " + type.getName() + " for " + description + " under " + root,
				1, found.size());
		return found.getFirst();
	}

	private static <C extends Control> void collectDescendants(Composite parent, Class<C> type,
			Predicate<? super C> matches, List<C> found) {
		for (var child : parent.getChildren()) {
			if (type.isInstance(child) && matches.test(type.cast(child))) {
				found.add(type.cast(child));
			}
			if (child instanceof Composite composite) {
				collectDescendants(composite, type, matches, found);
			}
		}
	}
}
