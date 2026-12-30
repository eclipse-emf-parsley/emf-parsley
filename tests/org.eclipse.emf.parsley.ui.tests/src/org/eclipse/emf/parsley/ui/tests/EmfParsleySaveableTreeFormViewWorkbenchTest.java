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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildAbsent;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildPresent;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertWriterDisplayed;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.parsley.examples.library.BookOnTape;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTreeFormView;
import org.eclipse.jface.viewers.TreeViewer;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises the contributed saveable tree-form master and its popup.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeFormViewWorkbenchTest extends AbstractSaveableViewWorkbenchTest {

	private SaveableViewFixture<TreeViewer, Library> fixture;

	@Before
	public void openTreeForm() throws Exception {
		fixture = openLibraryView(TREE_FORM_ID, TestSaveableResourceTreeFormView.class, TreeViewer.class);
	}

	@Test
	public void exposesStandardEditingActionsInMasterPopup() {
		var tree = fixture.viewer();
		select(tree, fixture.model());

		var labels = contextMenuActionLabels(tree.getControl());

		for (var label : List.of("Undo", "Redo", "Validate", "Copy", "Cut", "Paste", "Delete")) {
			assertTrue("Missing popup action " + label + " in " + labels,
					labels.stream().anyMatch(text -> text.equals(label) || text.startsWith(label + " ")));
		}
	}

	@Test
	public void createsAndDisplaysChildThroughMasterPopup() {
		var tree = fixture.viewer();
		var library = fixture.model();
		select(tree, library);

		runContextMenuAction(tree, "New Child", "Book On Tape");

		var added = requireSingleCommandResult(
				requireUndoCommand(fixture.stack(), CreateChildCommand.class), BookOnTape.class);
		assertEquals(1L, library.getStock().stream().filter(BookOnTape.class::isInstance).count());
		assertSame(library, added.eContainer());
		awaitTreeChildPresent(tree, library, added);
		var root = findUniqueItemByData(tree.getTree().getItems(), library);
		assertEquals("Book On Tape", findUniqueItemByData(root.getItems(), added).getText());
	}

	@Test
	public void refreshesMasterAfterDeletingChild() {
		var tree = fixture.viewer();
		var library = fixture.model();
		var writer = library.getWriters().getFirst();
		tree.expandToLevel(library, 1);
		assertWriterDisplayed(tree, library, writer);

		selectAndRunContextMenuAction(tree, writer, "Delete");

		awaitTreeChildAbsent(tree, library, writer);
	}
}
