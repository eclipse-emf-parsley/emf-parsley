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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementDisplayed;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementNotDisplayed;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.views.AbstractOnSelectionViewerView;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.swt.widgets.Item;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Tree;
import org.junit.Before;
import org.junit.Test;

/**
 * The common contract of each concrete selection-driven viewer view: the
 * viewer returned by {@code getViewer()} takes the selection of another part
 * as its input, ignores the part's own selection and is the part's selection
 * provider; its popup and content provider work on the editing domain of the
 * displayed objects, owned by the source editor. Each subclass opens one
 * contributed view next to the contributed Library editor and adds the
 * behavior specific to its production class.
 *
 * @author Lorenzo Bettini
 */
public abstract class AbstractOnSelectionViewerViewContractTest<V extends StructuredViewer>
		extends AbstractLibraryWorkbenchTest {

	private final String viewId;
	private final Class<? extends AbstractOnSelectionViewerView> viewType;
	private final Class<V> viewerType;

	LibraryEditorFixture source;
	Library library;
	AbstractOnSelectionViewerView view;
	V viewer;

	AbstractOnSelectionViewerViewContractTest(String viewId, Class<? extends AbstractOnSelectionViewerView> viewType,
			Class<V> viewerType) {
		this.viewId = viewId;
		this.viewType = viewType;
		this.viewerType = viewerType;
	}

	@Before
	public final void openSourceEditorAndView() throws CoreException {
		source = openLibraryEditorFixture();
		library = source.library();
		assertNull("The test requires its own view " + viewId, getActivePage().findViewReference(viewId));
		view = openView(viewId, viewType);
		viewer = viewViewer(view, viewerType);
	}

	@Test
	public void takesSelectionOfAnotherPartAsViewerInput() {
		var writer = library.getWriters().getFirst();
		publishSelection(source.editor(), source.tree(), library);
		assertSame(library, viewer.getInput());

		publishSelection(source.editor(), source.tree(), writer);

		assertSame(writer, viewer.getInput());
	}

	@Test
	public void publishesViewerSelectionAsPartSelection() {
		var book = library.getBooks().getFirst();
		publishSelection(source.editor(), source.tree(), library);
		activatePart(view);

		select(viewer, book);

		assertPartSelection(view, viewer, book);
	}

	@Test
	public void ignoresItsOwnSelection() {
		publishSelection(source.editor(), source.tree(), library);
		activatePart(view);

		select(viewer, library.getBooks().getFirst());

		assertSame(library, viewer.getInput());
	}

	@Test
	public void executesPopupCommandInSourceEditorDomain() {
		publishSelection(source.editor(), source.tree(), library);
		activatePart(view);
		select(viewer, library.getBooks().getFirst());
		var editor = source.editor();

		withDirtyNotifications(editor, notifications -> {
			runContextMenuAction(viewer, "New Sibling", "Book");

			var command = requireUndoCommand(source.commandStack(), CreateChildCommand.class);
			assertSame(library, requireSingleCommandResult(command, Book.class).eContainer());
			awaitDirtyNotifications(editor, notifications, List.of(true));
		});
	}

	@Test
	public void displaysModelChangesMadeInSourceEditor() {
		var removed = library.getBooks().getLast();
		publishSelection(source.editor(), source.tree(), library);
		awaitElementDisplayed(viewer, removed);
		var expected = displayedElements();
		expected.remove(removed);
		var domain = source.editor().getEditingDomain();

		domain.getCommandStack().execute(RemoveCommand.create(domain, removed));

		awaitElementNotDisplayed(viewer, removed);
		assertEquals("Elements still displayed in order", expected, displayedElements());
	}

	/**
	 * Returns the elements of the top-level items in display order.
	 */
	private List<Object> displayedElements() {
		Item[] items = switch (viewer.getControl()) {
		case Tree tree -> tree.getItems();
		case Table table -> table.getItems();
		default -> throw new IllegalStateException("Unexpected viewer control " + viewer.getControl());
		};
		return new ArrayList<>(Arrays.stream(items).map(Item::getData).toList());
	}
}
