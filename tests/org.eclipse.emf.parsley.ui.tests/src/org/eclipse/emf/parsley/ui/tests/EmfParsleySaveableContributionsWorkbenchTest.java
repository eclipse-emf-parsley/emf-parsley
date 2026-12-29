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
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogs;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_VALIDATION__NOT_EMPTY;
import static org.eclipse.emf.parsley.ui.tests.EmfParsleySaveableViewWorkbenchTest.populatedMenu;
import static org.eclipse.emf.parsley.ui.tests.EmfParsleySaveableViewWorkbenchTest.uniqueMenuAction;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.ui.action.CreateChildAction;
import org.eclipse.emf.edit.ui.action.CreateSiblingAction;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.TreeFormComposite;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.BookOnTape;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.Writer;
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
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseListener;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.Text;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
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
	private static final List<String> BOOK_TITLES = List.of("Lorenzo's Book", "Another Book");

	private IFile file;
	private AbstractSaveableViewerView view;
	private StructuredViewer viewer;
	private BasicCommandStack stack;

	@Test
	public void savesNewChildFromTreeForm() throws Exception {
		var library = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class);
		var tree = viewTreeViewer(view);
		selectForAction(library);
		var action = populatedMenu(tree, menu -> {
			var labels = Arrays.stream(menu.getItems())
					.filter(ActionContributionItem.class::isInstance)
					.map(ActionContributionItem.class::cast)
					.map(item -> item.getAction().getText().replace("&", ""))
					.toList();
			for (var label : List.of("Undo", "Redo", "Validate", "Copy", "Cut", "Paste", "Delete")) {
				assertTrue("Missing popup action " + label + " in " + labels,
						labels.stream().anyMatch(text -> text.equals(label) || text.startsWith(label + " ")));
			}
			return creationAction(menu, "New Child",
					candidate -> candidate instanceof CreateChildAction && "Book On Tape".equals(candidate.getText()));
		});
		runAction(action);

		var added = createdObject(BookOnTape.class);
		assertSame(library, added.eContainer());
		var root = findUniqueItemByData(tree.getTree().getItems(), library);
		assertEquals("Library My Library", root.getText());
		awaitItem("New Book On Tape in the tree-form", () -> root.getItems(), added, true);
		assertEquals("Book On Tape", findUniqueItemByData(root.getItems(), added).getText());
		saveView();
		var saved = (Library) reload().getContents().getFirst();
		assertEquals(1, saved.getStock().stream().filter(BookOnTape.class::isInstance).count());
		assertEquals(BOOK_TITLES, bookTitles(saved));
	}

	@Test
	public void savesWriterDeletionFromTreeForm() throws Exception {
		var library = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class);
		var writer = library.getWriters().getFirst();
		var root = deleteWriter(library, writer);

		assertTrue(library.getWriters().isEmpty());
		awaitItem("Writer removed from the tree-form", () -> root.getItems(), writer, false);
		saveView();
		var saved = (Library) reload().getContents().getFirst();
		assertTrue(saved.getWriters().isEmpty());
		assertTrue(saved.getBooks().stream().allMatch(book -> book.getAuthor() == null));
	}

	@Test
	public void restoresWriterThroughWorkbenchUndoInTreeForm() throws Exception {
		var library = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class);
		var writer = library.getWriters().getFirst();
		var root = deleteWriter(library, writer);
		awaitItem("Writer removed before Undo", () -> root.getItems(), writer, false);

		var window = getWorkbenchWindow();
		var undoId = ActionFactory.UNDO.getCommandId();
		var undo = window.getService(ICommandService.class).getCommand(undoId);
		inFormRealm(() -> {
			waitUntil("Undo enabled for the active tree-form", TIMEOUT_MILLIS, undo::isEnabled);
			try {
				window.getService(IHandlerService.class).executeCommand(undoId, null);
			} catch (Exception e) {
				throw new AssertionError("Could not undo Writer deletion in " + TREE_FORM_ID, e);
			}
		});
		assertSame(writer, library.getWriters().getFirst());
		assertFalse(view.isDirty());
		awaitItem("Writer restored by Undo", () -> root.getItems(), writer, true);
		assertEquals("Writer Lorenzo Bettini", findUniqueItemByData(root.getItems(), writer).getText());
		view.doSave(new NullProgressMonitor());
		assertFalse(view.isDirty());
		var saved = (Library) reload().getContents().getFirst();
		assertEquals("Lorenzo Bettini", saved.getWriters().getFirst().getName());
		assertSame(saved.getWriters().getFirst(), saved.getBooks().getFirst().getAuthor());
	}

	@Test
	public void savesNewSiblingFromTable() throws Exception {
		var library = openLibraryView(TABLE_ID, TestSaveableResourceTableView.class);
		var table = viewTableViewer(view);
		assertTrue(table.getTable().getTypedListeners(SWT.MouseDoubleClick, MouseListener.class)
				.anyMatch(OpenDialogMouseAdapter.class::isInstance));
		addBookToTable(library, table);
	}

	@Test
	public void savesNewSiblingFromTableForm() throws Exception {
		var library = openLibraryView(TABLE_FORM_ID, TestSaveableResourceTableFormView.class);
		addBookToTable(library, viewTableViewer(view));
	}

	@Test
	public void savesBookDeletionFromTable() throws Exception {
		var library = openLibraryView(TABLE_ID, TestSaveableResourceTableView.class);
		deleteBookFromTable(library, viewTableViewer(view));
	}

	@Test
	public void savesBookDeletionFromTableForm() throws Exception {
		var library = openLibraryView(TABLE_FORM_ID, TestSaveableResourceTableFormView.class);
		deleteBookFromTable(library, viewTableViewer(view));
	}

	@Test
	public void refreshesBookRootsAfterCreatingSibling() throws Exception {
		var library = openBookRoots();
		var tree = viewTreeViewer(view).getTree();
		var original = List.copyOf(library.getBooks());
		assertEquals(3, tree.getItemCount());
		assertSame(original.getFirst(), tree.getItem(0).getData());

		createBookSibling(original.getFirst());
		var added = createdObject(Book.class);
		awaitItem("New Book root", tree::getItems, added, true);
		assertEquals(4, tree.getItemCount());
		assertSame(added, tree.getItem(1).getData());
		assertEquals("Book: null", tree.getItem(1).getText());
	}

	@Test
	public void refreshesBookRootsAfterDeletingBook() throws Exception {
		var library = openBookRoots();
		var tree = viewTreeViewer(view).getTree();
		var deleted = library.getBooks().getFirst();
		assertEquals(3, tree.getItemCount());
		assertSame(deleted, tree.getItem(0).getData());

		delete(deleted);
		assertFalse(library.getBooks().contains(deleted));
		awaitItem("Deleted Book removed from the roots", tree::getItems, deleted, false);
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

		selectForAction(container);
		runAction(populatedMenu(viewer, menu -> creationAction(menu, "New Child",
				action -> action instanceof CreateChildAction
						&& "Objects For Validation Class For Validation".equals(action.getText()))));
		assertEquals(1, container.getObjectsForValidation().size());
		var child = container.getObjectsForValidation().getFirst();
		awaitItem("Validation child in the tree-form", root::getItems, child, true);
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

		inFormRealm(() -> {
			select(tree, child);
			var detail = requireUniqueDescendant(masterDetail(tree), FormDetailComposite.class, form -> true,
					"validation child detail form");
			var text = requireBoundControl(detail, Text.class, child, CLASS_FOR_VALIDATION__NOT_EMPTY);
			assertTrue(text.getEditable() && text.isEnabled());
			text.setText("Corrected valid value");
			assertEquals("Corrected valid value", child.getNotEmpty());
		});
		saveView();
		var saved = (TestContainer) reload().getContents().getFirst();
		assertEquals(List.of("Corrected valid value"),
				saved.getObjectsForValidation().stream().map(childObject -> childObject.getNotEmpty()).toList());
	}

	@After
	public void undoUnsavedFixtureEdits() {
		if (stack != null && view.isDirty()) {
			inFormRealm(() -> {
				while (stack.isSaveNeeded() && stack.canUndo()) {
					stack.undo();
				}
				assertFalse("Undo should leave the test-owned view clean", view.isDirty());
			});
		}
	}

	private Library openLibraryView(String id, Class<? extends AbstractSaveableViewerView> type) throws Exception {
		file = importLibraryModel();
		return (Library) openResource(id, type).getContents().getFirst();
	}

	private Library openBookRoots() throws Exception {
		file = createProject(LibraryFixtures.PROJECT_NAME).getFile("My2.extlibrary");
		assertFalse(file.exists());
		return (Library) openResource(BOOK_ROOTS_ID, TestSaveableTreeView2.class).getContents().getFirst();
	}

	private Resource openResource(String id, Class<? extends AbstractSaveableViewerView> type) {
		assertNull("The test requires its own view " + id, getActivePage().findViewReference(id));
		inFormRealm(() -> {
			try {
				view = openView(id, type);
			} catch (PartInitException e) {
				throw new AssertionError("Could not open " + id, e);
			}
			activatePart(view);
		});
		viewer = viewViewer(view, StructuredViewer.class);
		assertTrue(viewer.getInput() instanceof Resource);
		var resource = (Resource) viewer.getInput();
		assertEquals(platformResourceURI(file), resource.getURI());
		assertSame(view.getEditingDomain().getResourceSet(), resource.getResourceSet());
		assertEquals(1, resource.getContents().size());
		stack = (BasicCommandStack) view.getEditingDomain().getCommandStack();
		assertFalse(view.isDirty());
		return resource;
	}

	private TreeItem deleteWriter(Library library, Writer writer) {
		var tree = viewTreeViewer(view);
		inFormRealm(() -> tree.expandToLevel(library, 1));
		var root = findUniqueItemByData(tree.getTree().getItems(), library);
		assertEquals("Writer Lorenzo Bettini", findUniqueItemByData(root.getItems(), writer).getText());
		delete(writer);
		return root;
	}

	private void addBookToTable(Library library, TableViewer table) {
		var original = List.copyOf(library.getBooks());
		assertOriginalBookRows(original, table);
		createBookSibling(original.getFirst());
		var added = createdObject(Book.class);
		assertSame(library, added.eContainer());
		awaitItem("Created Book row", table.getTable()::getItems, added, true);
		assertEquals(3, table.getTable().getItemCount());
		saveView();

		var savedTitles = bookTitles((Library) reload().getContents().getFirst());
		assertEquals(3, savedTitles.size());
		assertTrue(savedTitles.containsAll(BOOK_TITLES));
		assertEquals(1, savedTitles.stream().filter(title -> title == null).count());
	}

	private void deleteBookFromTable(Library library, TableViewer table) {
		var original = List.copyOf(library.getBooks());
		assertOriginalBookRows(original, table);
		var deleted = original.getFirst();
		delete(deleted);
		assertEquals(List.of(original.getLast()), library.getBooks());
		awaitItem("Deleted Book row", table.getTable()::getItems, deleted, false);
		assertEquals(1, table.getTable().getItemCount());
		assertCellText(findUniqueItemByData(table.getTable().getItems(), original.getLast()), "title", "Another Book");
		saveView();
		assertEquals(List.of("Another Book"), bookTitles((Library) reload().getContents().getFirst()));
	}

	private static void assertOriginalBookRows(List<Book> books, TableViewer table) {
		assertEquals(2, table.getTable().getItemCount());
		assertEquals(BOOK_TITLES, books.stream().map(Book::getTitle).toList());
		for (var book : books) {
			assertCellText(findUniqueItemByData(table.getTable().getItems(), book), "title", book.getTitle());
		}
	}

	private void createBookSibling(Book original) {
		selectForAction(original);
		runAction(populatedMenu(viewer, menu -> creationAction(menu, "New Sibling",
				action -> action instanceof CreateSiblingAction && "Book".equals(action.getText()))));
	}

	private void delete(EObject target) {
		selectForAction(target);
		var handler = view.getViewSite().getActionBars().getGlobalActionHandler(ActionFactory.DELETE.getId());
		runAction(populatedMenu(viewer, menu -> uniqueMenuAction(menu, action -> action == handler)));
		assertTrue(stack.getUndoCommand() instanceof DeleteCommand);
		assertTrue(view.isDirty());
	}

	private void selectForAction(EObject element) {
		inFormRealm(() -> select(viewer, element));
		assertSame(element, viewer.getStructuredSelection().getFirstElement());
	}

	private static IAction creationAction(MenuManager menu, String submenuText, Predicate<IAction> matches) {
		var submenus = Arrays.stream(menu.getItems()).filter(MenuManager.class::isInstance)
				.map(MenuManager.class::cast).filter(submenu -> submenuText.equals(submenu.getMenuText().replace("&", ""))).toList();
		assertEquals("Expected one " + submenuText + " submenu", 1, submenus.size());
		return uniqueMenuAction(submenus.getFirst(), matches);
	}

	private void runAction(IAction action) {
		assertTrue("Expected enabled action " + action.getText(), action.isEnabled());
		inFormRealm(action::run);
	}

	private <T extends EObject> T createdObject(Class<T> type) {
		var command = stack.getUndoCommand();
		assertTrue(command instanceof CreateChildCommand);
		var created = command.getResult().stream().filter(type::isInstance).map(type::cast).toList();
		assertEquals(1, created.size());
		assertTrue(view.isDirty());
		return created.getFirst();
	}

	private void awaitItem(String description, Supplier<? extends Item[]> items,
			EObject object, boolean present) {
		inFormRealm(() -> waitUntil(description, TIMEOUT_MILLIS,
				() -> Arrays.stream(items.get()).anyMatch(item -> item.getData() == object) == present));
	}

	private Composite masterDetail(TreeViewer tree) {
		for (Composite parent = tree.getTree().getParent(); parent != null; parent = parent.getParent()) {
			if (parent instanceof TreeFormComposite) {
				return parent;
			}
		}
		throw new AssertionError("The validation tree has no tree-form composite");
	}

	private void inFormRealm(Runnable operation) {
		Realm.runWithDefault(DisplayRealm.getRealm(getDisplay()), operation);
	}

	private void saveView() {
		assertTrue(view.isDirty());
		var monitor = new NullProgressMonitor();
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> view.doSave(monitor));
		assertFalse(monitor.isCanceled());
		assertFalse(view.isDirty());
		assertFalse(stack.isSaveNeeded());
	}

	private Resource reload() {
		return new ResourceSetImpl().getResource(platformResourceURI(file), true);
	}

	private static List<String> bookTitles(Library library) {
		return library.getBooks().stream().map(Book::getTitle).toList();
	}
}
