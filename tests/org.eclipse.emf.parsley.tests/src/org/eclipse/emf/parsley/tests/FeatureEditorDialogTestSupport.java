/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;

import java.util.Arrays;

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;

/**
 * Interacts with the available and selected lists of an EMF feature editor dialog.
 *
 * @author Lorenzo Bettini
 */
final class FeatureEditorDialogTestSupport {

	private FeatureEditorDialogTestSupport() {
	}

	static Table assertAndGetAvailableChoices(Shell shell, Object candidate) {
		return assertAndGetUniqueDescendant(shell, Table.class, table -> contains(table, candidate),
				"table offering " + candidate);
	}

	static void addChoice(Shell shell, Object candidate) {
		var available = assertAndGetAvailableChoices(shell, candidate);
		available.setSelection(assertAndGetUniqueItemByData(available.getItems(), candidate));
		available.notifyListeners(SWT.Selection, new Event());
		pressDialogButton(shell, "Add");
		assertAndGetUniqueDescendant(shell, Table.class, table -> table != available && contains(table, candidate),
				"table containing the added reference " + candidate);
	}

	private static boolean contains(Table table, Object candidate) {
		return Arrays.stream(table.getItems()).anyMatch(item -> item.getData() == candidate);
	}
}
