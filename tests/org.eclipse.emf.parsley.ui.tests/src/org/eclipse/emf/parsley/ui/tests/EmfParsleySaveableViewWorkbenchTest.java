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

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.ui.action.CreateChildAction;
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
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseListener;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.junit.After;
import org.junit.Test;
import org.junit.runners.model.MultipleFailureException;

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
	private boolean actionUpdatePending;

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
		assertSame(viewer, view.getSite().getSelectionProvider());
		assertFalse(view.isDirty());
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
		assertFalse(view.isDirty());
		var originalStock = List.copyOf(library.getStock());
		assertEquals(ORIGINAL_TITLES, existingStockTitles(library));
		assertTrue(originalStock.stream().noneMatch(BookOnTape.class::isInstance));

		var childAction = populatedMenu(viewer, menu -> {
			var newChild = Arrays.stream(menu.getItems())
					.filter(MenuManager.class::isInstance).map(MenuManager.class::cast)
					.filter(submenu -> "&New Child".equals(submenu.getMenuText())).toList();
			assertEquals("Expected one New Child submenu in " + TREE_VIEW_ID, 1, newChild.size());
			return uniqueMenuAction(newChild.getFirst(),
					action -> action instanceof CreateChildAction && "Book On Tape".equals(action.getText()));
		});
		assertTrue(childAction.isEnabled());
		assertPartSelection(view, viewer, library);
		actionUpdatePending = true;
		childAction.run();

		assertTrue("Expected a CreateChildCommand on the view stack", stack.getUndoCommand() instanceof CreateChildCommand);
		assertEquals(originalStock.size() + 1, library.getStock().size());
		var tapes = library.getStock().stream().filter(BookOnTape.class::isInstance).toList();
		assertEquals(1, tapes.size());
		var added = tapes.getFirst();
		assertSame(library, added.eContainer());
		assertSameElementsIgnoringOrder(originalStock, library.getStock().stream().filter(item -> item != added).toList());
		waitUntil(TREE_VIEW_ID + " to expand the Library and select the new Book On Tape in " + file.getFullPath(),
				TIMEOUT_MILLIS, () -> libraryItem().getExpanded()
						&& viewer.getStructuredSelection().getFirstElement() == added);
		actionUpdatePending = false;
		var child = findUniqueItemByData(libraryItem().getItems(), added);
		assertEquals("Book On Tape", child.getText());
		assertSingleSelectedItem("saveable Library tree", viewer.getTree(), child);
		assertPartSelection(view, viewer, added);
		assertTrue(view.isDirty());

		saveOwnedView();
		var persisted = reloadLibrary();
		assertEquals(originalStock.size() + 1, persisted.getStock().size());
		assertEquals(1, persisted.getStock().stream().filter(BookOnTape.class::isInstance).count());
		assertEquals(ORIGINAL_TITLES, existingStockTitles(persisted));
	}

	@Test
	public void deletesUndoesRedoesAndSavesThroughActiveView() throws Exception {
		openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class);
		var writer = library.getWriters().getFirst();
		viewer.expandToLevel(library, 1);
		select(viewer, writer);
		var writerItem = findUniqueItemByData(libraryItem().getItems(), writer);
		assertEquals("Writer Lorenzo Bettini", writerItem.getText());
		assertSingleSelectedItem("saveable Library tree", viewer.getTree(), writerItem);
		assertPartSelection(view, viewer, writer);
		assertFalse(view.isDirty());
		assertWriterReferences(library, writer);

		var bars = view.getViewSite().getActionBars();
		var delete = bars.getGlobalActionHandler(ActionFactory.DELETE.getId());
		var undo = bars.getGlobalActionHandler(ActionFactory.UNDO.getId());
		var redo = bars.getGlobalActionHandler(ActionFactory.REDO.getId());
		assertTrue("Expected the view's registered Delete action", delete instanceof DeleteAction);
		assertTrue("Expected the view's registered Undo action", undo instanceof UndoAction);
		assertTrue("Expected the view's registered Redo action", redo instanceof RedoAction);

		var window = getWorkbenchWindow();
		var commands = window.getService(ICommandService.class);
		var handlers = window.getService(IHandlerService.class);
		assertNotNull("Workbench command service unavailable in this test product", commands);
		assertNotNull("Workbench handler service unavailable in this test product", handlers);
		assertUndoRedo(commands, undo, redo, false, false);

		var notifications = new ArrayList<Boolean>();
		IPropertyListener listener = (source, property) -> {
			if (source == view && property == ISaveablePart.PROP_DIRTY) {
				notifications.add(view.isDirty());
			}
		};
		view.addPropertyListener(listener);
		try {
			var popupDelete = populatedMenu(viewer, menu -> uniqueMenuAction(menu, action -> action == delete));
			assertTrue(popupDelete.isEnabled());
			assertPartSelection(view, viewer, writer);
			actionUpdatePending = true;
			popupDelete.run();
			var deleteCommand = stack.getUndoCommand();
			assertTrue("Expected a DeleteCommand on the view stack", deleteCommand instanceof DeleteCommand);
			assertTrue(view.isDirty());
			assertWriterRemoved(library);
			awaitDirtyTransition(notifications, 1, writer, false, "Delete");
			assertUndoRedo(commands, undo, redo, true, false);

			actionUpdatePending = true;
			assertSame(view, getActivePage().getActivePart());
			handlers.executeCommand(ActionFactory.UNDO.getCommandId(), null);
			assertSame(deleteCommand, stack.getRedoCommand());
			assertSame(writer, library.getWriters().getFirst());
			assertWriterReferences(library, writer);
			assertFalse(view.isDirty());
			awaitDirtyTransition(notifications, 2, writer, true, "Undo");
			assertEquals("Writer Lorenzo Bettini", findUniqueItemByData(libraryItem().getItems(), writer).getText());
			assertUndoRedo(commands, undo, redo, false, true);

			actionUpdatePending = true;
			assertSame(view, getActivePage().getActivePart());
			handlers.executeCommand(ActionFactory.REDO.getCommandId(), null);
			assertSame(deleteCommand, stack.getUndoCommand());
			assertWriterRemoved(library);
			assertTrue(view.isDirty());
			awaitDirtyTransition(notifications, 3, writer, false, "Redo");
			assertUndoRedo(commands, undo, redo, true, false);

			saveOwnedView();
			assertEquals("Dirty notifications from the view", List.of(true, false, true, false), notifications);
			var persisted = reloadLibrary();
			assertWriterRemoved(persisted);
			assertEquals("My Library", persisted.getName());
			assertEquals(ORIGINAL_TITLES, existingStockTitles(persisted));
			assertEquals(List.of("Foo"), persisted.getBorrowers().stream().map(borrower -> borrower.getFirstName()).toList());
		} finally {
			view.removePropertyListener(listener);
		}
	}

	@After
	public void finishOwnedViewActions() throws Exception {
		if (view == null) {
			return;
		}
		var failures = new ArrayList<Throwable>();
		if (actionUpdatePending) {
			try {
				// Leave the view live until its command and selection callbacks can run.
				var display = getDisplay();
				var reachedMarker = new boolean[1];
				display.asyncExec(() -> display.asyncExec(() -> reachedMarker[0] = true));
				waitUntil("queued cleanup for " + view.getSite().getId() + " on " + file.getFullPath(),
						TIMEOUT_MILLIS, () -> reachedMarker[0]);
			} catch (RuntimeException | AssertionError failure) {
				failures.add(failure);
			}
		}
		try {
			if (view.isDirty()) {
				saveOwnedView();
			}
		} catch (RuntimeException | AssertionError failure) {
			failures.add(failure);
		}
		MultipleFailureException.assertEmpty(failures);
	}

	private void openLibraryView(String id, Class<? extends SaveableTreeView> type) throws Exception {
		assertNull("The test requires its own view " + id, getActivePage().findViewReference(id));
		file = importLibraryModel();
		view = openView(id, type);
		activatePart(view);
		viewer = viewTreeViewer(view);
		assertTrue("Expected the view's own Resource as viewer input", viewer.getInput() instanceof Resource);
		var resource = (Resource) viewer.getInput();
		assertEquals(platformResourceURI(file), resource.getURI());
		assertSame(view.getEditingDomain().getResourceSet(), resource.getResourceSet());
		assertTrue(resource.isLoaded());
		assertTrue(resource.getErrors().toString(), resource.getErrors().isEmpty());
		assertEquals(1, resource.getContents().size());
		library = (Library) resource.getContents().getFirst();
		stack = (BasicCommandStack) view.getEditingDomain().getCommandStack();
	}

	private TreeItem libraryItem() {
		return findUniqueItemByData(viewer.getTree().getItems(), library);
	}

	static IAction populatedMenu(StructuredViewer viewer, Function<MenuManager, IAction> lookup) {
		var menu = viewer.getControl().getMenu();
		assertNotNull("The registered viewer popup is missing", menu);
		assertTrue(menu.getData(MenuManager.MANAGER_KEY) instanceof MenuManager);
		var manager = (MenuManager) menu.getData(MenuManager.MANAGER_KEY);
		assertSame(menu, manager.getMenu());
		assertEquals("#PopUp", manager.getMenuText());
		assertTrue(manager.getRemoveAllWhenShown());
		try {
			// Dispatch through SWT and JFace on the actual registered menu.
			menu.notifyListeners(SWT.Show, new Event());
			return lookup.apply(manager);
		} finally {
			menu.notifyListeners(SWT.Hide, new Event());
		}
	}

	static IAction uniqueMenuAction(MenuManager menu, Predicate<IAction> matches) {
		var actions = Arrays.stream(menu.getItems())
				.filter(ActionContributionItem.class::isInstance).map(ActionContributionItem.class::cast)
				.map(ActionContributionItem::getAction).filter(matches).toList();
		assertEquals("Expected one matching action in " + menu.getMenuText(), 1, actions.size());
		return actions.getFirst();
	}

	private void assertUndoRedo(ICommandService commands, IAction undo, IAction redo,
			boolean canUndo, boolean canRedo) {
		assertEquals("Undo stack state", canUndo, stack.canUndo());
		assertEquals("Redo stack state", canRedo, stack.canRedo());
		assertCommandState(commands, ActionFactory.UNDO, undo, canUndo);
		assertCommandState(commands, ActionFactory.REDO, redo, canRedo);
	}

	private static void assertCommandState(ICommandService commands, ActionFactory factory, IAction action,
			boolean enabled) {
		String id = factory.getCommandId();
		var command = commands.getCommand(id);
		assertTrue("Workbench command definition unavailable: " + id, command.isDefined());
		assertTrue("Active view action did not resolve to a workbench handler for " + id, command.isHandled());
		assertEquals("Registered action enabled state for " + id, enabled, action.isEnabled());
		assertEquals("Workbench handler enabled state for " + id, enabled, command.isEnabled());
	}

	private void awaitDirtyTransition(List<Boolean> notifications, int expectedCount, Writer writer,
			boolean writerVisible, String operation) {
		waitUntil(operation + " dirty notification and Writer display in " + file.getFullPath(), TIMEOUT_MILLIS,
				() -> notifications.size() >= expectedCount
						&& (Arrays.stream(libraryItem().getItems()).anyMatch(item -> item.getData() == writer))
								== writerVisible);
		actionUpdatePending = false;
	}

	private void saveOwnedView() {
		assertSame(view, findView(view.getSite().getId()));
		view.doSave(new NullProgressMonitor());
		assertFalse("The view should be clean after saving " + file.getFullPath(), view.isDirty());
		assertFalse("The stack must record the save point", stack.isSaveNeeded());
	}

	private Library reloadLibrary() {
		var resource = new ResourceSetImpl().getResource(platformResourceURI(file), true);
		assertTrue("Reload errors: " + resource.getErrors(), resource.getErrors().isEmpty());
		assertTrue("Reload warnings: " + resource.getWarnings(), resource.getWarnings().isEmpty());
		assertNotSame(library.eResource(), resource);
		assertEquals(1, resource.getContents().size());
		var savedLibrary = (Library) resource.getContents().getFirst();
		assertNotSame(library, savedLibrary);
		return savedLibrary;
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

	private static void assertWriterRemoved(Library model) {
		assertTrue(model.getWriters().isEmpty());
		for (var item : model.getStock()) {
			if (item instanceof Book book) {
				assertNull(book.getAuthor());
			} else if (item instanceof VideoCassette video) {
				assertTrue(video.getCast().isEmpty());
			}
		}
	}

	private static List<String> existingStockTitles(Library model) {
		return model.getStock().stream().filter(item -> !(item instanceof BookOnTape))
				.map(item -> item instanceof Book book ? book.getTitle() : ((AudioVisualItem) item).getTitle()).toList();
	}
}
