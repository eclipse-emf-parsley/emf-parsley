/*******************************************************************************
 * Copyright (c) 2014, 2026 RCP Vision (http://www.rcp-vision.com) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyControlBasedTest;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.junit.Test;

/**
 * Check that failures in control based tests are caught and reported, and other tests.
 *
 * @author Lorenzo Bettini
 */
public class ControlBasedTest extends AbstractEmfParsleyControlBasedTest {

	@Test
	public void testSyncExecInRealmSuccess() {
		assertTrue(syncExecInRealm(() -> {
			return true;
		}));
		assertNotNull(syncExecInRealm(Realm::getDefault));
	}

	@Test
	public void testSyncExecInRealmWithException() {
		var throwable = assertThrows(AssertionError.class, () ->
			syncExecInRealm(() -> {
				throw new NullPointerException("intentional NPE");
			})
		);

		assertTrue(
				"The cause of the AssertionError should be a NullPointerException: "
						+ throwable.getCause(),
				throwable.getCause() instanceof NullPointerException);
	}

	@Test
	public void testNotACheckboxIsDetected() {
		var button = syncExec(() -> new Button(getShell(), SWT.NONE));
		assertThrows(AssertionError.class, () -> assertCheckbox(button, false));
	}
}
