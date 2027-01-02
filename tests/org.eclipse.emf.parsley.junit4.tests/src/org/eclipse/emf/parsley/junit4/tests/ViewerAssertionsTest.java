/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.expandTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.doubleClick;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertLabelSnapshot;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertProperty;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsInOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelection;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableLabels;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableRowDataIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTreeLabels;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.displayedElements;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetColumnIndex;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetPropertyItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementDisplayed;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementNotDisplayed;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitProperty;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitItemPresent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitSingleSelection;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildPresent;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyShellBasedTest;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeColumn;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swt.widgets.Widget;
import org.junit.ComparisonFailure;
import org.junit.Test;

/**
 * Exercises the common viewer assertions with standalone SWT and JFace.
 *
 * @author Lorenzo Bettini
 */
public class ViewerAssertionsTest extends AbstractEmfParsleyShellBasedTest {

	@Test
	public void expandsTreeOnceAndChecksPropertyRows() {
		syncExecVoid(() -> {
			var tree = new Tree(getShell(), SWT.NONE);
			new TreeColumn(tree, SWT.NONE);
			new TreeColumn(tree, SWT.NONE);
			var item = new TreeItem(tree, SWT.NONE);
			item.setText(new String[] { "Name", "Value" });
			var expansions = new AtomicInteger();
			tree.addListener(SWT.Expand, event -> {
				assertSame(item, event.item);
				expansions.incrementAndGet();
				new TreeItem(item, SWT.NONE);
			});
			expandTreeItem(item);
			expandTreeItem(item);
			assertEquals(1, expansions.get());
			assertProperty(tree, "Name", "Value");
			assertThrows(AssertionError.class, () ->
				assertProperty(tree, "Name", "Other"));
			assertThrows(AssertionError.class, () ->
				assertProperty(tree, "Missing", "Value"));
			new TreeItem(tree, SWT.NONE).setText("Name");
			assertThrows(AssertionError.class, () ->
				assertProperty(tree, "Name", "Value"));
		});
	}

	@Test
	public void waitsForQueuedPropertyValue() {
		syncExecVoid(() -> {
			var tree = new Tree(getShell(), SWT.NONE);
			new TreeColumn(tree, SWT.NONE);
			new TreeColumn(tree, SWT.NONE);
			var row = new TreeItem(tree, SWT.NONE);
			row.setText(new String[] { "Name", "Old" });
			getDisplay().asyncExec(() -> row.setText(1, "New"));

			awaitProperty(tree, "Name", "New");

			assertSame(row, assertAndGetPropertyItem(tree, "Name"));
		});
	}

	@Test
	public void selectsTreeItemWithOneSelectionEvent() {
		syncExecVoid(() -> {
			var tree = new Tree(getShell(), SWT.MULTI);
			var first = new TreeItem(tree, SWT.NONE);
			var second = new TreeItem(tree, SWT.NONE);
			tree.setSelection(first);
			var events = new ArrayList<Widget>();
			tree.addListener(SWT.Selection, event -> events.add(event.item));

			selectTreeItem(second);

			assertArrayEquals(new TreeItem[] { second }, tree.getSelection());
			assertEquals(List.of(second), events);
			first.dispose();
			assertThrows(AssertionError.class, () -> selectTreeItem(first));
		});
	}

	@Test
	public void deliversOneDoubleClickWithoutChangingSelection() {
		syncExecVoid(() -> {
			var tree = new Tree(getShell(), SWT.NONE);
			var selected = new TreeItem(tree, SWT.NONE);
			tree.setSelection(selected);
			var buttons = new ArrayList<Integer>();
			tree.addListener(SWT.MouseDoubleClick, event -> buttons.add(event.button));

			doubleClick(tree);

			assertEquals(List.of(1), buttons);
			assertArrayEquals(new TreeItem[] { selected }, tree.getSelection());
			tree.dispose();
			assertThrows(AssertionError.class, () -> doubleClick(tree));
		});
	}

	@Test
	public void waitsForQueuedTableRowsByIdentity() {
		syncExecVoid(() -> {
			var viewer = new TableViewer(getShell());
			var table = viewer.getTable();
			var expected = new String("book");
			new TableItem(table, SWT.NONE).setData(new String("book"));
			getDisplay().asyncExec(() -> new TableItem(table, SWT.NONE).setData(expected));

			awaitItemPresent(viewer, expected);
			var added = assertAndGetUniqueItemByData(table.getItems(), expected);
			getDisplay().asyncExec(added::dispose);
			awaitItemAbsent(viewer, expected);

			assertEquals(1, table.getItemCount());
		});
	}

