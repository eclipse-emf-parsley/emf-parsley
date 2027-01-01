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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitSingleSelection;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.parsley.examples.library.BookOnTape;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.Test;

/**
 * Specifies the saveable tree view: its tree shows the resource contents
 * through the contributed providers and reveals created children. Its
 * customization points are specified by
 * {@link EmfParsleySaveableTreeCustomizationWorkbenchTest}.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeViewWorkbenchTest extends AbstractSaveableViewerViewContractTest<TreeViewer> {

	public EmfParsleySaveableTreeViewWorkbenchTest() {
		super(TREE_VIEW_ID, TestSaveableTreeView.class, TreeViewer.class);
	}

	@Test
	public void displaysResourceContentsWithContributedLabels() {
		var tree = viewer.getTree();
		assertEquals(1, tree.getItemCount());
		var root = assertAndGetUniqueItemByData(tree.getItems(), library);
		assertEquals("Library My Library", root.getText());

		viewer.expandToLevel(library, 1);

		var book = library.getBooks().getFirst();
		assertEquals("Book: Lorenzo's Book", assertAndGetUniqueItemByData(root.getItems(), book).getText());
	}

	@Test
	public void revealsChildCreatedUnderCollapsedParent() {
		select(viewer, library);
		assertFalse("The parent must be collapsed before New Child", rootItem().getExpanded());

		runContextMenuAction(viewer, "New Child", "Book On Tape");

		var added = assertAndGetSingleCommandResult(assertAndGetUndoCommand(stack, CreateChildCommand.class), BookOnTape.class);
		awaitSingleSelection(viewer, added);
		assertTrue(rootItem().getExpanded());
		var child = assertAndGetUniqueItemByData(rootItem().getItems(), added);
		assertEquals("Book On Tape", child.getText());
		assertSingleSelectedItem("saveable tree", viewer.getTree(), child);
	}

	private TreeItem rootItem() {
		return assertAndGetUniqueItemByData(viewer.getTree().getItems(), library);
	}
}
