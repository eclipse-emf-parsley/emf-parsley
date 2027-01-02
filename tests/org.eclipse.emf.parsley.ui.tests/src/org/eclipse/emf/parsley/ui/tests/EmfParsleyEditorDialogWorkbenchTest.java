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

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.doubleClick;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.expandTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises an editor whose contribution opens a dialog on double click and
 * submits its edits as undoable commands.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorDialogWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String EDITOR_ID = "org.eclipse.emf.parsley.tests.views.undoabledialogeditor";
	private static final String ORIGINAL_NAME = "My Library";
	private static final String EDITED_NAME = "Edited library";

	private EmfTreeEditor editor;
	private TreeViewer tree;
	private Library library;

	@Before
	public void openContributedEditor() throws CoreException {
		var file = importLibraryModel();
		editor = openEditor(file, EDITOR_ID, EmfTreeEditor.class);
		tree = editorTreeViewer(editor);
		library = (Library) loadedLibraryResource(tree, file).getContents().getFirst();
	}

	@Test
	public void marksEditorDirtyUntilAcceptedDialogEditIsUndone() {
		withDirtyNotifications(editor, notifications -> {
			editNameInDialog(EDITED_NAME, "OK");
			assertEquals(EDITED_NAME, library.getName());
			awaitDirtyNotifications(editor, notifications, List.of(true));

			undo();

			assertEquals(ORIGINAL_NAME, library.getName());
			awaitDirtyNotifications(editor, notifications, List.of(true, false));
		});
	}

	@Test
	public void marksEditorDirtyWhenSavedDialogEditIsUndoneAndRedone() {
		withDirtyNotifications(editor, notifications -> {
			editNameInDialog(EDITED_NAME, "OK");
			awaitDirtyNotifications(editor, notifications, List.of(true));
			savePartDirectly(editor);

			undo();
			assertEquals(ORIGINAL_NAME, library.getName());
			awaitDirtyNotifications(editor, notifications, List.of(true, false, true));
			savePartDirectly(editor);

			redo();
			assertEquals(EDITED_NAME, library.getName());
			awaitDirtyNotifications(editor, notifications, List.of(true, false, true, false, true));
		});
	}

	@Test
	public void refreshesTreeAfterAcceptedDialogEditAndItsUndo() {
		editNameInDialog(EDITED_NAME, "OK");
		awaitLibraryLabel("Library " + EDITED_NAME);

		undo();

		awaitLibraryLabel("Library " + ORIGINAL_NAME);
	}

	@Test
	public void staysCleanWhenDialogIsCancelled() {
		withDirtyNotifications(editor, notifications -> {
			editNameInDialog("Discarded", "Cancel");
			processPendingEvents();

			assertEquals(ORIGINAL_NAME, library.getName());
			assertEquals("Library " + ORIGINAL_NAME, libraryItem().getText());
			assertFalse(editor.isDirty());
			assertEquals(List.of(), notifications);
		});
	}

	private void editNameInDialog(String name, String button) {
		selectTreeItem(libraryItem());
		runWithExpectedDialog(getWorkbenchWindow().getShell(), 5000, () -> doubleClick(tree.getTree()),
				"Library " + library.getName(), dialog -> {
					assertAndGetBoundControl(dialog, Text.class, library, LIBRARY__NAME).setText(name);
					pressDialogButton(dialog, button);
				});
	}

	private TreeItem libraryItem() {
		var resourceItem = assertAndGetUniqueItemByData(tree.getTree().getItems(), library.eResource());
		expandTreeItem(resourceItem);
		return assertAndGetUniqueItemByData(resourceItem.getItems(), library);
	}

	private void awaitLibraryLabel(String label) {
		waitUntil("library item to display " + label, 5000, () -> label.equals(libraryItem().getText()));
	}
}
