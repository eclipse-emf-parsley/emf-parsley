/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.emf.parsley.junit4.util.TestDefaultRealm;
import org.eclipse.emf.parsley.ui.junit4.AbstractWorkbenchTest;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.Result;
import org.junit.runners.model.InitializationError;

/**
 * Exercises the harness in a running Eclipse workbench.
 *
 * @author Lorenzo Bettini
 */
public class WorkbenchHarnessTest extends AbstractWorkbenchTest {

	@Test
	public void accessesWorkbenchOnUiThread() {
		assertSame(DisplayRealm.getRealm(getDisplay()), Realm.getDefault());
		assertSame(PlatformUI.getWorkbench(), getWorkbench());
		assertSame(getWorkbench().getActiveWorkbenchWindow(), getWorkbenchWindow());
		assertSame(getWorkbenchWindow().getActivePage(), getActivePage());
		assertSame(getWorkbench().getDisplay(), getDisplay());
		assertSame(Display.getCurrent(), getDisplay());
		assertNull(getWorkbench().getIntroManager().getIntro());
	}

	@Test
	public void opensFindsAndClosesContributedView() throws PartInitException {
		assertNull(findView(HarnessTestView.ID));
		IViewPart view = openView(HarnessTestView.ID);
		assertTrue(view instanceof HarnessTestView);
		assertSame(view, findView(HarnessTestView.ID));
		assertSame(view, openView(HarnessTestView.ID));

		closeView(HarnessTestView.ID);
		assertNull(findView(HarnessTestView.ID));
		assertNotSame(view, openView(HarnessTestView.ID));
	}

	@Test
	public void dispatchesPendingEvents() {
		Display display = getDisplay();
		boolean[] queued = { false };
		display.asyncExec(() -> queued[0] = true);
		// Startup may leave other events ahead of this callback in a single batch.
		for (int batch = 0; batch < 10 && !queued[0]; batch++) {
			processPendingEvents();
		}
		assertTrue("The pending-event dispatcher did not run the queued callback", queued[0]);
	}

	@Test
	public void waitsForNestedAsynchronousEvents() {
		Display display = getDisplay();
		boolean[] completed = { false };
		Runnable complete = () -> completed[0] = true;
		display.asyncExec(() -> display.asyncExec(() -> display.timerExec(25, complete)));
		try {
			waitUntil("nested timer callback", 5000, () -> completed[0]);
		} finally {
			display.timerExec(-1, complete);
		}
	}

	@Test
	public void reportsConditionTimeout() {
		AssertionError failure = assertThrows(AssertionError.class,
				() -> waitUntil("unreachable state", 50, () -> false));
		assertTrue(failure.getMessage().contains("unreachable state"));
		assertTrue(failure.getMessage().contains("50 ms"));
		assertTrue(failure.getMessage().contains("condition remained false"));
	}

	@Test
	public void propagatesConditionFailures() {
		AssertionError mismatch = new AssertionError("ordinary assertion");
		assertSame(mismatch, assertThrows(AssertionError.class,
				() -> waitUntil("assertion", 5000, () -> { throw mismatch; })));
		IllegalStateException error = new IllegalStateException("condition error");
		assertSame(error, assertThrows(IllegalStateException.class,
				() -> waitUntil("exception", 5000, () -> { throw error; })));
	}

	@Test
	public void cleansUpFailedSetupAndPreservesExistingView() throws PartInitException, InitializationError {
		var previous = new TestDefaultRealm();
		try {
			assertDeliberateSetupFailure();
			assertSame(previous, Realm.getDefault());
		} finally {
			previous.dispose();
		}
		assertNull(findView(HarnessTestView.ID));

		IViewPart existing = openView(HarnessTestView.ID);
		assertDeliberateSetupFailure();
		assertSame(existing, findView(HarnessTestView.ID));
		assertSame(Display.getCurrent(), getDisplay());
	}

	private void assertDeliberateSetupFailure() throws InitializationError {
		Result result = FixtureRunner.run(FailingSetupFixture.class);
		assertEquals(result.getFailures().toString(), 1, result.getFailureCount());
		Throwable failure = result.getFailures().getFirst().getException();
		assertTrue(failure instanceof AssertionError);
		assertEquals("deliberate setup failure", failure.getMessage());
	}

	/**
	 * Opens a view and deliberately fails during JUnit setup.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class FailingSetupFixture extends AbstractWorkbenchTest {

		@Before
		public void openViewAndFail() throws PartInitException {
			assertSame(DisplayRealm.getRealm(getDisplay()), Realm.getDefault());
			openView(HarnessTestView.ID);
			fail("deliberate setup failure");
		}

		@After
		public void checksRealmDuringTeardown() {
			assertSame(DisplayRealm.getRealm(getDisplay()), Realm.getDefault());
		}

		@FixtureRunner.Body
		public void testBodyIsSkipped() {
			fail("test body ran after failed setup");
		}
	}
}
