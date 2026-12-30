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
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertSame;

import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableFormView;
import org.junit.Test;

/**
 * Exercises command routing from a selection view to the editor that owns the model.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionEditingWorkbenchTest extends AbstractLibraryWorkbenchTest {

	@Test
	public void routesSelectionViewPopupCommandToSourceEditor() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableFormView.DEFAULT_VIEW_ID,
				TestOnSelectionLibraryBooksTableFormView.class);
		var file = importLibraryModel();
		var editor = openLibraryTreeEditor(file);
		var editorTree = editorTreeViewer(editor);
		var resource = loadedLibraryResource(editorTree, file);
		var library = (Library) resource.getContents().getFirst();
		var original = library.getBooks().getFirst();
		var stack = editor.getEditingDomain().getCommandStack();
		var table = viewTableViewer(view);

		activatePart(editor);
		select(editorTree, resource);
		activatePart(view);
		select(table, original);
		assertFalse(stack.canUndo());

		assertEditorNotifiedBy(editor, () -> runContextMenuAction(table, "New Sibling", "Book"));

		var command = requireUndoCommand(stack, CreateChildCommand.class);
		var added = requireSingleCommandResult(command, Book.class);
		assertNotSame(original, added);
		assertSame(library, added.eContainer());
	}
}
