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
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectComboItem;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableFormView;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPropertyListener;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises edits made in selection views against the editor that owns the model.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionEditingWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private LibraryEditorFixture source;

	@Before
	public void openSourceEditor() throws Exception {
		source = openLibraryEditorFixture();
	}

	@Test
	public void routesSelectionViewPopupCommandToSourceEditor() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableFormView.DEFAULT_VIEW_ID,
				TestOnSelectionLibraryBooksTableFormView.class);
		var library = source.library();
		var original = library.getBooks().getFirst();
		var stack = source.editor().getEditingDomain().getCommandStack();
		var table = viewTableViewer(view);

		activatePart(source.editor());
		select(source.tree(), source.resource());
		activatePart(view);
		select(table, original);
		assertFalse(stack.canUndo());

		assertEditorNotifiedBy(() -> runContextMenuAction(table, "New Sibling", "Book"));

		var command = requireUndoCommand(stack, CreateChildCommand.class);
		var added = requireSingleCommandResult(command, Book.class);
		assertNotSame(original, added);
		assertSame(library, added.eContainer());
	}

	@Test
	public void notifiesEditorWhenBoundTextChanges() throws Exception {
		var view = openWritableDetailView();
		var library = source.library();
		activatePart(source.editor());
		select(source.tree(), library);
		assertPartSelection(source.editor(), source.tree(), library);
		var name = requireBoundControl(detailForm(view, FormDetailComposite.class), Text.class, library, LIBRARY__NAME);

		assertEditorNotifiedBy(() -> name.setText("Renamed model"));
	}

	@Test
	public void notifiesEditorWhenBoundReferenceIsCleared() throws Exception {
		var view = openWritableDetailView();
		var book = (Book) source.library().getStock().getFirst();
		activatePart(source.editor());
		select(source.tree(), book);
		assertPartSelection(source.editor(), source.tree(), book);
		var author = requireBoundControl(detailForm(view, FormDetailComposite.class), Combo.class, book, BOOK__AUTHOR);

		assertEditorNotifiedBy(() -> selectComboItem(author, ""));
	}

	private void assertEditorNotifiedBy(Runnable edit) {
		var editor = source.editor();
		assertFalse(editor.isDirty());
		var notifications = new ArrayList<Boolean>();
		IPropertyListener listener = (sender, property) -> {
			if (sender == editor && property == IEditorPart.PROP_DIRTY) {
				notifications.add(editor.isDirty());
			}
		};
		editor.addPropertyListener(listener);
		try {
			edit.run();
			waitUntil("source editor dirty notification", 5000, () -> !notifications.isEmpty());
			assertEquals(List.of(true), notifications);
		} finally {
			editor.removePropertyListener(listener);
		}
	}
}
