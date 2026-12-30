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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildPresent;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertWriterDisplayed;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertWriterRemoved;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.ui.action.DeleteAction;
import org.eclipse.emf.edit.ui.action.RedoAction;
import org.eclipse.emf.edit.ui.action.UndoAction;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.VideoCassette;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTreeFormView;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.ui.actions.ActionFactory;
import org.junit.Test;

/**
 * Exercises workbench command routing to active saveable views.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableViewCommandsWorkbenchTest extends AbstractSaveableViewWorkbenchTest {

	@Test
	public void routesUndoAndRedoThroughActiveView() throws Exception {
		var fixture = openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class, TreeViewer.class);
		var view = fixture.view();
		var viewer = fixture.viewer();
		var library = fixture.model();
		var stack = fixture.stack();
		var writer = library.getWriters().getFirst();
		viewer.expandToLevel(library, 1);
		select(viewer, writer);
		assertWriterReferences(library, writer);

		var bars = view.getViewSite().getActionBars();
		var delete = bars.getGlobalActionHandler(ActionFactory.DELETE.getId());
		var undo = bars.getGlobalActionHandler(ActionFactory.UNDO.getId());
		var redo = bars.getGlobalActionHandler(ActionFactory.REDO.getId());
		assertTrue("Expected the view's registered Delete action", delete instanceof DeleteAction);
		assertTrue("Expected the view's registered Undo action", undo instanceof UndoAction);
		assertTrue("Expected the view's registered Redo action", redo instanceof RedoAction);
		assertUndoRedo(fixture, undo, redo, false, false);

		withDirtyNotifications(view, notifications -> {
			runContextMenuAction(viewer.getControl(), List.of(), action -> action == delete);
			var deletion = requireUndoCommand(stack, DeleteCommand.class);
			assertWriterRemoved(library);
			awaitDirtyTransition(fixture, notifications, List.of(true));
			assertUndoRedo(fixture, undo, redo, true, false);

			undo();
			assertSame(deletion, stack.getRedoCommand());
			assertWriterReferences(library, writer);
			awaitDirtyTransition(fixture, notifications, List.of(true, false));
			assertUndoRedo(fixture, undo, redo, false, true);
			awaitTreeChildPresent(viewer, library, writer);
			assertWriterDisplayed(viewer, library, writer);

			redo();
			assertSame(deletion, stack.getUndoCommand());
			assertWriterRemoved(library);
			awaitDirtyTransition(fixture, notifications, List.of(true, false, true));
			assertUndoRedo(fixture, undo, redo, true, false);
		});
	}

	@Test
	public void restoresWriterThroughWorkbenchUndoInTreeForm() throws Exception {
		var fixture = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class, TreeViewer.class);
		var tree = fixture.viewer();
		var library = fixture.model();
		var writer = library.getWriters().getFirst();
		tree.expandToLevel(library, 1);
		assertWriterDisplayed(tree, library, writer);
		selectAndRunContextMenuAction(tree, writer, "Delete");
		awaitTreeChildAbsent(tree, library, writer);

		undo();

		awaitTreeChildPresent(tree, library, writer);
	}

	private void assertUndoRedo(SaveableViewFixture<?, ?> fixture, IAction undo, IAction redo,
			boolean canUndo, boolean canRedo) {
		assertSame("Active view for Undo and Redo", fixture.view(), getActivePage().getActivePart());
		assertEquals("Undo stack state", canUndo, fixture.stack().canUndo());
		assertEquals("Redo stack state", canRedo, fixture.stack().canRedo());
		assertRoutedActionState(ActionFactory.UNDO, undo, canUndo);
		assertRoutedActionState(ActionFactory.REDO, redo, canRedo);
	}

	private void awaitDirtyTransition(SaveableViewFixture<?, ?> fixture, List<Boolean> notifications,
			List<Boolean> expected) {
		waitUntil("dirty notifications " + expected + " in " + fixture.file().getFullPath(), TIMEOUT_MILLIS,
				() -> notifications.size() >= expected.size());
		assertEquals(expected, notifications);
		assertEquals(expected.getLast(), fixture.view().isDirty());
	}

	private static void assertWriterReferences(Library model, Writer writer) {
		assertEquals(List.of(writer), model.getWriters());
		for (var item : model.getStock()) {
			if (item instanceof Book book) {
				assertSame(writer, book.getAuthor());
			} else if (item instanceof VideoCassette video) {
				assertEquals(List.of(writer), video.getCast());
			}
		}
	}
}
