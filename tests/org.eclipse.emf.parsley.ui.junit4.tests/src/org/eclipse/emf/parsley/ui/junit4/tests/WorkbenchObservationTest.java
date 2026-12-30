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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import org.eclipse.emf.parsley.ui.junit4.AbstractWorkbenchTest;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.part.MessagePage;
import org.junit.Test;

/**
 * Checks immediate observation of real parts, pages and workbench controls.
 *
 * @author Lorenzo Bettini
 */
public class WorkbenchObservationTest extends AbstractWorkbenchTest {

	@Test
	public void opensSeparatePropertiesAndRevealsItsTree() throws Exception {
		var primary = openProperties("observation.primary");
		var secondary = openProperties("observation.secondary");
		assertNotSame(primary, secondary);
		assertThrows(AssertionError.class, () -> openProperties("observation.secondary"));
		showPropertiesIfHidden(secondary);
		var tree = new Tree(getDisplay().getActiveShell(), SWT.NONE);
		try {
			assertSame(tree, assertDisplayedTree(secondary, tree));
			var label = new Label(getDisplay().getActiveShell(), SWT.NONE);
			try {
				assertThrows(AssertionError.class, () -> assertDisplayedTree(secondary, label));
			} finally {
				label.dispose();
			}
		} finally {
			tree.dispose();
		}
	}

	@Test
	public void returnsActualCurrentPageEvenWhenItsControlIsHidden() throws Exception {
		var view = openView(HarnessPageBookView.ID, HarnessPageBookView.class);
		var initial = view.getCurrentPage();
		var file = createProject("pageObservation").getFile("fixture.txt");
		file.create(new ByteArrayInputStream("fixture".getBytes(StandardCharsets.UTF_8)), false, null);
		var editor = openEditor(file, HarnessTestEditor.ID, HarnessTestEditor.class);
		activatePart(editor);
		var current = view.getCurrentPage();
		assertNotSame(initial, current);
		var control = current.getControl();
		var visible = control.getVisible();
		try {
			control.setVisible(false);
			assertFalse(control.isVisible());
			assertSame(current, requireCurrentPage(view, HarnessPageBookView.FixturePage.class));
		} finally {
			control.setVisible(visible);
		}
	}

	@Test
	public void reportsWrongCurrentPageType() throws Exception {
		var view = openView(HarnessPageBookView.ID, HarnessPageBookView.class);
		var failure = assertThrows(AssertionError.class, () -> requireCurrentPage(view, MessagePage.class));
		assertTrue(failure.getMessage(), failure.getMessage().contains(MessagePage.class.getName()));
		assertTrue(failure.getMessage(), failure.getMessage().contains(HarnessPageBookView.FixturePage.class.getName()));
	}

	@Test
	public void reportsMissingOrDisposedCurrentPageControl() throws Exception {
		var view = openView(HarnessPageBookView.ID, HarnessPageBookView.class);
		var page = requireCurrentPage(view, HarnessPageBookView.FixturePage.class);
		var actual = page.getControl();
		var shell = new Shell(getWorkbenchWindow().getShell());
		try {
			var disposed = new Label(shell, SWT.NONE);
			disposed.dispose();
			page.reportedControl = null;
			assertFailure("current page control is missing or disposed",
					() -> requireCurrentPage(view, HarnessPageBookView.FixturePage.class));
			page.reportedControl = disposed;
			assertFailure("current page control is missing or disposed",
					() -> requireCurrentPage(view, HarnessPageBookView.FixturePage.class));
		} finally {
			page.reportedControl = actual;
			shell.dispose();
		}
	}

	@Test
	public void observesAnInactiveProviderWithoutChangingActivePartOrWindowSelection() throws Exception {
		var inactive = openView(HarnessTestView.ID, HarnessTestView.class);
		var active = openView(HarnessTestView.ID, "providerObservation", HarnessTestView.class);
		var inactiveSelection = new Object();
		var activeSelection = new Object();
		inactive.viewer().setInput(new Object[] { inactiveSelection });
		active.viewer().setInput(new Object[] { activeSelection });
		select(inactive.viewer(), inactiveSelection);
		activatePart(active);
		select(active.viewer(), activeSelection);
		assertPartSelection(active, active.viewer(), activeSelection);
		var selectionService = getWorkbenchWindow().getSelectionService();
		var before = selectionService.getSelection();

		assertPartProviderSelection(inactive, inactiveSelection);
		assertFailure("registered selection provider",
				() -> assertPartProviderSelection(inactive, activeSelection));
		assertSame(active, getActivePage().getActivePart());
		assertEquals(before, selectionService.getSelection());
		assertPartSelection(active, active.viewer(), activeSelection);
	}

	@Test
	public void readsActualStatusMessageAfterItChanges() throws Exception {
		var view = openView(HarnessTestView.ID, HarnessTestView.class);
		activatePart(view);
		var manager = view.getViewSite().getActionBars().getStatusLineManager();
		try {
			manager.setMessage("First fixture message");
			assertEquals("First fixture message", readStatusLineMessage(view));
			manager.setMessage("Second fixture message");
			assertEquals("Second fixture message", readStatusLineMessage(view));
		} finally {
			manager.setMessage(null);
		}
	}

	@Test
	public void rejectsInactiveStatusSource() throws Exception {
		var inactive = openView(HarnessTestView.ID, HarnessTestView.class);
		var active = openView(HarnessTestView.ID, "statusObservation", HarnessTestView.class);
		activatePart(active);
		assertFailure("must be the active part", () -> readStatusLineMessage(inactive));
		assertSame(active, getActivePage().getActivePart());
	}

	private static void assertFailure(String message, Runnable observation) {
		var failure = assertThrows(AssertionError.class, observation::run);
		assertTrue(failure.getMessage(), failure.getMessage().contains(message));
	}
}
