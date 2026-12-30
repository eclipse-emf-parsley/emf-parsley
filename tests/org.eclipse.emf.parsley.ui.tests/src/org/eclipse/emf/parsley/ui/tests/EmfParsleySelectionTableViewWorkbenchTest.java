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

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.BOOK__AUTHOR;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.junit.Assert.assertEquals;

import java.util.List;

import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableFormView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableView;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Label;
import org.junit.Test;

/**
 * Exercises the initial configuration and local behavior of contributed selection tables.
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

	@Test
	public void showsBoundDetailForTableMasterSelection() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableFormView.CUSTOM_PROVIDER_VIEW_ID,
				TestOnSelectionLibraryBooksTableFormView.class);
		var resource = reloadPersistedModel(importLibraryModel());
		var library = (Library) resource.getContents().getFirst();
		var writer = library.getWriters().getFirst();
		var book = writer.getBooks().getFirst();
		var master = viewTableViewer(view);
		master.setInput(writer);

		select(master, book);

		var detail = detailForm(view, FormDetailComposite.class);
		requireUniqueDescendant(detail, Label.class, label -> "Author".equals(label.getText()),
				"Author caption");
		requireBoundControl(detail, Combo.class, book, BOOK__AUTHOR);
	}

	private static void assertBookColumns(TableViewer table) {
		assertEquals(List.of("publicationDate", "copies", "borrowers", "title", "pages", "category", "author"),
				columnHeaders(table.getTable()));
	}
}
