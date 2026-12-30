/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.junit.Assert.assertEquals;

import java.util.List;

import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableFormView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableView;
import org.eclipse.jface.viewers.TableViewer;
import org.junit.Test;

/**
 * Exercises the initial column configuration of contributed selection tables.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionTableViewWorkbenchTest extends AbstractLibraryWorkbenchTest {

	@Test
	public void displaysConfiguredColumnsBeforeSelection() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableView.DEFAULT_VIEW_ID,
				TestOnSelectionLibraryBooksTableView.class);

		assertBookColumns(viewTableViewer(view));
	}

	@Test
	public void displaysConfiguredMasterColumnsBeforeSelection() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableFormView.DEFAULT_VIEW_ID,
				TestOnSelectionLibraryBooksTableFormView.class);

		assertBookColumns(viewTableViewer(view));
	}

	private static void assertBookColumns(TableViewer table) {
		assertEquals(List.of("publicationDate", "copies", "borrowers", "title", "pages", "category", "author"),
				columnHeaders(table.getTable()));
	}
}
