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

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;

/**
 * Immediate assertions on live controls, called on their owning SWT thread.
 *
 * @author Lorenzo Bettini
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
}