	@Test
	public void waitsForQueuedTreeChildrenUnderAnExpandedRoot() {
		syncExecVoid(() -> {
			var viewer = new TreeViewer(getShell());
			var parent = new Object();
			var child = new Object();
			var tree = viewer.getTree();
			var root = new TreeItem(tree, SWT.NONE);
			root.setData(parent);
			var item = new TreeItem(root, SWT.NONE);
			item.setData(child);
			root.setExpanded(true);
			awaitTreeChildPresent(viewer, parent, child);

			// A temporary loss of the root does not establish that its child was removed.
			root.dispose();
			getDisplay().asyncExec(() -> {
				var replacement = new TreeItem(tree, SWT.NONE);
				replacement.setData(parent);
				new TreeItem(replacement, SWT.NONE).setData(new Object());
				replacement.setExpanded(true);
			});
			awaitTreeChildAbsent(viewer, parent, child);

			assertTrue(tree.getItem(0).getExpanded());
		});
	}

	@Test
	public void waitsForQueuedNestedTreeItemsByIdentity() {
		syncExecVoid(() -> {
			var viewer = new TreeViewer(getShell());
			var root = new TreeItem(viewer.getTree(), SWT.NONE);
			root.setData(new Object());
			var expected = new String("child");
			new TreeItem(root, SWT.NONE).setData(new String("child"));
			getDisplay().asyncExec(() -> new TreeItem(root, SWT.NONE).setData(expected));

			awaitElementDisplayed(viewer, expected);
			var added = assertAndGetUniqueItemByData(root.getItems(), expected);
			getDisplay().asyncExec(added::dispose);
			awaitElementNotDisplayed(viewer, expected);

			assertEquals(1, root.getItemCount());
		});
	}

	@Test
	public void waitsForQueuedSingleSelection() {
		syncExecVoid(() -> {
			var viewer = new TableViewer(getShell());
			viewer.setContentProvider(ArrayContentProvider.getInstance());
			var first = new Object();
			var second = new Object();
			viewer.setInput(List.of(first, second));
			viewer.setSelection(new StructuredSelection(first));
			getDisplay().asyncExec(() -> viewer.setSelection(new StructuredSelection(second)));

			awaitSingleSelection(viewer, second);

			assertSame(second, viewer.getStructuredSelection().getFirstElement());
		});
	}

	@Test
	public void waitsForQueuedCellTextOfRecreatedRow() {
		syncExecVoid(() -> {
			var viewer = new TableViewer(getShell());
			var table = viewer.getTable();
			new TableColumn(table, SWT.NONE).setText("name");
			new TableColumn(table, SWT.NONE).setText("title");
			var element = new Object();
			var row = new TableItem(table, SWT.NONE);
			row.setData(element);
			row.setText(new String[] { "name", "old" });
			getDisplay().asyncExec(() -> {
				row.dispose();
				var replacement = new TableItem(table, SWT.NONE);
				replacement.setData(element);
				replacement.setText(new String[] { "name", "new" });
			});

			awaitCellText(viewer, element, "title", "new");

			assertCellText(assertAndGetUniqueItemByData(table.getItems(), element), "title", "new");
		});
	}

	@Test
	public void waitsForQueuedTextOfRecreatedNestedTreeItem() {
		syncExecVoid(() -> {
			var viewer = new TreeViewer(getShell());
			var root = new TreeItem(viewer.getTree(), SWT.NONE);
			root.setData(new Object());
			var element = new Object();
			var child = new TreeItem(root, SWT.NONE);
			child.setData(element);
			child.setText("old");
			getDisplay().asyncExec(() -> {
				child.dispose();
				var replacement = new TreeItem(root, SWT.NONE);
				replacement.setData(element);
				replacement.setText("new");
			});

			awaitElementText(viewer, element, "new");

			assertEquals("new", assertAndGetUniqueItemByData(root.getItems(), element).getText());
		});
	}

