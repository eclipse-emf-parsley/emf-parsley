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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableRowDataIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitCellText;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookRows;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookTitle;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableFormView;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Specifies the selection-driven table-form view: the master shows the objects
 * of the configured EClass contained in the selection of another part, and the
 * detail form binds the selected row and edits it through the editing domain
 * of the source editor.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionTableFormViewWorkbenchTest
		extends AbstractOnSelectionViewerViewContractTest<TableViewer> {

	private static final String EDITED_TITLE = "Edited title";

	public EmfParsleySelectionTableFormViewWorkbenchTest() {
		super(TestOnSelectionLibraryBooksTableFormView.DEFAULT_VIEW_ID, TestOnSelectionLibraryBooksTableFormView.class,
				TableViewer.class);
	}

	@Test
	public void displaysConfiguredEClassObjectsOfSelection() {
		publishSelection(source.editor(), source.tree(), library);

		assertBookRows(viewer, library);

		publishSelection(source.editor(), source.tree(), library.getWriters().getFirst());
		assertTableRowDataIgnoringOrder(viewer);

		publishSelection(source.editor(), source.tree(), source.resource());
		assertSame(source.resource(), viewer.getInput());
		assertBookRows(viewer, library);
	}

	@Test
	public void clearsMasterWhenSelectionIsEmpty() {
		publishSelection(source.editor(), source.tree(), library);

		clearSelection(source.tree());

		assertTrue(getWorkbenchWindow().getSelectionService().getSelection().isEmpty());
		assertNull(viewer.getInput());
		assertEquals(0, viewer.getTable().getItemCount());
	}

	@Test
	public void bindsDetailFormToSelectedRow() {
		var book = selectFirstBookInMaster();

		assertEquals("Lorenzo's Book", titleControl(book).getText());
	}

	@Test
	public void executesDetailEditInSourceEditorDomain() {
		var book = selectFirstBookInMaster();
		var title = titleControl(book);
		var editor = source.editor();

		withDirtyNotifications(editor, notifications -> {
			title.setText(EDITED_TITLE);

			assertSame(book, assertAndGetUndoCommand(source.commandStack(), SetCommand.class).getOwner());
			assertEquals(EDITED_TITLE, book.getTitle());
			awaitDirtyNotifications(editor, notifications, List.of(true));
		});
	}

	@Test
	public void refreshesMasterRowAfterDetailEdit() {
		var book = selectFirstBookInMaster();

		titleControl(book).setText(EDITED_TITLE);

		awaitCellText(viewer, book, "title", EDITED_TITLE);
		assertBookTitle(viewer, library.getBooks().getLast(), "Another Book");
	}

	private Book selectFirstBookInMaster() {
		var book = library.getBooks().getFirst();
		publishSelection(source.editor(), source.tree(), library);
		activatePart(view);
		select(viewer, book);
		return book;
	}

	private Text titleControl(Book book) {
		return assertAndGetBoundControl(detailForm(view, FormDetailComposite.class), Text.class, book, BOOK__TITLE);
	}
}
