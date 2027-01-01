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

import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.contextMenuActionLabels;
import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyShellBasedTest;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Label;
import org.junit.Test;

/**
 * Exercises programmatic population and action execution on live JFace menus.
 *
 * @author Lorenzo Bettini
 */
public class ContextMenuTestUtilsTest extends AbstractEmfParsleyShellBasedTest {

	@Test
	public void populatesDynamicMenuAndRunsActionAfterHide() {
		syncExecVoid(() -> {
			var viewer = new TableViewer(getShell());
			var control = viewer.getControl();
			var manager = new MenuManager("Fixture menu");
			var events = new ArrayList<String>();
			manager.setRemoveAllWhenShown(true);
			manager.addMenuListener(menu -> {
				events.add("populate");
				menu.add(new Action("&E&dit && Review") { });
				var submenu = new MenuManager("New &Book && Tape");
				var nested = new MenuManager("A&udio");
				nested.add(new Action("Book On Tape") {
					@Override
					public void run() {
						events.add("run");
					}
				});
				submenu.add(nested);
				menu.add(submenu);
			});
			control.setMenu(manager.createContextMenu(control));
			control.getMenu().addListener(SWT.Hide, event -> events.add("hide"));

			assertEquals(List.of("Edit & Review"), contextMenuActionLabels(control));
			runContextMenuAction(viewer, "New Book & Tape", "Audio", "Book On Tape");
			runContextMenuAction(control, List.of("New Book & Tape", "Audio"),
					action -> "Book On Tape".equals(action.getText()));

			assertEquals(List.of("populate", "hide", "populate", "hide", "run", "populate", "hide", "run"), events);
		});
	}

	@Test
	public void hidesMenuWhenLookupFailsAndRejectsDisabledActions() {
		syncExecVoid(() -> {
			var control = new Label(getShell(), SWT.NONE);
			assertThrows(AssertionError.class, () -> contextMenuActionLabels(control));
			var manager = new MenuManager();
			var disabled = new Action("Disabled") {
				@Override
				public void run() {
					fail("Disabled action ran");
				}
			};
			disabled.setEnabled(false);
			manager.add(disabled);
			manager.add(new Action("Other") { });
			control.setMenu(manager.createContextMenu(control));
			var events = new ArrayList<String>();
			control.getMenu().addListener(SWT.Hide, event -> events.add("hide"));

			var missingPath = List.of("Missing");
			assertThrows(AssertionError.class, () -> runContextMenuAction(control, missingPath, action -> true));
			assertThrows(AssertionError.class, () -> runContextMenuAction(control, List.of(), action -> false));
			assertThrows(AssertionError.class, () -> runContextMenuAction(control, List.of(), action -> true));
			var failure = assertThrows(AssertionError.class,
					() -> runContextMenuAction(control, List.of(), action -> action == disabled));

			assertTrue(failure.getMessage().contains("Disabled"));
			assertEquals(List.of("hide", "hide", "hide", "hide"), events);
		});
	}
}
