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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementText;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.views.OnSelectionTreeFormView;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Specifies the selection-driven tree-form view: the master shows the
 * children of the selection of another part and keeps them when the selection
 * becomes empty, and the detail form binds the selected element and edits it
 * through the editing domain of the source editor.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionTreeFormViewWorkbenchTest
		extends AbstractOnSelectionViewerViewContractTest<TreeViewer> {

	private static final String EDITED_TITLE = "Edited title";

	public EmfParsleySelectionTreeFormViewWorkbenchTest() {
		super("org.eclipse.emf.parsley.treeformview", OnSelectionTreeFormView.class, TreeViewer.class);
	}

	@Test
	public void keepsMasterInputWhenSelectionIsEmpty() {
		publishSelection(source.editor(), source.tree(), library);

		clearSelection(source.tree());

		assertTrue(getWorkbenchWindow().getSelectionService().getSelection().isEmpty());
		assertSame(library, viewer.getInput());
	}

	@Test
	public void bindsDetailFormToSelectedElement() {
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
	public void refreshesMasterLabelAfterDetailEdit() {
		var book = selectFirstBookInMaster();

		titleControl(book).setText(EDITED_TITLE);

		awaitElementText(viewer, book, "Book " + EDITED_TITLE);
		var other = library.getBooks().getLast();
		assertEquals("Book Another Book", assertAndGetUniqueItemByData(viewer.getTree().getItems(), other).getText());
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
