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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeViewWithColumns;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeViewWithSpecificColumns;
import org.eclipse.jface.viewers.TreeViewer;
import org.junit.Test;

/**
 * Checks configured and EClass-derived columns in contributed saveable trees.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeWithColumnsWorkbenchTest extends AbstractSaveableViewWorkbenchTest {

	private static final String CONFIGURED_ID = VIEW_PREFIX + ".testsaveabletreeviewwithSpecificColumns";
	private static final String ECLASS_ID = VIEW_PREFIX + ".testsaveabletreeviewwithColumns";

	@Test
	public void displaysConfiguredColumnsForLibraryAndWriter() throws Exception {
		var fixture = openLibraryView(CONFIGURED_ID, TestSaveableTreeViewWithSpecificColumns.class, TreeViewer.class);
		var viewer = fixture.viewer();
		var tree = viewer.getTree();
		var library = fixture.model();
		assertTrue(tree.getHeaderVisible());
		assertEquals(List.of("", "name", "address"), columnHeaders(tree));
		var root = findUniqueItemByData(tree.getItems(), library);
		assertFalse(root.getExpanded());
		assertCellText(root, "address", "Library's address");
		waitUntil("visible tree in " + CONFIGURED_ID, TIMEOUT_MILLIS, tree::isVisible);

		viewer.expandToLevel(library, 1);

		root = findUniqueItemByData(tree.getItems(), library);
		assertTrue(root.getExpanded());
		var writer = findUniqueItemByData(root.getItems(), library.getWriters().getFirst());
		assertCellText(writer, "name", "Writer Lorenzo Bettini");
		assertCellText(writer, "address", "writer's address");
	}

	@Test
	public void displaysEClassColumnsInContributedTree() throws Exception {
		var fixture = openLibraryView(ECLASS_ID, TestSaveableTreeViewWithColumns.class, TreeViewer.class);
		var viewer = fixture.viewer();
		var tree = viewer.getTree();
		var library = fixture.model();
		assertEquals(6, tree.getColumnCount());
		assertTrue(tree.getHeaderVisible());
		var root = findUniqueItemByData(tree.getItems(), library);
		assertCellText(root, "address", "Library's address");

		viewer.expandToLevel(library, 1);

		var writer = findUniqueItemByData(root.getItems(), library.getWriters().getFirst());
		assertCellText(writer, "name", "Writer Lorenzo Bettini");
		assertCellText(writer, "address", "writer's address");
	}
}
