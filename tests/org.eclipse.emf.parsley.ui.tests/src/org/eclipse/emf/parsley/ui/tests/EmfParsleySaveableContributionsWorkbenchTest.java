/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.contextMenuActionLabels;
import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogs;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableRowDataIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemPresent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildPresent;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_VALIDATION__NOT_EMPTY;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookTitle;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertWriterDisplayed;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.TreeFormComposite;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.BookOnTape;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.Expectation;
import org.eclipse.emf.parsley.listeners.OpenDialogMouseAdapter;
import org.eclipse.emf.parsley.tests.models.testmodels.TestContainer;
import org.eclipse.emf.parsley.tests.views.ViewsSaveableTreeFormView;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTableFormView;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTableView;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTreeFormView;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView2;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeViewWithColumns;
import org.eclipse.emf.parsley.views.AbstractSaveableViewerView;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseListener;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.PartInitException;
import org.junit.After;
import org.junit.Test;

/**
 * Exercises the contributed tree, table, and master-detail saveable views.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableContributionsWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String VIEW_PREFIX = "org.eclipse.emf.parsley.tests.views";
	private static final String TREE_FORM_ID = VIEW_PREFIX + ".testsaveableresourcetreeformview";
	private static final String TABLE_ID = VIEW_PREFIX + ".testsaveabletableview";
	private static final String TABLE_FORM_ID = VIEW_PREFIX + ".testsaveableresourcetableformview";
	private static final String BOOK_ROOTS_ID = VIEW_PREFIX + ".testsaveabletreeviewelementscontentprovider";
	private static final String COLUMNS_ID = VIEW_PREFIX + ".testsaveabletreeviewwithColumns";
	private static final int TIMEOUT_MILLIS = 5000;

	private IFile file;
	private AbstractSaveableViewerView view;
	private BasicCommandStack stack;

	@Test
	public void exposesStandardEditingActionsInTreeFormPopup() throws Exception {
		var library = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class);
		var tree = viewTreeViewer(view);
		select(tree, library);

		var labels = contextMenuActionLabels(tree.getControl());

		for (var label : List.of("Undo", "Redo", "Validate", "Copy", "Cut", "Paste", "Delete")) {
			assertTrue("Missing popup action " + label + " in " + labels,
					labels.stream().anyMatch(text -> text.equals(label) || text.startsWith(label + " ")));
		}
	}

	@Test
	public void createsBookOnTapeThroughTreeFormPopup() throws Exception {
		var library = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class);
		var tree = viewTreeViewer(view);

		select(tree, library);
		runContextMenuAction(tree, "New Child", "Book On Tape");

		assertEquals(1L, library.getStock().stream().filter(BookOnTape.class::isInstance).count());
	}

	@Test
	public void refreshesTreeFormAfterDeletingWriter() throws Exception {
		var library = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class);
		var tree = viewTreeViewer(view);
		var writer = library.getWriters().getFirst();
		tree.expandToLevel(library, 1);
		assertWriterDisplayed(tree, library, writer);

		selectAndRunContextMenuAction(tree, writer, "Delete");

		awaitTreeChildAbsent(tree, library, writer);
	}

	@Test
	public void restoresWriterThroughWorkbenchUndoInTreeForm() throws Exception {
		var library = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class);
		var tree = viewTreeViewer(view);
		var writer = library.getWriters().getFirst();
		tree.expandToLevel(library, 1);
		assertWriterDisplayed(tree, library, writer);
		selectAndRunContextMenuAction(tree, writer, "Delete");
		awaitTreeChildAbsent(tree, library, writer);

		undo();

		awaitTreeChildPresent(tree, library, writer);
	}

	@Test
	public void addsBookRowThroughTablePopup() throws Exception {
		var library = openLibraryView(TABLE_ID, TestSaveableResourceTableView.class);
		var table = viewTableViewer(view);
		assertTrue(table.getTable().getTypedListeners(SWT.MouseDoubleClick, MouseListener.class)
				.anyMatch(OpenDialogMouseAdapter.class::isInstance));
		var first = library.getBooks().getFirst();
		var second = library.getBooks().getLast();
		assertTableRowDataIgnoringOrder(table, first, second);

		select(table, first);
		runContextMenuAction(table, "New Sibling", "Book");

		var added = requireSingleCommandResult(requireUndoCommand(stack, CreateChildCommand.class), Book.class);
		awaitItemPresent(table, added);
		assertTableRowDataIgnoringOrder(table, first, second, added);
		assertOriginalBookTitles(table, first, second);
	}

	@Test
	public void addsBookRowThroughTableFormPopup() throws Exception {
		var library = openLibraryView(TABLE_FORM_ID, TestSaveableResourceTableFormView.class);
		var table = viewTableViewer(view);
		var first = library.getBooks().getFirst();
		var second = library.getBooks().getLast();
		assertTableRowDataIgnoringOrder(table, first, second);

		select(table, first);
		runContextMenuAction(table, "New Sibling", "Book");

		var added = requireSingleCommandResult(requireUndoCommand(stack, CreateChildCommand.class), Book.class);
		awaitItemPresent(table, added);
		assertTableRowDataIgnoringOrder(table, first, second, added);
		assertOriginalBookTitles(table, first, second);
	}

	@Test
	public void removesBookRowThroughTablePopup() throws Exception {
		var library = openLibraryView(TABLE_ID, TestSaveableResourceTableView.class);
		var table = viewTableViewer(view);
		var deleted = library.getBooks().getFirst();
		var remaining = library.getBooks().getLast();
		assertTableRowDataIgnoringOrder(table, deleted, remaining);

		selectAndRunContextMenuAction(table, deleted, "Delete");

		awaitItemAbsent(table, deleted);
		assertTableRowDataIgnoringOrder(table, remaining);
		assertBookTitle(table, remaining, "Another Book");
	}

	@Test
	public void removesBookRowThroughTableFormPopup() throws Exception {
		var library = openLibraryView(TABLE_FORM_ID, TestSaveableResourceTableFormView.class);
		var table = viewTableViewer(view);
		var deleted = library.getBooks().getFirst();
		var remaining = library.getBooks().getLast();
		assertTableRowDataIgnoringOrder(table, deleted, remaining);

		selectAndRunContextMenuAction(table, deleted, "Delete");

		awaitItemAbsent(table, deleted);
		assertTableRowDataIgnoringOrder(table, remaining);
		assertBookTitle(table, remaining, "Another Book");
	}

	@Test
	public void refreshesBookRootsAfterCreatingSibling() throws Exception {
		var library = openBookRoots();
		var viewer = viewTreeViewer(view);
		var tree = viewer.getTree();
		var original = List.copyOf(library.getBooks());
		assertEquals(3, tree.getItemCount());
		assertSame(original.getFirst(), tree.getItem(0).getData());

		select(viewer, original.getFirst());
		runContextMenuAction(viewer, "New Sibling", "Book");
		var added = requireSingleCommandResult(requireUndoCommand(stack, CreateChildCommand.class), Book.class);
		awaitItemPresent(viewer, added);
		assertEquals(4, tree.getItemCount());
		assertSame(added, tree.getItem(1).getData());
		assertEquals("Book: null", tree.getItem(1).getText());
	}

	@Test
	public void refreshesBookRootsAfterDeletingBook() throws Exception {
		var library = openBookRoots();
		var viewer = viewTreeViewer(view);
		var tree = viewer.getTree();
		var deleted = library.getBooks().getFirst();
		assertEquals(3, tree.getItemCount());
		assertSame(deleted, tree.getItem(0).getData());

		selectAndRunContextMenuAction(viewer, deleted, "Delete");
		awaitItemAbsent(viewer, deleted);
		assertEquals(2, tree.getItemCount());
		assertSameElementsIgnoringOrder(library.getBooks(),
				Arrays.stream(tree.getItems()).map(Item::getData).toList());
	}

	@Test
	public void displaysEClassColumnsInContributedTree() throws Exception {
		var library = openLibraryView(COLUMNS_ID, TestSaveableTreeViewWithColumns.class);
		var tree = viewTreeViewer(view);
		assertEquals(6, tree.getTree().getColumnCount());
		assertTrue(tree.getTree().getHeaderVisible());
		var root = findUniqueItemByData(tree.getTree().getItems(), library);
		assertCellText(root, "address", "Library's address");

		tree.expandToLevel(library, 1);
		var writer = findUniqueItemByData(root.getItems(), library.getWriters().getFirst());
		assertCellText(writer, "name", "Writer Lorenzo Bettini");
		assertCellText(writer, "address", "writer's address");
	}

	@Test
	public void refusesInvalidSaveAndPersistsCorrectedTreeFormValue() throws Exception {
		file = createProject(LibraryFixtures.PROJECT_NAME).getFile("TestContainer.xmi");
		assertFalse(file.exists());
		var container = (TestContainer) openResource(VIEW_PREFIX, ViewsSaveableTreeFormView.class)
				.getContents().getFirst();
		var tree = viewTreeViewer(view);
		var root = findUniqueItemByData(tree.getTree().getItems(), container);
		assertEquals("Test Container", root.getText());
		assertTrue(container.getObjectsForValidation().isEmpty());

		select(tree, container);
		runContextMenuAction(tree, "New Child", "Objects For Validation Class For Validation");
		assertEquals(1, container.getObjectsForValidation().size());
		var child = container.getObjectsForValidation().getFirst();
		awaitTreeChildPresent(tree, container, child);
		assertEquals("Class For Validation", findUniqueItemByData(root.getItems(), child).getText());
		assertTrue(view.isDirty());

		var monitor = new NullProgressMonitor();
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> view.doSave(monitor),
				new Expectation("Validation Errors", "Problems encountered during validation", "OK"));
		assertTrue(monitor.isCanceled());
		assertSame(view, findView(VIEW_PREFIX));
		assertFalse(tree.getTree().isDisposed());
		assertTrue(view.isDirty());
		assertTrue(Files.notExists(file.getLocation().toFile().toPath()));

		select(tree, child);
		var detail = requireUniqueDescendant(masterDetail(tree), FormDetailComposite.class, form -> true,
				"validation child detail form");
		var text = requireBoundControl(detail, Text.class, child, CLASS_FOR_VALIDATION__NOT_EMPTY);
		assertTrue(text.getEditable() && text.isEnabled());
		text.setText("Corrected valid value");
		assertEquals("Corrected valid value", child.getNotEmpty());
		saveView();
		var saved = (TestContainer) reloadPersistedModel(file).getContents().getFirst();
		assertEquals(List.of("Corrected valid value"),
				saved.getObjectsForValidation().stream().map(childObject -> childObject.getNotEmpty()).toList());
	}

	@After
	public void undoUnsavedFixtureEdits() {
		if (stack != null && stack.getMostRecentCommand() != null) {
			while (stack.isSaveNeeded() && stack.canUndo()) {
				stack.undo();
			}
			assertFalse("Undo should leave the test-owned view clean", view.isDirty());
			awaitQueuedSaveableViewCallbacks("queued cleanup for " + file.getFullPath(), TIMEOUT_MILLIS);
		}
	}

	private Library openLibraryView(String id, Class<? extends AbstractSaveableViewerView> type) throws Exception {
		file = importLibraryModel();
		var resource = openResource(id, type);
		assertLoadedFixtureResource(resource);
		return (Library) resource.getContents().getFirst();
	}

	private Library openBookRoots() throws Exception {
		file = createProject(LibraryFixtures.PROJECT_NAME).getFile("My2.extlibrary");
		assertFalse(file.exists());
		return (Library) openResource(BOOK_ROOTS_ID, TestSaveableTreeView2.class).getContents().getFirst();
	}

	private Resource openResource(String id, Class<? extends AbstractSaveableViewerView> type) throws PartInitException {
		assertNull("The test requires its own view " + id, getActivePage().findViewReference(id));
		view = openView(id, type);
		activatePart(view);
		var viewer = viewViewer(view, StructuredViewer.class);
		var resource = requireResourceViewerInput(viewer, platformResourceURI(file),
				view.getEditingDomain().getResourceSet());
		assertEquals(1, resource.getContents().size());
		stack = (BasicCommandStack) view.getEditingDomain().getCommandStack();
		assertFalse(view.isDirty());
		return resource;
	}

	private static void assertOriginalBookTitles(TableViewer table, Book first, Book second) {
		assertBookTitle(table, first, "Lorenzo's Book");
		assertBookTitle(table, second, "Another Book");
	}

	private Composite masterDetail(TreeViewer tree) {
		for (Composite parent = tree.getTree().getParent(); parent != null; parent = parent.getParent()) {
			if (parent instanceof TreeFormComposite) {
				return parent;
			}
		}
		throw new AssertionError("The validation tree has no tree-form composite");
	}

	private void saveView() {
		assertTrue(view.isDirty());
		var monitor = new NullProgressMonitor();
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> view.doSave(monitor));
		assertFalse(monitor.isCanceled());
		assertFalse(view.isDirty());
		assertFalse(stack.isSaveNeeded());
	}
}
