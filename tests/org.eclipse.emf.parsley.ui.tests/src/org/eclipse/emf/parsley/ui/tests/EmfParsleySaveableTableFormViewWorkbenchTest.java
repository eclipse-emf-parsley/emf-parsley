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

import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableRowDataIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemPresent;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertInitialBookTitles;

import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTableFormView;
import org.eclipse.jface.viewers.TableViewer;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises rendering and popup-driven row changes in the contributed
 * saveable table-form master.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTableFormViewWorkbenchTest extends AbstractSaveableViewWorkbenchTest {

	private static final String TABLE_FORM_ID = VIEW_PREFIX + ".testsaveableresourcetableformview";

	private SaveableViewFixture<TableViewer, Library> fixture;

	@Before
	public void openTableForm() throws Exception {
		fixture = openLibraryView(TABLE_FORM_ID, TestSaveableResourceTableFormView.class, TableViewer.class);
	}

	@Test
	public void rendersInitialTitles() {
		assertInitialBookTitles(fixture.viewer(), fixture.model());
	}

	@Test
	public void addsRowThroughPopup() {
		var table = fixture.viewer();
		var books = fixture.model().getBooks();
		var first = books.getFirst();
		var second = books.getLast();
		assertTableRowDataIgnoringOrder(table, first, second);

		select(table, first);
		runContextMenuAction(table, "New Sibling", "Book");

		var added = requireSingleCommandResult(requireUndoCommand(fixture.stack(), CreateChildCommand.class), Book.class);
		awaitItemPresent(table, added);
		assertTableRowDataIgnoringOrder(table, first, second, added);
	}

	@Test
	public void removesRowThroughPopup() {
		var table = fixture.viewer();
		var books = fixture.model().getBooks();
		var deleted = books.getFirst();
		var remaining = books.getLast();
		assertTableRowDataIgnoringOrder(table, deleted, remaining);

		selectAndRunContextMenuAction(table, deleted, "Delete");

		awaitItemAbsent(table, deleted);
		assertTableRowDataIgnoringOrder(table, remaining);
	}
}
