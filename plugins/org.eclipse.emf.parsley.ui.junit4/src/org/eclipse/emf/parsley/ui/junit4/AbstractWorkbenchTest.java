/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.eclipse.core.runtime.Adapters;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.intro.IIntroManager;
import org.eclipse.ui.intro.IIntroPart;
import org.junit.After;
import org.junit.Before;
import org.junit.runners.model.MultipleFailureException;

/**
 * Base for JUnit 4 plug-in tests running on the workbench UI thread in a
 * dedicated test workspace. Subclasses can use their own {@code @Before} and
 * {@code @After} methods for additional fixtures.
 *
 * @author Lorenzo Bettini
 */
public abstract class AbstractWorkbenchTest {

	private static final int MAX_PENDING_DISPATCHES = 100;
	private static final int IDLE_POLL_MILLIS = 10;

	private final List<IViewReference> openedViews = new ArrayList<>();
	private IWorkbench workbench;
	private Display display;
	private IWorkbenchWindow window;
	private IWorkbenchPage page;

	@Before
	public final void setUpWorkbench() {
		assertTrue("Launch this test with the PDE UI harness", PlatformUI.isWorkbenchRunning());
		workbench = PlatformUI.getWorkbench();
		display = workbench.getDisplay();
		getDisplay();
		closeWelcomePage();
		window = workbench.getActiveWorkbenchWindow();
		assertNotNull("The workbench has no active window", window);
		page = window.getActivePage();
		assertNotNull("The workbench window has no active page", page);
	}

	@After
	public final void tearDownWorkbench() throws Exception {
		List<Throwable> failures = new ArrayList<>();
		for (IViewReference reference : openedViews.reversed()) {
			try {
				closeView(reference);
			} catch (Throwable failure) {
				failures.add(failure);
			}
		}
		openedViews.clear();
		MultipleFailureException.assertEmpty(failures);
	}

	protected final IWorkbench getWorkbench() {
		getDisplay();
		return workbench;
	}

	protected final Display getDisplay() {
		assertTrue("Run this test on the workbench UI thread with useUIThread=true",
				display != null && !display.isDisposed() && Display.getCurrent() == display);
		return display;
	}

	protected final IWorkbenchWindow getWorkbenchWindow() {
		getDisplay();
		return window;
	}

	protected final IWorkbenchPage getActivePage() {
		getDisplay();
		return page;
	}

	protected final void closeWelcomePage() {
		IIntroManager manager = getWorkbench().getIntroManager();
		IIntroPart intro = manager.getIntro();
		if (intro != null) {
			assertTrue("The workbench refused to close Welcome", manager.closeIntro(intro));
		}
	}

	/** Opens a primary view and arranges cleanup if this test created it. */
	protected final IViewPart openView(String id) throws PartInitException {
		IWorkbenchPage activePage = getActivePage();
		IViewReference existing = activePage.findViewReference(id, null);
		IViewPart view = activePage.showView(id);
		if (existing == null) {
			IViewReference opened = activePage.findViewReference(id, null);
			assertNotNull("No workbench reference for opened view " + id, opened);
			openedViews.add(opened);
		}
		return view;
	}

	/** Returns an instantiated primary view, or {@code null}. */
	protected final IViewPart findView(String id) {
		IViewReference reference = getActivePage().findViewReference(id, null);
		return reference == null ? null : reference.getView(false);
	}

	/** Closes the primary view if present. Views requiring a save are left open. */
	protected final void closeView(String id) {
		IViewReference reference = getActivePage().findViewReference(id, null);
		if (reference != null) {
			closeView(reference);
			openedViews.remove(reference);
		}
	}

	private void closeView(IViewReference reference) {
		IWorkbenchPage activePage = getActivePage();
		String id = reference.getId();
		if (activePage.findViewReference(id, null) != reference) {
			return;
		}
		IViewPart view = reference.getView(false);
		ISaveablePart saveable = Adapters.adapt(view, ISaveablePart.class);
		assertTrue("View requires a save before closing: " + id,
				saveable == null || !saveable.isSaveOnCloseNeeded());
		activePage.hideView(reference);
		assertTrue("The workbench did not close view " + id,
				activePage.findViewReference(id, null) != reference);
	}

	/**
	 * Dispatches pending events until SWT reports idle or the dispatch limit is
	 * reached. This does not guarantee that the entire queue has been exhausted.
	 * Use {@link #waitUntil} to observe a specific asynchronous outcome.
	 */
	protected final void processPendingEvents() {
		Display uiDisplay = getDisplay();
		for (int i = 0; i < MAX_PENDING_DISPATCHES; i++) {
			if (!uiDisplay.readAndDispatch()) {
				return;
			}
		}
	}

	/**
	 * Waits for a read-only condition while dispatching UI events. A callback
	 * that blocks inside the dispatcher can overrun the deadline.
	 */
	protected final void waitUntil(String description, int timeoutMillis, BooleanSupplier condition) {
		Display uiDisplay = getDisplay();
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
