/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.ui.util;

import static java.util.Objects.requireNonNull;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import org.eclipse.jface.action.LegacyActionTools;
import org.eclipse.jface.dialogs.ProgressMonitorDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;

/**
 * Handles blocking modal dialogs opened by a synchronous SWT operation.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class SwtModalDialogs {

	private static final int MODAL_STYLES = SWT.PRIMARY_MODAL | SWT.APPLICATION_MODAL | SWT.SYSTEM_MODAL | SWT.SHEET;

	private SwtModalDialogs() {
	}

	/**
	 * Text to match in one modal dialog.
	 *
	 * @param title exact shell title
	 * @param messageFragment substring of a unique visible message label
	 * @param buttonText text of a unique visible and enabled button, without its mnemonic marker
	 * @author Lorenzo Bettini
	 * @since 1.21
	 */
	public record Expectation(String title, String messageFragment, String buttonText) {
		/**
		 * Creates a dialog expectation using the supplied matching texts.
		 *
		 * @param title exact shell title
		 * @param messageFragment substring of a unique visible message label
		 * @param buttonText text of a unique visible and enabled button, without its mnemonic marker
		 * @throws NullPointerException if any text is null
		 */
		public Expectation {
			requireNonNull(title);
			requireNonNull(messageFragment);
			requireNonNull(buttonText);
		}
	}

	/**
	 * Runs an operation on the owner's SWT thread and handles its expected
	 * modal dialogs in order. Only modal shells first shown during the
	 * observation and owned by the supplied shell or its descendants are in scope.
	 * Shells already visible when observation starts are ignored.
	 * The operation must open its dialogs on this display and allow the modal
	 * event loop to dispatch events. Use a test process deadline for operations
	 * that block without dispatching events or block on a shell outside this scope.
	 * <p>
	 * With no expectations, any in-scope modal dialog shown before the operation
	 * returns is a failure. Include bounded dispatch inside the operation to
	 * observe specific deferred interactions. Dialogs shown after the operation
	 * returns are outside the observation period.
	 *
	 * @param owner the live owner shell on the current SWT thread
	 * @param timeoutMillis positive limit for the entire dialog sequence
	 * @param operation the synchronous operation to run once
	 * @param expected dialogs to handle in order, or no arguments to expect none
	 * @throws AssertionError if the caller is off the SWT thread, or dialogs are
	 *         missing, unexpected, ambiguous or still open after the operation
	 * @throws IllegalArgumentException if the timeout is not positive
	 * @throws NullPointerException if the owner, operation or expectations are null
	 */
	public static void runWithExpectedDialogs(Shell owner, int timeoutMillis, Runnable operation,
			Expectation... expected) {
		var responses = Arrays.stream(expected)
				.map(dialog -> new Response(dialog.title(), shell -> answerMessageDialog(shell, dialog)))
				.toList();
		run(owner, timeoutMillis, operation, responses, false);
	}

	/**
	 * Runs an operation and interacts with exactly one newly shown owned modal shell.
	 * The operation must open the shell on the owner's SWT thread and allow its modal
	 * event loop to dispatch. The interaction runs on that thread and must close the shell.
	 * Use a test process deadline for operations that block outside the observed event loop.
	 *
	 * @param owner the live owner shell on the current SWT thread
	 * @param timeoutMillis positive deadline for the interaction
	 * @param operation the operation to run once
	 * @param title exact shell title
	 * @param interact interaction with the matched live shell, called once
	 * @throws AssertionError if the caller is off the SWT thread, the dialog is missing,
	 *         unexpected or still open, or the interaction fails
	 * @throws IllegalArgumentException if the timeout is not positive
	 * @throws NullPointerException if any object argument is null
	 */
	public static void runWithExpectedDialog(Shell owner, int timeoutMillis, Runnable operation, String title,
			Consumer<Shell> interact) {
		runWithExpectedDialog(owner, timeoutMillis, operation, title, interact, false);
	}

	/**
	 * Like {@link #runWithExpectedDialog(Shell, int, Runnable, String, Consumer)},
	 * but also allows the operation to show JFace {@link ProgressMonitorDialog}s,
	 * which report progress and close themselves when their work completes.
	 * Use it only when the tested operation legitimately runs under such a
	 * dialog, for example a save confirmed in the expected dialog. Every other
	 * modal shell in scope, including one opened over a progress dialog,
	 * remains subject to the same checks.
	 *
	 * @param owner the live owner shell on the current SWT thread
	 * @param timeoutMillis positive deadline for the interaction
	 * @param operation the operation to run once
	 * @param title exact shell title of the expected dialog
	 * @param interact interaction with the matched live shell, called once
	 * @throws AssertionError if the caller is off the SWT thread, the dialog is
	 *         missing, another dialog is unexpected, any observed dialog is
	 *         still open, or the interaction fails
	 * @throws IllegalArgumentException if the timeout is not positive
	 * @throws NullPointerException if any object argument is null
	 */
	public static void runWithExpectedDialogAllowingProgress(Shell owner, int timeoutMillis, Runnable operation,
			String title, Consumer<Shell> interact) {
		runWithExpectedDialog(owner, timeoutMillis, operation, title, interact, true);
	}

	private static void runWithExpectedDialog(Shell owner, int timeoutMillis, Runnable operation, String title,
			Consumer<Shell> interact, boolean allowProgress) {
		requireNonNull(title);
		requireNonNull(interact);
		run(owner, timeoutMillis, operation, List.of(new Response(title, shell -> {
			interact.accept(shell);
			assertTrue("Interaction left modal dialog open: " + title, shell.isDisposed());
		})), allowProgress);
	}

	private record Response(String title, Consumer<Shell> interact) {
	}

	private static void run(Shell owner, int timeoutMillis, Runnable operation, List<Response> responses,
			boolean allowProgress) {
		requireNonNull(operation);
		assertTrue("Expected a live dialog owner", !requireNonNull(owner).isDisposed());
		assertSame("Expected the owner's SWT thread", owner.getDisplay(), Display.getCurrent());
		if (timeoutMillis <= 0) {
			throw new IllegalArgumentException("Timeout must be positive");
		}
		var observation = new Observation(owner, responses, allowProgress);
		Throwable operationFailure = null;
		try {
			observation.start(timeoutMillis);
			operation.run();
			observation.checkComplete();
		} catch (RuntimeException | Error failure) {
			operationFailure = failure;
			throw failure;
		} finally {
			try {
				observation.stop();
			} catch (RuntimeException | Error failure) {
				observation.recordFailure("Could not stop observing modal dialogs", failure);
			}
			if (observation.failure != null) {
				if (operationFailure == null) {
					throw observation.failure;
				}
				operationFailure.addSuppressed(observation.failure);
			}
		}
	}

	private static void answerMessageDialog(Shell shell, Expectation dialog) {
		var title = shell.getText();
		assertAndGetUniqueDescendant(shell, Label.class,
				label -> label.isVisible() && label.getText().contains(dialog.messageFragment()),
				"message containing '" + dialog.messageFragment() + "' in '" + title + "'");
		pressDialogButton(shell, dialog.buttonText());
	}

	/**
	 * Presses the unique visible dialog button with the given mnemonic-stripped text.
	 * The button's listener determines whether the dialog closes.
	 *
	 * @param shell the live dialog shell on the caller's SWT thread
	 * @param text the exact button label without mnemonic markers
	 * @throws AssertionError if the shell or button is unavailable or the match is ambiguous
	 * @throws NullPointerException if the label is null
	 */
	public static void pressDialogButton(Shell shell, String text) {
		requireNonNull(text);
		var button = assertAndGetUniqueDescendant(shell, Button.class,
				candidate -> candidate.isVisible()
						&& LegacyActionTools.removeMnemonics(candidate.getText()).equals(text),
				"dialog button '" + text + "'");
		SwtControlActions.pressButton(button);
	}

	private static final class Observation {
		private final Shell owner;
		private final Display display;
		private final List<Response> expected;
		private final boolean allowProgress;
		private final Set<Shell> existing;
		private final Set<Shell> observed = new LinkedHashSet<>();
		private final ArrayDeque<Shell> pending = new ArrayDeque<>();
		private final Listener showListener = this::onShow;
		private final Runnable responder = this::respond;
		private final Runnable deadline = this::timeOut;
		private int next;
		private AssertionError failure;

		private Observation(Shell owner, List<Response> expected, boolean allowProgress) {
			this.owner = owner;
			this.display = owner.getDisplay();
			this.expected = expected;
			this.allowProgress = allowProgress;
			this.existing = Arrays.stream(display.getShells()).filter(Shell::isVisible).collect(Collectors.toSet());
		}

		private void start(int timeoutMillis) {
			display.addFilter(SWT.Show, showListener);
			display.timerExec(timeoutMillis, deadline);
		}

		private void onShow(Event event) {
			if (event.widget instanceof Shell shell && (shell.getStyle() & MODAL_STYLES) != 0
					&& !existing.contains(shell) && owns(shell)
					&& !(allowProgress && shell.getData() instanceof ProgressMonitorDialog)
					&& observed.add(shell)) {
				pending.addLast(shell);
				display.timerExec(0, responder);
			}
		}

		private boolean owns(Shell shell) {
			for (var parent = shell.getParent(); parent instanceof Shell; parent = parent.getParent()) {
				if (parent == owner) {
					return true;
				}
			}
			return false;
		}

		private void respond() {
			while (failure == null && !pending.isEmpty()) {
				try {
					answer(pending.removeFirst());
				} catch (RuntimeException | Error problem) {
					recordFailure("Could not handle modal dialog: " + problem.getMessage(), problem);
				}
			}
			if (failure != null) {
				dismissOpenDialogs();
			}
		}

		private void answer(Shell shell) {
			assertTrue("A modal dialog closed before it could be answered", !shell.isDisposed());
			var title = shell.getText();
			assertTrue("Unexpected modal dialog '" + title + "'. Awaiting " + awaiting(),
					next < expected.size() && expected.get(next).title().equals(title));
			var dialog = expected.get(next);
			// A handler may open another blocking dialog before it returns.
			next++;
			dialog.interact().accept(shell);
		}

		private void timeOut() {
			recordFailure("Modal dialog deadline expired. Awaiting " + awaiting()
					+ ". Open owned dialogs: " + openDialogs(), null);
			dismissOpenDialogs();
		}

		private void checkComplete() {
			if (failure != null) {
				return;
			}
			var open = openDialogs();
			if (!pending.isEmpty() || !open.isEmpty()) {
				recordFailure("Operation returned with unanswered or open modal dialogs " + open + ". Awaiting "
						+ awaiting(), null);
			} else if (next < expected.size()) {
				recordFailure("Missing expected modal dialogs " + expected.subList(next, expected.size()), null);
			}
		}

		private String awaiting() {
			return next < expected.size() ? expected.get(next).toString() : "no further dialogs";
		}

		private List<String> openDialogs() {
			return observed.stream().filter(shell -> !shell.isDisposed()).map(Shell::getText).toList();
		}

		private void stop() {
			if (!display.isDisposed()) {
				display.removeFilter(SWT.Show, showListener);
				display.timerExec(-1, responder);
				display.timerExec(-1, deadline);
				dismissOpenDialogs();
			}
		}

		private void dismissOpenDialogs() {
			for (var shell : new ArrayList<>(observed).reversed()) {
				if (!shell.isDisposed()) {
					try {
						shell.close();
					} catch (RuntimeException | Error problem) {
						recordFailure("Could not close a modal dialog observed during the operation", problem);
					}
					if (!shell.isDisposed()) {
						recordFailure("Forcing disposal of modal dialog '" + shell.getText() + "'", null);
						try {
							shell.dispose();
						} catch (RuntimeException | Error problem) {
							recordFailure("Could not dispose a modal dialog observed during the operation", problem);
						}
					}
				}
			}
		}

		private void recordFailure(String message, Throwable cause) {
			var detail = new AssertionError(message, cause);
			if (failure == null) {
				failure = detail;
			} else {
				failure.addSuppressed(detail);
			}
		}
	}
}
