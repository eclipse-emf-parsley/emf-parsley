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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyShellBasedTest;
import org.eclipse.emf.parsley.junit4.util.TestDefaultRealm;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.junit.Test;

/**
 * Check that failures in shell based tests are caught and reported, and other tests.
 *
 * @author Lorenzo Bettini
 */
public class ShellBasedTest extends AbstractEmfParsleyShellBasedTest {

	@Test
	public void suppliesAndRestoresTheDisplayRealmForWidgetOperations() {
		var display = getDisplay();
		var previous = new TestDefaultRealm();
		try {
			assertSame(DisplayRealm.getRealm(display), syncExec(Realm::getDefault));
			assertSame(previous, Realm.getDefault());
			var failure = new IllegalStateException("Fixture failure");
			var reported = assertThrows(AssertionError.class, () -> syncExecVoid(() -> {
				assertSame(DisplayRealm.getRealm(display), Realm.getDefault());
				throw failure;
			}));
			assertSame(failure, reported.getCause());
			assertSame(previous, Realm.getDefault());
		} finally {
			previous.dispose();
		}
	}

	@Test
	public void testSyncExecSuccess() {
		assertTrue(syncExec(() -> {
			return true;
		}));
	}

	@Test
	public void testSyncExecWithException() {
		var throwable = assertThrows(AssertionError.class, () -> {
			syncExec(() -> {
				fail("intentional failure");
				return true;
			});
		});
		assertEquals("intentional failure", throwable.getMessage());
		throwable = assertThrows(AssertionError.class, () -> {
			syncExec(() -> {
				throw new NullPointerException("intentional NPE");
			});
		});
		assertTrue(
				"The cause of the AssertionError should be a NullPointerException: " + throwable.getCause(),
				throwable.getCause() instanceof NullPointerException);
	}

	@Test
	public void testSyncExecVoidWithException() {
		var throwable = assertThrows(AssertionError.class, () -> {
			syncExecVoid(() -> {
				fail("intentional failure");
			});
		});
		assertEquals("intentional failure", throwable.getMessage());
		throwable = assertThrows(AssertionError.class, () -> {
			syncExecVoid(() -> {
				throw new NullPointerException("intentional NPE");
			});
		});
		assertTrue(
				"The cause of the AssertionError should be a NullPointerException: " + throwable.getCause(),
				throwable.getCause() instanceof NullPointerException);
	}

	@Test
	public void testSyncExecVoidSuccess() {
		syncExecVoid(() -> {
			assertTrue(true);
		});
	}

	@Test
	public void testShellIsClosedByDefault() {
		assertFalse("Shell should not be visible.", getShell().isVisible());
	}
}
