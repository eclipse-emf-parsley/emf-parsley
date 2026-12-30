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

import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.contextMenuActionLabels;
import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findColumnIndex;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementDisplayed;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementNotDisplayed;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitSingleSelection;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.views.AbstractSaveableViewerView;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.Before;
import org.junit.Test;

/**
 * The common contract of each concrete saveable viewer view: the viewer
 * returned by {@code getViewer()} is the part's selection provider and carries
 * its popup and dialog wiring, and popup commands run on the view's own
 * editing domain. Each subclass opens one contributed view of the shared
 * model fixture and adds the behavior specific to its production class.
 *
 * @author Lorenzo Bettini
 */
public abstract class AbstractSaveableViewerViewContractTest<V extends StructuredViewer>
		extends AbstractSaveableViewWorkbenchTest {

	private final String viewId;
	private final Class<? extends AbstractSaveableViewerView> viewType;
	private final Class<V> viewerType;

	AbstractSaveableViewerView view;
	V viewer;
	Library library;
	BasicCommandStack stack;
	IFile file;

	AbstractSaveableViewerViewContractTest(String viewId, Class<? extends AbstractSaveableViewerView> viewType,
			Class<V> viewerType) {
		this.viewId = viewId;
		this.viewType = viewType;
		this.viewerType = viewerType;
	}

	@Before
	public final void openContributedView() throws CoreException {
		var fixture = openLibraryView(viewId, viewType, viewerType);
		view = fixture.view();
		viewer = fixture.viewer();
		library = fixture.model();
		stack = fixture.stack();
		file = fixture.file();
	}

	@Test
	public void publishesMasterSelectionAsPartSelection() {
		var book = library.getBooks().getFirst();

		select(viewer, book);

		assertPartSelection(view, viewer, book);
	}

	@Test
	public void registersDialogMouseAdapterOnMaster() {
		assertOpenDialogMouseAdapterRegistered(viewer);
	}

	@Test
	public void offersStandardEditingActionsInMasterPopup() {
		select(viewer, library.getBooks().getFirst());

		var labels = contextMenuActionLabels(viewer.getControl());

		for (var label : List.of("Undo", "Redo", "Validate", "Copy", "Cut", "Paste", "Delete")) {
			assertTrue("Missing popup action " + label + " in " + labels,
					labels.stream().anyMatch(text -> text.equals(label) || text.startsWith(label + " ")));
		}
	}

	@Test
	public void selectsSiblingCreatedThroughPopup() {
		select(viewer, library.getBooks().getFirst());

		runContextMenuAction(viewer, "New Sibling", "Book");

		var added = requireSingleCommandResult(requireUndoCommand(stack, CreateChildCommand.class), Book.class);
		assertSame(library, added.eContainer());
		awaitSingleSelection(viewer, added);
		assertPartSelection(view, viewer, added);
	}

	@Test
	public void deletesSelectionThroughPopup() {
		var deleted = library.getBooks().getLast();
		var remaining = library.getBooks().getFirst();
		select(viewer, deleted);
		awaitElementDisplayed(viewer, deleted);
		var expected = displayedTexts();
		assertEquals(renderedBook("Another Book"), expected.get(deleted));
		assertEquals(renderedBook("Lorenzo's Book"), expected.get(remaining));
		expected.remove(deleted);

		runContextMenuAction(viewer, "Delete");

		requireUndoCommand(stack, DeleteCommand.class);
		assertFalse(library.getBooks().contains(deleted));
		awaitElementNotDisplayed(viewer, deleted);
		assertEquals(List.copyOf(expected.entrySet()), List.copyOf(displayedTexts().entrySet()));
	}

	/**
	 * Returns the elements of the displayed items in display order, with the
	 * main label of each tree item or the title cell of each table row.
	 */
	private Map<Object, String> displayedTexts() {
		var texts = new LinkedHashMap<Object, String>();
		switch (viewer.getControl()) {
		case Tree tree -> collectExpandedTreeTexts(tree.getItems(), texts);
		case Table table -> {
			int title = findColumnIndex(table, "title");
			for (var row : table.getItems()) {
				texts.put(row.getData(), row.getText(title));
			}
		}
		default -> throw new IllegalStateException("Unexpected viewer control " + viewer.getControl());
		}
		return texts;
	}

	private static void collectExpandedTreeTexts(TreeItem[] items, Map<Object, String> texts) {
		for (var item : items) {
			texts.put(item.getData(), item.getText());
			if (item.getExpanded()) {
				collectExpandedTreeTexts(item.getItems(), texts);
			}
		}
	}

	private String renderedBook(String title) {
		// trees render the contributed label, tables only the title feature
		return viewer instanceof TreeViewer ? "Book: " + title : title;
	}
}
