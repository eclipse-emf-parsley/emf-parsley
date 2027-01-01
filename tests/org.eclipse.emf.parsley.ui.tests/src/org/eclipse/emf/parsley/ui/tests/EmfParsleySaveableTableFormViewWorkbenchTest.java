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

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.BOOK__TITLE;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitCellText;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookTable;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.util.List;

import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTableFormView;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Specifies the saveable table-form view: the objects of the configured
 * EClass are the master rows, and the detail form edits the selected row
 * through the view's editing domain, refreshing the master and saving with
 * the view.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTableFormViewWorkbenchTest
		extends AbstractSaveableViewerViewContractTest<TableViewer> {

	private static final String EDITED_TITLE = "Edited title";

	public EmfParsleySaveableTableFormViewWorkbenchTest() {
		super(VIEW_PREFIX + ".testsaveableresourcetableformview", TestSaveableResourceTableFormView.class,
				TableViewer.class);
	}

	@Test
	public void displaysConfiguredEClassAsColumnsAndRows() {
		assertBookTable(viewer, library);
	}

	@Test
	public void bindsDetailFormToSelectedRow() {
		var book = library.getBooks().getFirst();

		select(viewer, book);

		assertEquals("Lorenzo's Book", titleControl(book).getText());
	}

	@Test
	public void executesDetailEditAsCommandOfTheView() {
		var book = library.getBooks().getFirst();
		select(viewer, book);
		var title = titleControl(book);

		withDirtyNotifications(view, notifications -> {
			title.setText(EDITED_TITLE);

			var edit = assertAndGetUndoCommand(stack, SetCommand.class);
			assertSame(book, edit.getOwner());
			assertEquals(EDITED_TITLE, book.getTitle());
			awaitDirtyNotifications(view, notifications, List.of(true));
		});
	}

	@Test
	public void refreshesMasterRowAfterDetailEdit() {
		var book = library.getBooks().getFirst();
		select(viewer, book);

		titleControl(book).setText(EDITED_TITLE);

		awaitCellText(viewer, book, "title", EDITED_TITLE);
	}

	@Test
	public void persistsDetailEditWhenViewIsSaved() {
		var book = library.getBooks().getFirst();
		select(viewer, book);
		titleControl(book).setText(EDITED_TITLE);

		savePartDirectly(view);

		var persisted = (Library) reloadPersistedModel(file).getContents().getFirst();
		assertEquals(List.of(EDITED_TITLE, "Another Book"), persisted.getBooks().stream().map(Book::getTitle).toList());
	}

	private Text titleControl(Book book) {
		return assertAndGetBoundControl(detailForm(view, FormDetailComposite.class), Text.class, book, BOOK__TITLE);
	}
}
