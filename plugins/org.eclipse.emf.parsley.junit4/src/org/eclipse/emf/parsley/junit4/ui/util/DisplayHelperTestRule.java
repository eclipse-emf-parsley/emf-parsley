/*******************************************************************************
 * Copyright (c) 2015, 2026 RCP Vision (http://www.rcp-vision.com) and others.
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
package org.eclipse.emf.parsley.junit4.ui.util;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.junit.rules.TestRule;
import org.junit.runner.Description;
import org.junit.runners.model.Statement;

/**
 * A Junit {@link TestRule} for executing tests that need a {@link Display}
 * and a {@link Shell} as plain Junit tests (that is, not as Plug-in tests).
 *
 * @author Lorenzo Bettini - Initial contribution and API
 *
 */
public class DisplayHelperTestRule implements TestRule {

	private boolean displayOwner;
	private Display display;

	private Shell shell;

	public Display getDisplay() {
		if (display == null) {
			displayOwner = Display.getCurrent() == null;
			display = Display.getDefault();
		}
		return display;
	}

	public Shell getShell() {
		if (shell == null) {
			shell = createShell();
		}

		return shell;
	}

	public Shell createShell() {
		return createShell(SWT.NONE);
	}

	public Shell createShell(int style) {
		return new Shell(getDisplay(), style);
	}

	public void flushPendingEvents() {
		while (display != null
				&& !display.isDisposed()
				&& display.readAndDispatch()) {
			// do nothing, just flush the events
		}
	}

	public void dispose() {
		flushPendingEvents();
		disposeShell();
		disposeDisplay();
	}

	@Override
	public Statement apply(final Statement base, Description description) {
		return new Statement() {
			@Override
			public void evaluate() throws Throwable {
				try {
					base.evaluate();
				} finally {
					dispose();
				}
			}
		};
	}

	private void disposeShell() {
		if (shell != null && !shell.isDisposed()) {
			shell.dispose();
			shell = null;
		}
	}

	private void disposeDisplay() {
		if (display != null && displayOwner) {
			if (display.isDisposed()) {
				display.dispose();
			}
			display = null;
		}
	}
}
