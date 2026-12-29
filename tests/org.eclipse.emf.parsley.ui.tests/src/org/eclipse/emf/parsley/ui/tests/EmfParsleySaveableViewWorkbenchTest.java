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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildPresent;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertWriterDisplayed;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertWriterRemoved;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.ui.action.DeleteAction;
import org.eclipse.emf.edit.ui.action.RedoAction;
import org.eclipse.emf.edit.ui.action.UndoAction;
import org.eclipse.emf.parsley.examples.library.AudioVisualItem;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.BookOnTape;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.VideoCassette;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.listeners.OpenDialogMouseAdapter;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeViewWithSpecificColumns;
import org.eclipse.emf.parsley.views.SaveableTreeView;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseListener;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.actions.ActionFactory;
import org.junit.After;
import org.junit.Test;

/**
 * Exercises the contributed Library views, their actions, and their saved model.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableViewWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String TREE_VIEW_ID = "org.eclipse.emf.parsley.tests.views.testsaveabletreeview";
	private static final String COLUMNS_VIEW_ID = "org.eclipse.emf.parsley.tests.views.testsaveabletreeviewwithSpecificColumns";
	private static final int TIMEOUT_MILLIS = 5000;
	private static final List<String> ORIGINAL_TITLES = List.of(
			"Lorenzo's Book", "Another Book", "My Video", "My Damaged Video");

	private IFile file;
	private SaveableTreeView view;
	private TreeViewer viewer;
	private Library library;
	private BasicCommandStack stack;

	@Test
	public void displaysConfiguredColumnsForLibraryAndWriter() throws Exception {
		openLibraryView(COLUMNS_VIEW_ID, TestSaveableTreeViewWithSpecificColumns.class);
		var tree = viewer.getTree();
		assertTrue(tree.getHeaderVisible());
		assertEquals(List.of("", "name", "address"), columnHeaders(tree));
		var libraryItem = libraryItem();
		assertFalse(libraryItem.getExpanded());
		assertCellText(libraryItem, "address", "Library's address");
		waitUntil("visible tree in " + COLUMNS_VIEW_ID, TIMEOUT_MILLIS, tree::isVisible);

		viewer.expandToLevel(library, 1);
		libraryItem = libraryItem();
		assertTrue(libraryItem.getExpanded());
		var writerItem = findUniqueItemByData(libraryItem.getItems(), library.getWriters().getFirst());
		assertCellText(writerItem, "name", "Writer Lorenzo Bettini");
		assertCellText(writerItem, "address", "writer's address");
	}

	@Test
	public void selectsNewBookOnTapeFromContributedChildAction() throws Exception {
		openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class);
		select(viewer, library);
		assertPartSelection(view, viewer, library);
		assertEquals("Library My Library", libraryItem().getText());
		assertTrue(viewer.getTree().getTypedListeners(SWT.MouseDoubleClick, MouseListener.class)
				.anyMatch(OpenDialogMouseAdapter.class::isInstance));
		assertFalse("Library must be collapsed before New Child", libraryItem().getExpanded());

		runContextMenuAction(viewer.getControl(), "New Child", "Book On Tape");

		var creation = requireUndoCommand(stack, CreateChildCommand.class);
		var added = requireSingleCommandResult(creation, BookOnTape.class);
		waitUntil("Library expanded and new Book On Tape selected in " + file.getFullPath(), TIMEOUT_MILLIS,
				() -> libraryItem().getExpanded() && viewer.getStructuredSelection().getFirstElement() == added);
		var child = findUniqueItemByData(libraryItem().getItems(), added);
		assertEquals("Book On Tape", child.getText());
		assertSingleSelectedItem("saveable Library tree", viewer.getTree(), child);
		assertPartSelection(view, viewer, added);
	}

	@Test
	public void routesUndoAndRedoThroughActiveView() throws Exception {
		openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class);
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
		assertUndoRedo(undo, redo, false, false);

		var notifications = new ArrayList<Boolean>();
		IPropertyListener listener = (source, property) -> {
			if (source == view && property == ISaveablePart.PROP_DIRTY) {
				notifications.add(view.isDirty());
			}
		};
		view.addPropertyListener(listener);
		try {
			runContextMenuAction(viewer.getControl(), List.of(), action -> action == delete);
			var deletion = requireUndoCommand(stack, DeleteCommand.class);
			assertWriterRemoved(library);
			awaitDirtyTransition(notifications, List.of(true));
			assertUndoRedo(undo, redo, true, false);

			undo();
			assertSame(deletion, stack.getRedoCommand());
			assertWriterReferences(library, writer);
			awaitDirtyTransition(notifications, List.of(true, false));
			assertUndoRedo(undo, redo, false, true);
			awaitTreeChildPresent(viewer, library, writer);
			assertWriterDisplayed(viewer, library, writer);

			redo();
			assertSame(deletion, stack.getUndoCommand());
			assertWriterRemoved(library);
			awaitDirtyTransition(notifications, List.of(true, false, true));
			assertUndoRedo(undo, redo, true, false);
		} finally {
			view.removePropertyListener(listener);
		}
	}

	@Test
	public void persistsWriterDeletionOnExplicitSave() throws Exception {
		openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class);
		var writer = library.getWriters().getFirst();
		var deletion = DeleteCommand.create(view.getEditingDomain(), writer);
		assertTrue(deletion.canExecute());
		stack.execute(deletion);
		assertTrue(view.isDirty());
		awaitQueuedSaveableViewCallbacks("queued Writer deletion", TIMEOUT_MILLIS);

		var monitor = new NullProgressMonitor();
		view.doSave(monitor);

		assertFalse(monitor.isCanceled());
		assertFalse(view.isDirty());
		assertFalse(stack.isSaveNeeded());
		var resource = reloadPersistedModel(file);
		assertTrue("Reload warnings: " + resource.getWarnings(), resource.getWarnings().isEmpty());
		var persisted = (Library) resource.getContents().getFirst();
		assertWriterRemoved(persisted);
		assertEquals("My Library", persisted.getName());
		assertEquals(ORIGINAL_TITLES, existingStockTitles(persisted));
		assertEquals(List.of("Foo"), persisted.getBorrowers().stream().map(borrower -> borrower.getFirstName()).toList());
	}

	@After
	public void finishOwnedViewActions() {
		if (stack != null && stack.getMostRecentCommand() != null) {
			while (stack.isSaveNeeded() && stack.canUndo()) {
				stack.undo();
			}
			assertFalse("Undo should leave the test-owned view clean", view.isDirty());
			awaitQueuedSaveableViewCallbacks("queued cleanup for " + file.getFullPath(), TIMEOUT_MILLIS);
		}
	}

	private void openLibraryView(String id, Class<? extends SaveableTreeView> type) throws Exception {
		assertNull("The test requires its own view " + id, getActivePage().findViewReference(id));
		file = importLibraryModel();
		view = openView(id, type);
		activatePart(view);
		viewer = viewTreeViewer(view);
		var resource = requireResourceViewerInput(viewer, platformResourceURI(file),
				view.getEditingDomain().getResourceSet());
		assertLoadedFixtureResource(resource);
		assertEquals(1, resource.getContents().size());
		library = (Library) resource.getContents().getFirst();
		stack = (BasicCommandStack) view.getEditingDomain().getCommandStack();
	}

	private TreeItem libraryItem() {
		return findUniqueItemByData(viewer.getTree().getItems(), library);
	}

	private void assertUndoRedo(IAction undo, IAction redo, boolean canUndo, boolean canRedo) {
		assertEquals("Undo stack state", canUndo, stack.canUndo());
		assertEquals("Redo stack state", canRedo, stack.canRedo());
		assertCommandState(ActionFactory.UNDO, undo, canUndo);
		assertCommandState(ActionFactory.REDO, redo, canRedo);
	}

	private void assertCommandState(ActionFactory factory, IAction action, boolean enabled) {
		String id = factory.getCommandId();
		var command = workbenchCommand(id);
		assertTrue("Workbench command definition unavailable: " + id, command.isDefined());
		assertTrue("Active view action did not resolve to a workbench handler for " + id, command.isHandled());
		assertEquals("Registered action enabled state for " + id, enabled, action.isEnabled());
		assertEquals("Workbench handler enabled state for " + id, enabled, command.isEnabled());
	}

	private void awaitDirtyTransition(List<Boolean> notifications, List<Boolean> expected) {
		waitUntil("dirty notifications " + expected + " in " + file.getFullPath(), TIMEOUT_MILLIS,
				() -> notifications.size() >= expected.size());
		assertEquals(expected, notifications);
		assertEquals(expected.getLast(), view.isDirty());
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

	private static List<String> existingStockTitles(Library model) {
		return model.getStock().stream().filter(item -> !(item instanceof BookOnTape))
				.map(item -> item instanceof Book book ? book.getTitle() : ((AudioVisualItem) item).getTitle()).toList();
	}
}
