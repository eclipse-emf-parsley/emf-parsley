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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Stream;

import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;

/**
 * Inspects and runs JFace actions from a control's registered context menu.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class ContextMenuTestUtils {

	private ContextMenuTestUtils() {
	}

	/**
	 * Runs the action at the given text path in a live JFace context menu.
	 * Call on the control's display thread after setting the desired selection.
	 *
	 * @param control the live control with a JFace context menu
	 * @param path submenu labels followed by the action label, without mnemonics
	 * @throws AssertionError if the path is empty or does not identify a unique enabled action
	 */
	public static void runContextMenuAction(Control control, String... path) {
		assertTrue("Expected a context menu action label", path.length > 0);
		var actionLabel = path[path.length - 1];
		runContextMenuAction(control, List.of(path).subList(0, path.length - 1),
				action -> actionLabel.equals(withoutMnemonics(action.getText())));
	}

	/**
	 * Runs the action at the given text path on the live viewer's display thread
	 * after the caller has established the desired selection.
	 *
	 * @param viewer the live viewer whose control has a JFace context menu
	 * @param path submenu labels followed by the action label, without mnemonics
	 * @throws AssertionError if the menu is missing or the path does not identify a unique enabled action
	 */
	public static void runContextMenuAction(StructuredViewer viewer, String... path) {
		runContextMenuAction(viewer.getControl(), path);
	}

	/**
	 * Populates the menu, resolves one enabled action, and runs it once after
	 * notifying the menu of Hide. Call on the live control's display thread
	 * after establishing any selection required by the contribution.
	 *
	 * @param control the live control with a JFace context menu
	 * @param submenuPath the submenu labels without mnemonics, or an empty list for the root
	 * @param matches a predicate over actions in the selected menu
	 * @throws AssertionError if the registered menu, a unique submenu or a unique
	 *         enabled action cannot be found
	 */
	public static void runContextMenuAction(Control control, List<String> submenuPath, Predicate<IAction> matches) {
		var action = inspectContextMenu(control, root -> {
			var menu = root;
			for (var label : submenuPath) {
				var submenus = Arrays.stream(menu.getItems())
						.filter(MenuManager.class::isInstance)
						.map(MenuManager.class::cast)
						.filter(submenu -> label.equals(withoutMnemonics(submenu.getMenuText())))
						.toList();
				assertEquals("Expected one submenu '" + label + "' in " + menu.getMenuText(), 1, submenus.size());
				menu = submenus.getFirst();
			}
			var matching = actions(menu).filter(matches).toList();
			assertEquals("Expected one matching action in " + menu.getMenuText(), 1, matching.size());
			return matching.getFirst();
		});
		assertTrue("Expected enabled action " + action.getText(), action.isEnabled());
		action.run();
	}

	/**
	 * Populates the menu and snapshots its top-level action labels in contribution
	 * order. Call on the live control's display thread with the desired selection.
	 *
	 * @param control the live control with a JFace context menu
	 * @return the action labels with mnemonic markers removed
	 * @throws AssertionError if the registered JFace menu cannot be found
	 */
	public static List<String> contextMenuActionLabels(Control control) {
		return inspectContextMenu(control,
				menu -> actions(menu).map(IAction::getText).map(ContextMenuTestUtils::withoutMnemonics).toList());
	}

	private static <T> T inspectContextMenu(Control control, Function<MenuManager, T> inspect) {
		var menu = control.getMenu();
		assertNotNull("The registered context menu is missing", menu);
		assertTrue("The context menu has no JFace MenuManager",
				menu.getData(MenuManager.MANAGER_KEY) instanceof MenuManager);
		var manager = (MenuManager) menu.getData(MenuManager.MANAGER_KEY);
		assertSame("Expected the manager of the registered menu", menu, manager.getMenu());
		try {
			menu.notifyListeners(SWT.Show, new Event());
			return inspect.apply(manager);
		} finally {
			menu.notifyListeners(SWT.Hide, new Event());
		}
	}

	private static Stream<IAction> actions(MenuManager menu) {
		return Arrays.stream(menu.getItems())
				.filter(ActionContributionItem.class::isInstance)
				.map(ActionContributionItem.class::cast)
				.map(ActionContributionItem::getAction);
	}

	private static String withoutMnemonics(String label) {
		return label == null ? "" : label.replaceAll("&(.)", "$1");
	}
}