	@Test
	public void singleSelectionRequiresStructuredSelectionOfOneIdenticalObject() {
		var expected = new String("book");
		var equal = new String("book");
		assertSingleSelection("viewer", expected, new StructuredSelection(expected));
		for (ISelection selection : List.of((ISelection) () -> false, StructuredSelection.EMPTY,
				new StructuredSelection(List.of(expected, equal)), new StructuredSelection(equal))) {
			var failure = assertThrows(AssertionError.class,
					() -> assertSingleSelection("viewer", expected, selection));
			assertTrue(failure.getMessage(), failure.getMessage().contains("viewer selection"));
		}
	}

	@Test
	public void comparesIdentityCountsRegardlessOfOrder() {
		var first = new String("book");
		var second = new String("book");
		var expected = List.of(first, second, first);
		assertSameElementsIgnoringOrder(expected, List.of(first, first, second));
		var differentCounts = List.of(second, first, second);
		var wrongCounts = assertThrows(AssertionError.class,
				() -> assertSameElementsIgnoringOrder(expected, differentCounts));
		assertTrue(wrongCounts.getMessage(), wrongCounts.getMessage().contains("Occurrences of book"));
		var firstOnly = List.of(first);
		var secondOnly = List.of(second);
		assertThrows(AssertionError.class, () -> assertSameElementsIgnoringOrder(firstOnly, secondOnly));

		var extraOccurrence = List.of(first, first, second, second);
		assertThrows(AssertionError.class, () -> assertSameElementsIgnoringOrder(expected, extraOccurrence));
	}

	@Test
	public void comparesTableRowDataByIdentityRegardlessOfOrder() {
		syncExecVoid(() -> {
			var viewer = new TableViewer(getShell());
			var table = viewer.getTable();
			var first = new String("row");
			var second = new String("row");
			new TableItem(table, SWT.NONE).setData(first);
			new TableItem(table, SWT.NONE).setData(second);
			new TableItem(table, SWT.NONE).setData(first);

			assertTableRowDataIgnoringOrder(viewer, second, first, first);
			assertThrows(AssertionError.class, () -> assertTableRowDataIgnoringOrder(viewer, second, second, first));
			var snapshot = displayedElements(viewer);
			table.removeAll();
			assertSameElementsInOrder(List.of(first, second, first), snapshot);
			assertTrue(displayedElements(viewer).isEmpty());
		});
	}

	@Test
	public void snapshotsOnlyTopLevelTreeItemDataInOrder() {
		syncExecVoid(() -> {
			var viewer = new TreeViewer(getShell());
			var tree = viewer.getTree();
			var first = new String("root");
			var second = new String("root");
			var root = new TreeItem(tree, SWT.NONE);
			root.setData(first);
			new TreeItem(root, SWT.NONE).setData("child");
			root.setExpanded(true);
			new TreeItem(tree, SWT.NONE).setData(second);
			new TreeItem(tree, SWT.NONE).setData(first);
			new TreeItem(tree, SWT.NONE);

			var snapshot = displayedElements(viewer);
			assertSameElementsInOrder(Arrays.asList(first, second, first, null), snapshot);
			assertThrows(UnsupportedOperationException.class, () -> snapshot.add(first));
		});
	}

	@Test
	public void orderedIdentityComparisonRejectsReorderedOrMissingOccurrences() {
		var first = new String("row");
		var second = new String("row");
		var expected = List.of(first, second, first);
		var reordered = List.of(second, first, first);
		var missingOccurrence = List.of(first, second);
		assertThrows(AssertionError.class, () -> assertSameElementsInOrder(expected, reordered));
		assertThrows(AssertionError.class, () -> assertSameElementsInOrder(expected, missingOccurrence));
	}

	@Test
	public void findsUniqueExactHeaderByCreationIndex() {
		syncExecVoid(() -> {
			var table = new Table(getShell(), SWT.NONE);
			var title = new TableColumn(table, SWT.NONE);
			title.setText("title");
			new TableColumn(table, SWT.NONE).setText("author");
			table.setColumnOrder(new int[] { 1, 0 });
			var headers = columnHeaders(table);
			assertEquals(List.of("title", "author"), headers);
			assertThrows(UnsupportedOperationException.class, () -> headers.set(0, "other"));
			assertEquals(1, assertAndGetColumnIndex(table, "author"));
			var missing = assertThrows(AssertionError.class, () -> assertAndGetColumnIndex(table, "Author"));
			assertTrue(missing.getMessage(), missing.getMessage().contains("No column 'Author' in [title, author]"));
			new TableColumn(table, SWT.NONE).setText("author");
			var ambiguous = assertThrows(AssertionError.class, () -> assertAndGetColumnIndex(table, "author"));
			assertTrue(ambiguous.getMessage(), ambiguous.getMessage().contains("More than one column 'author'"));
			title.setText("renamed");
			assertEquals(List.of("renamed", "author", "author"), columnHeaders(table));
			assertEquals(List.of("title", "author"), headers);
		});
	}

