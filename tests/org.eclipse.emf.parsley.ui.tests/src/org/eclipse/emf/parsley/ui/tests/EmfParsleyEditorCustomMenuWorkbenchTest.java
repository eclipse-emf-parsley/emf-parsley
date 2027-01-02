/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementDisplayed;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Library;
import org.junit.Test;

/**
 * Exercises the popup of an editor whose contribution binds a custom menu builder.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorCustomMenuWorkbenchTest extends AbstractLibraryWorkbenchTest {

	@Test
	public void executesAndUndoesContributedPopupCommand() throws CoreException {
		var file = importLibraryModel();
		var editor = openEditor(file, "org.eclipse.emf.parsley.tests.views.custommenueditor", EmfTreeEditor.class);
		var tree = editorTreeViewer(editor);
		var library = (Library) loadedLibraryResource(tree, file).getContents().getFirst();
		var writer = library.getWriters().getFirst();
		select(tree, writer);

		runContextMenuAction(tree, "New book");

		var book = library.getBooks().getLast();
		assertEquals("A new book", book.getTitle());
		assertSame(writer, book.getAuthor());
		assertTrue(editor.isDirty());
		awaitElementDisplayed(tree, book);

		undo();

		assertFalse(library.getBooks().contains(book));
		assertFalse(editor.isDirty());
	}
}
