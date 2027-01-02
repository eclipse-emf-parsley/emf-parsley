/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.ui.util;

import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.sendKeyDown;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;

/**
 * Opens the JFace content assist popup of a control and accepts its proposals.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class ContentAssistTestUtils {

	private ContentAssistTestUtils() {
	}

	/**
	 * Presses Ctrl+Space in a control and returns the popup that this opens. The
	 * content assist of the control must use that shortcut and must have at least
	 * one proposal. Other child shells of the control's shell are ignored.
	 *
	 * The popup stays open until a proposal is accepted or the caller closes it.
	 * Processing events in the meantime can also close it, if the focus moves.
	 *
	 * @param control the live, enabled control on the caller's SWT thread
	 * @return the shell of the new popup
	 * @throws AssertionError if the control is unavailable or the shortcut does not
	 *         open exactly one shell
	 */
	public static Shell openContentAssist(Control control) {
		assertTrue("Expected a live control", control != null && !control.isDisposed());
		var parent = control.getShell();
		var existing = List.of(parent.getShells());
		sendKeyDown(control, SWT.CTRL, ' ');
		var opened = Arrays.stream(parent.getShells()).filter(shell -> !existing.contains(shell)).toList();
		assertEquals("Content assist popups opened for " + control, 1, opened.size());
		return opened.getFirst();
	}

	/**
	 * Returns the labels of the proposals in the order of the popup.
	 *
	 * @param popup the open popup on the caller's SWT thread
	 * @return the proposal labels
	 * @throws AssertionError if the popup is unavailable or has no proposal table
	 */
	public static List<String> proposalLabels(Shell popup) {
		return Arrays.stream(proposalTable(popup).getItems()).map(TableItem::getText).toList();
	}

	/**
	 * Selects the proposal with an exact label and accepts it, as a double click on
	 * it would. JFace then closes the popup and applies the proposal to the control.
	 *
	 * @param popup the open popup on the caller's SWT thread
	 * @param label the complete label of the proposal
	 * @throws AssertionError if the popup is unavailable, the label is not unique, or
	 *         the popup is still open afterward
	 */
	public static void acceptProposal(Shell popup, String label) {
		var proposals = proposalTable(popup);
		var matches = Arrays.stream(proposals.getItems()).filter(item -> label.equals(item.getText())).toList();
		assertEquals("Expected one proposal labeled '" + label + "'", 1, matches.size());
		proposals.setSelection(matches.getFirst());
		proposals.notifyListeners(SWT.Selection, new Event());
		proposals.notifyListeners(SWT.DefaultSelection, new Event());
		assertTrue("Accepting a proposal closes the popup", popup.isDisposed());
	}

	private static Table proposalTable(Shell popup) {
		return assertAndGetUniqueDescendant(popup, Table.class, table -> true, "content proposals");
	}
}