	@Test
	public void findsUniqueItemByIdentityOnlyAmongSuppliedItems() {
		syncExecVoid(() -> {
			var tree = new Tree(getShell(), SWT.NONE);
			var root = new TreeItem(tree, SWT.NONE);
			var equal = new TreeItem(tree, SWT.NONE);
			var expected = new String("book");
			root.setData(expected);
			equal.setData(new String("book"));
			assertSame(root, assertAndGetUniqueItemByData(tree.getItems(), expected));

			var child = new TreeItem(root, SWT.NONE);
			child.setData("chapter");
			var rootItems = tree.getItems();
			var missing = assertThrows(AssertionError.class, () -> assertAndGetUniqueItemByData(rootItems, "chapter"));
			assertTrue(missing.getMessage(), missing.getMessage().contains("No item shows chapter"));
			assertSame(child, assertAndGetUniqueItemByData(root.getItems(), "chapter"));

			equal.setData(expected);
			var ambiguous = assertThrows(AssertionError.class, () -> assertAndGetUniqueItemByData(rootItems, expected));
			assertTrue(ambiguous.getMessage(), ambiguous.getMessage().contains("More than one item shows book"));
		});
	}
	@Test
	public void tableSnapshotUsesFirstColumnAndRowOrder() {
		syncExecVoid(() -> {
			var viewer = new TableViewer(getShell(), SWT.NONE);
			var table = viewer.getTable();
			new TableColumn(table, SWT.NONE);
			new TableColumn(table, SWT.NONE);
			var first = new TableItem(table, SWT.NONE);
			first.setText(new String[] { "first", "other" });
			var second = new TableItem(table, SWT.NONE);
			second.setText(new String[] { "second", "also other" });
			table.setColumnOrder(new int[] { 1, 0 });

			var items = table.getItems();
			assertEquals("first\nsecond\n", tableItemsRepresentation(items));
			assertTableLabels(items, "first\nsecond");
			var failure = assertThrows(ComparisonFailure.class, () -> assertTableLabels(items, "second\nfirst"));
			assertEquals("second\nfirst", failure.getExpected());
			assertEquals("first\nsecond", failure.getActual());
		});
	}

	@Test
	public void treeSnapshotUsesMaterializedPreorder() {
		syncExecVoid(() -> {
			var viewer = new TreeViewer(getShell(), SWT.NONE);
			var tree = viewer.getTree();
			new TreeColumn(tree, SWT.NONE);
			new TreeColumn(tree, SWT.NONE);
			var root = new TreeItem(tree, SWT.NONE);
			root.setText(new String[] { "root", "other" });
			var first = new TreeItem(root, SWT.NONE);
			first.setText("first");
			new TreeItem(first, SWT.NONE).setText("grandchild");
			new TreeItem(root, SWT.NONE).setText("second");
			var leaf = new TreeItem(tree, SWT.NONE);
			leaf.setText("leaf");
			root.setExpanded(false);

			var expected = "root\n  first\n    grandchild\n  second\nleaf";
			assertEquals(expected + "\n", treeItemsRepresentation(tree.getItems()));
			assertTreeLabels(tree.getItems(), expected);
			assertFalse(root.getExpanded());
			assertEquals(2, root.getItemCount());
			assertEquals(1, first.getItemCount());
			assertEquals(0, leaf.getItemCount());
		});
	}

	@Test
	public void emptySnapshotsAndNormalizationPreserveComparisonBehavior() {
		syncExecVoid(() -> {
			var table = new TableViewer(getShell(), SWT.NONE);
			var tree = new TreeViewer(getShell(), SWT.NONE);
			var rows = table.getTable().getItems();
			var roots = tree.getTree().getItems();
			assertEquals("", tableItemsRepresentation(rows));
			assertEquals("", treeItemsRepresentation(roots));
			assertTableLabels(rows, " \r\n ");
			assertTreeLabels(roots, " \r\n ");

			var expected = new StringBuilder(" root\r\n  child \r\n");
			var calls = new AtomicInteger();
			assertLabelSnapshot(expected, () -> {
				calls.incrementAndGet();
				expected.setLength(0);
				return "\nroot\r\n  child\r\n";
			});
			assertEquals(1, calls.get());

			var failure = assertThrows(ComparisonFailure.class,
					() -> assertLabelSnapshot("root\r\n child", () -> " root\r\n  child\r\n "));
			assertEquals("root\n child", failure.getExpected());
			assertEquals("root\n  child", failure.getActual());
		});
	}

