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

import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.eclipse.swt.widgets.Display;

/**
 * Waits for observable SWT conditions on a display supplied by the caller.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class SwtEventWait {

	private static final int IDLE_POLL_MILLIS = 10;

	private SwtEventWait() {
	}

	/**
	 * Evaluates the condition immediately, then rechecks it while dispatching
	 * UI events until it is true or the deadline expires. Exceptions and
	 * assertion failures from the condition propagate immediately. A blocking
	 * condition or dispatched callback can overrun the deadline.
	 *
	 * @param uiDisplay the live display of the current thread
	 * @param description the expected outcome, used in the timeout message
	 * @param timeoutMillis the positive wait limit in milliseconds
	 * @param condition a read-only check that returns true when the outcome is observed
	 * @throws NullPointerException if the display, description or condition is null
	 * @throws IllegalArgumentException if the timeout is not positive
	 * @throws AssertionError if the caller is off the display thread or the deadline expires
	 */
	public static void waitUntil(Display uiDisplay, String description, int timeoutMillis, BooleanSupplier condition) {
		Objects.requireNonNull(uiDisplay);
		assertSame("The wait requires the supplied display thread", uiDisplay, Display.getCurrent());
		Objects.requireNonNull(description);
		Objects.requireNonNull(condition);
		if (timeoutMillis <= 0) {
			throw new IllegalArgumentException("Timeout must be positive");
		}
		long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(timeoutMillis);
		Runnable wakeup = () -> { };
		do {
			if (condition.getAsBoolean()) {
				return;
			}
			if (deadline - System.nanoTime() <= 0) {
				break;
			}
			if (!uiDisplay.readAndDispatch()) {
				long remaining = deadline - System.nanoTime();
				if (remaining <= 0) {
					break;
				}
				int delay = (int) Math.clamp(TimeUnit.NANOSECONDS.toMillis(remaining), 1, IDLE_POLL_MILLIS);
				uiDisplay.timerExec(delay, wakeup);
				try {
					uiDisplay.sleep();
				} finally {
					uiDisplay.timerExec(-1, wakeup);
				}
			}
		} while (deadline - System.nanoTime() > 0);
		fail("Timed out after " + timeoutMillis + " ms waiting for " + description + " (condition remained false)");
	}
}
