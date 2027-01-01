/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.SwtEventWait.waitUntil;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyShellBasedTest;
import org.junit.Test;

/**
 * Exercises the bounded event wait on the standalone SWT display.
 *
 * @author Lorenzo Bettini
 */
public class SwtEventWaitTest extends AbstractEmfParsleyShellBasedTest {

	@Test
	public void dispatchesQueuedCallback() {
		var display = getDisplay();
		var called = new boolean[1];
		display.asyncExec(() -> called[0] = true);
		assertFalse(called[0]);
		waitUntil(display, "queued callback", 5000, () -> called[0]);
		assertTrue(called[0]);
	}

	@Test
	public void propagatesConditionFailure() {
		var display = getDisplay();
		var mismatch = new AssertionError("condition failed");
		assertSame(mismatch, assertThrows(AssertionError.class,
				() -> waitUntil(display, "failing condition", 5000, () -> { throw mismatch; })));
	}
}