	@Test
	public void treeHeadersUseCreationOrderAndRequireUniqueExactMatches() {
		syncExecVoid(() -> {
			var tree = new Tree(getShell(), SWT.NONE);
			new TreeColumn(tree, SWT.NONE);
			var value = new TreeColumn(tree, SWT.NONE);
			value.setText("value");
			tree.setColumnOrder(new int[] { 1, 0 });

			var headers = columnHeaders(tree);
			assertEquals(List.of("", "value"), headers);
			assertEquals(1, assertAndGetColumnIndex(tree, "value"));
			assertThrows(UnsupportedOperationException.class, () -> headers.add("other"));
			var missing = assertThrows(AssertionError.class, () -> assertAndGetColumnIndex(tree, "Value"));
			assertTrue(missing.getMessage(), missing.getMessage().contains("No column 'Value'"));
			new TreeColumn(tree, SWT.NONE).setText("value");
			var ambiguous = assertThrows(AssertionError.class, () -> assertAndGetColumnIndex(tree, "value"));
			assertTrue(ambiguous.getMessage(), ambiguous.getMessage().contains("More than one column 'value'"));
			value.setText("renamed");
			assertEquals(List.of("", "renamed", "value"), columnHeaders(tree));
			assertEquals(List.of("", "value"), headers);
		});
	}

	@Test
	public void tableCellsAreCheckedByCreationIndexAndHeader() {
		syncExecVoid(() -> {
			var table = new Table(getShell(), SWT.NONE);
			new TableColumn(table, SWT.NONE).setText("title");
			new TableColumn(table, SWT.NONE).setText("author");
			var equal = new TableItem(table, SWT.NONE);
			equal.setData(new String("book"));
			equal.setText(new String[] { "other title", "other author" });
			var row = new TableItem(table, SWT.NONE);
			var book = new String("book");
			row.setData(book);
			row.setText(new String[] { "title text", " author text " });
			table.setColumnOrder(new int[] { 1, 0 });

			var found = assertAndGetUniqueItemByData(table.getItems(), book);
			assertSame(row, found);
			assertCellText(found, 0, "title text");
			assertCellText(found, "author", " author text ");
			var mismatch = assertThrows(ComparisonFailure.class, () -> assertCellText(found, "author", "author text"));
			assertTrue(mismatch.getMessage(), mismatch.getMessage().contains("column 1 ('author')"));
			assertEquals(" author text ", mismatch.getActual());
			var missing = assertThrows(AssertionError.class, () -> assertCellText(found, "missing", ""));
			assertTrue(missing.getMessage(), missing.getMessage().contains("No column 'missing'"));
			new TableColumn(table, SWT.NONE).setText("author");
			var ambiguous = assertThrows(AssertionError.class, () -> assertCellText(found, "author", ""));
			assertTrue(ambiguous.getMessage(), ambiguous.getMessage().contains("More than one column 'author'"));

			var columnless = new Table(getShell(), SWT.NONE);
			var item = new TableItem(columnless, SWT.NONE);
			item.setText("implicit");
			assertTrue(columnHeaders(columnless).isEmpty());
			assertCellText(item, 0, "implicit");
			assertInvalidImplicitIndex(1, () -> assertCellText(item, 1, ""));
			assertInvalidImplicitIndex(-1, () -> assertCellText(item, -1, ""));
		});
	}

