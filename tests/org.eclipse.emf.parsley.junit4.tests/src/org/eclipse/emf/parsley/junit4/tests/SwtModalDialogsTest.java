/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectComboItem;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogAllowingProgress;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogs;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.InvocationTargetException;

import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyShellBasedTest;
import org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.Expectation;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Shell;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises modal dialog handling with real JFace dialogs on the standalone SWT display.
 *
 * @author Lorenzo Bettini
 */
public class SwtModalDialogsTest extends AbstractEmfParsleyShellBasedTest {

	private static final int TIMEOUT_MILLIS = 5000;
	private static final Expectation FIRST = new Expectation("First", "Proceed?", "Continue");
	private static final Expectation SECOND = new Expectation("Second", "Finished", "OK");

	@Before
	public void showOwner() {
		getShell().open();
	}

	@Test
	public void handlesDialogsInOrderIncludingOneOpenedByTheFirstButton() {
		var second = dialog(getShell(), "Second", "Finished", "OK");
		var first = new MessageDialog(getShell(), "First", null, "Proceed?", MessageDialog.QUESTION, 0,
				"Cancel", "&Continue") {
			@Override
			protected void buttonPressed(int buttonId) {
				super.buttonPressed(buttonId);
				assertEquals(0, second.open());
			}
		};
		first.create();
		runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, () -> assertEquals(1, first.open()), FIRST, SECOND);
		assertEquals(0, getShell().getShells().length);
	}

	@Test
	public void emptyExpectationIgnoresExistingAndUnrelatedShells() {
		var otherOwner = new Shell(getDisplay());
		var existing = dialog(getShell(), "First", "Proceed?", "Continue");
		var unrelated = dialog(otherOwner, "First", "Proceed?", "Continue");
		existing.setBlockOnOpen(false);
		unrelated.setBlockOnOpen(false);
		try {
			existing.open();
			runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, () -> {
				unrelated.open();
				assertTrue(unrelated.getShell().isVisible());
			});
			assertFalse(existing.getShell().isDisposed());
		} finally {
			unrelated.close();
			existing.close();
			otherOwner.dispose();
		}
	}

	@Test
	public void reportsAMissingDialogWhenTheOperationReturns() {
		var failure = assertThrows(AssertionError.class,
				() -> runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, () -> { }, FIRST));
		assertTrue(failure.getMessage(), failure.getMessage().contains("Missing expected modal dialogs"));
	}

	@Test
	public void rejectsAnOutOfOrderDialog() {
		var second = dialog(getShell(), "Second", "Finished", "OK");
		var failure = assertThrows(AssertionError.class,
				() -> runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, second::open, FIRST, SECOND));
		assertTrue(failure.getMessage(), failure.getMessage().contains("Unexpected modal dialog 'Second'"));
		assertTrue(failure.getMessage(), failure.getMessage().contains("First"));
		assertEquals(SWT.DEFAULT, second.getReturnCode());
	}

	@Test
	public void rejectsAnUnexpectedDialogWithNoExpectations() {
		var dialog = dialog(getShell(), "First", "Proceed?", "Continue");
		var failure = assertThrows(AssertionError.class,
				() -> runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, dialog::open));
		assertTrue(failure.getMessage(), failure.getMessage().contains("no further dialogs"));
		assertEquals(SWT.DEFAULT, dialog.getReturnCode());
	}

	@Test
	public void rejectsMissingAndAmbiguousControls() {
		var wrongMessage = dialog(getShell(), "First", "Other question", "Continue");
		var missing = assertThrows(AssertionError.class,
				() -> runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, wrongMessage::open, FIRST));
		assertTrue(missing.getMessage(), missing.getMessage().contains("message containing 'Proceed?'"));

		var twoButtons = dialog(getShell(), "First", "Proceed?", "Continue", "&Continue");
		var ambiguous = assertThrows(AssertionError.class,
				() -> runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, twoButtons::open, FIRST));
		assertTrue(ambiguous.getMessage(), ambiguous.getMessage().contains("button 'Continue'"));
		assertEquals(SWT.DEFAULT, twoButtons.getReturnCode());
	}

	@Test
	public void timesOutIfTheSelectedButtonLeavesTheDialogOpen() {
		var dialog = new MessageDialog(getShell(), "First", null, "Proceed?", MessageDialog.QUESTION, 0, "Continue") {
			@Override
			protected void buttonPressed(int buttonId) {
				// This dialog deliberately stays open after selection.
			}
		};
		var failure = assertThrows(AssertionError.class,
				() -> runWithExpectedDialogs(getShell(), 1000, dialog::open, FIRST));
		assertTrue(failure.getMessage(), failure.getMessage().contains("deadline expired"));
		assertEquals(0, getShell().getShells().length);
	}

	@Test
	public void preservesTheOperationFailureAndClearsObservation() {
		var original = new AssertionError("Operation failed");
		var extra = dialog(getShell(), "First", "Proceed?", "Continue");
		assertSame(original, assertThrows(AssertionError.class,
				() -> runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, () -> {
					extra.open();
					throw original;
				})));
		assertEquals(1, original.getSuppressed().length);
		assertTrue(original.getSuppressed()[0].getMessage().contains("Unexpected modal dialog"));
		assertEquals(0, getShell().getShells().length);

		var next = dialog(getShell(), "First", "Proceed?", "Continue");
		runWithExpectedDialogs(getShell(), TIMEOUT_MILLIS, () -> assertEquals(0, next.open()), FIRST);
	}

	@Test
	public void interactsWithControlsInAnOwnedModalDialog() {
		var dialog = dialog(getShell(), "First", "Proceed?", "Cancel", "Continue");
		runWithExpectedDialog(getShell(), TIMEOUT_MILLIS, () -> assertEquals(1, dialog.open()),
				"First", shell -> pressDialogButton(shell, "Continue"));
	}

	@Test
	public void clearsObservationAfterDialogInteractionFails() {
		var original = new AssertionError("Interaction failed");
		var dialog = dialog(getShell(), "First", "Proceed?", "Continue");
		var failure = assertThrows(AssertionError.class, () -> runWithExpectedDialog(getShell(), TIMEOUT_MILLIS,
				dialog::open, "First", shell -> { throw original; }));
		assertSame(original, failure.getCause());
		assertEquals(0, getShell().getShells().length);

		var next = dialog(getShell(), "First", "Proceed?", "Continue");
		runWithExpectedDialog(getShell(), TIMEOUT_MILLIS, () -> assertEquals(0, next.open()),
				"First", shell -> pressDialogButton(shell, "Continue"));
	}

	@Test
	public void allowsProgressDialogsOnlyWhenRequested() {
		runWithExpectedDialogAllowingProgress(getShell(), TIMEOUT_MILLIS,
				() -> assertEquals(1, confirmationWithProgress(() -> { }).open()),
				"First", shell -> pressDialogButton(shell, "Continue"));
		assertEquals(0, getShell().getShells().length);

		assertThrows(AssertionError.class, () -> runWithExpectedDialog(getShell(), TIMEOUT_MILLIS,
				() -> confirmationWithProgress(() -> { }).open(), "First", shell -> pressDialogButton(shell, "Continue")));
		assertEquals(0, getShell().getShells().length);
	}

	@Test
	public void rejectsOtherDialogsShownDuringAllowedProgress() {
		var nested = dialog(getShell(), "Second", "Finished", "OK");
		var failure = assertThrows(AssertionError.class, () -> runWithExpectedDialogAllowingProgress(getShell(),
				TIMEOUT_MILLIS, () -> confirmationWithProgress(nested::open).open(), "First",
				shell -> pressDialogButton(shell, "Continue")));
		assertTrue(failure.getMessage(), failure.getMessage().contains("Unexpected modal dialog 'Second'"));
		assertEquals(0, getShell().getShells().length);
	}

	private MessageDialog confirmationWithProgress(Runnable work) {
		return new MessageDialog(getShell(), "First", null, "Proceed?", MessageDialog.QUESTION, 0,
				"Cancel", "Continue") {
			@Override
			protected void buttonPressed(int buttonId) {
				try {
					new ProgressMonitorDialog(getShell()).run(false, false, monitor -> work.run());
				} catch (InvocationTargetException | InterruptedException e) {
					throw new AssertionError(e);
				}
				super.buttonPressed(buttonId);
			}
		};
	}

	@Test
	public void pressesMnemonicButtonOnceWithoutClosingShell() {
		var button = button("&Apply");
		var selections = new int[1];
		button.addListener(SWT.Selection, event -> selections[0]++);

		pressDialogButton(getShell(), "Apply");

		assertEquals(1, selections[0]);
		assertFalse(getShell().isDisposed());
	}

	@Test
	public void rejectsUnavailableDialogButtons() {
		button("Hidden").setVisible(false);
		button("Disabled").setEnabled(false);
		button("Duplicate");
		button("&Duplicate");

		for (var label : new String[] { "Missing", "Hidden", "Disabled", "Duplicate" }) {
			assertThrows(label, AssertionError.class, () -> pressDialogButton(getShell(), label));
		}
	}

	@Test
	public void selectsExactComboItemAndNotifiesOnce() {
		var combo = new Combo(getShell(), SWT.READ_ONLY);
		combo.setItems("Choice", "", "Duplicate", "Duplicate");
		combo.select(0);
		var selections = new int[1];
		combo.addListener(SWT.Selection, event -> selections[0]++);

		selectComboItem(combo, "");
		assertEquals(1, combo.getSelectionIndex());
		assertThrows(AssertionError.class, () -> selectComboItem(combo, "Missing"));
		assertThrows(AssertionError.class, () -> selectComboItem(combo, "Duplicate"));
		assertEquals(1, selections[0]);
	}

	private Button button(String text) {
		var button = new Button(getShell(), SWT.PUSH);
		button.setText(text);
		return button;
	}

	private static MessageDialog dialog(Shell owner, String title, String message, String... buttons) {
		return new MessageDialog(owner, title, null, message, MessageDialog.QUESTION, 0, buttons);
	}
}