	@Test
	public void treeCellsAreCheckedByCreationIndexAndHeader() {
		syncExecVoid(() -> {
			var tree = new Tree(getShell(), SWT.NONE);
			new TreeColumn(tree, SWT.NONE).setText("name");
			new TreeColumn(tree, SWT.NONE).setText("value");
			var root = new TreeItem(tree, SWT.NONE);
			var child = new TreeItem(root, SWT.NONE);
			child.setText(new String[] { "child", "value text" });
			tree.setColumnOrder(new int[] { 1, 0 });

			assertCellText(child, 1, "value text");
			assertCellText(child, "value", "value text");
			var mismatch = assertThrows(ComparisonFailure.class, () -> assertCellText(child, 1, "Value text"));
			assertTrue(mismatch.getMessage(), mismatch.getMessage().contains("column 1"));
			assertEquals("value text", mismatch.getActual());

			var columnless = new Tree(getShell(), SWT.NONE);
			var item = new TreeItem(columnless, SWT.NONE);
			item.setText("implicit");
			assertTrue(columnHeaders(columnless).isEmpty());
			assertCellText(item, 0, "implicit");
			assertInvalidImplicitIndex(1, () -> assertCellText(item, 1, ""));
			assertInvalidImplicitIndex(-1, () -> assertCellText(item, -1, ""));
		});
	}

	private static void assertInvalidImplicitIndex(int index, Runnable assertion) {
		var failure = assertThrows(AssertionError.class, assertion::run);
		assertTrue(failure.getMessage(), failure.getMessage().contains("Invalid column index " + index));
		assertTrue(failure.getMessage(), failure.getMessage().contains("0 explicit columns"));
	}

	@Test
	public void legacyViewerAssertionsHonorRepresentationOverrides() {
		syncExecVoid(() -> {
			var table = new TableViewer(getShell(), SWT.NONE);
			var row = new TableItem(table.getTable(), SWT.NONE);
			row.setText("row");
			var tree = new TreeViewer(getShell(), SWT.NONE);
			new TreeItem(tree.getTree(), SWT.NONE).setText("excluded");
			var root = new TreeItem(tree.getTree(), SWT.NONE);
			root.setText("root");
			new TreeItem(root, SWT.NONE).setText("child");
			class CustomizedAssertions extends AbstractEmfParsleyShellBasedTest {
				void check() {
					assertTable(table, "overridden row");
					assertAllLabels(tree, "root\n    child\n  custom");
				}

				@Override
				protected String tableItemsRepresentation(TableItem[] items) {
					assertEquals(1, items.length);
					assertSame(row, items[0]);
					return "overridden " + super.tableItemsRepresentation(items);
				}

				@Override
				protected TreeItem[] getTreeItems(TreeViewer viewer) {
					assertSame(tree, viewer);
					return new TreeItem[] { root };
				}

				@Override
				protected String treeItemsRepresentation(TreeItem[] items) {
					assertEquals(1, items.length);
					assertSame(root, items[0]);
					return super.treeItemsRepresentation(items) + "  custom\r\n";
				}
			}
			var originalIndent = TAB_INDENT;
			try {
				TAB_INDENT = 4;
				new CustomizedAssertions().check();
			} finally {
				TAB_INDENT = originalIndent;
			}
		});
	}

	@Test
	public void checksActualTreeSelection() {
		var tree = new Tree(getShell(), SWT.MULTI);
		var first = new TreeItem(tree, SWT.NONE);
		var second = new TreeItem(tree, SWT.NONE);
		first.setData("same");
		second.setData("same");
		assertTrue(assertThrows(AssertionError.class,
				() -> assertSingleSelectedItem("tree", tree, first)).getMessage().contains("item count"));
		tree.setSelection(first);
		assertSingleSelectedItem("tree", tree, first);
		assertTrue(assertThrows(AssertionError.class,
				() -> assertSingleSelectedItem("tree", tree, second)).getMessage().contains("tree selected item"));
		tree.setSelection(new TreeItem[] { first, second });
		assertTrue(assertThrows(AssertionError.class,
				() -> assertSingleSelectedItem("tree", tree, first)).getMessage().contains("expected:<1> but was:<2>"));
	}

	@Test
	public void checksActualTableSelection() {
		var table = new Table(getShell(), SWT.MULTI);
		var first = new TableItem(table, SWT.NONE);
		var second = new TableItem(table, SWT.NONE);
		first.setData("same");
		second.setData("same");
		assertTrue(assertThrows(AssertionError.class,
				() -> assertSingleSelectedItem("table", table, first)).getMessage().contains("item count"));
		table.setSelection(first);
		assertSingleSelectedItem("table", table, first);
		assertTrue(assertThrows(AssertionError.class,
				() -> assertSingleSelectedItem("table", table, second)).getMessage().contains("table selected item"));
		table.setSelection(new TableItem[] { first, second });
		assertTrue(assertThrows(AssertionError.class,
				() -> assertSingleSelectedItem("table", table, first)).getMessage().contains("expected:<1> but was:<2>"));
	}
}
