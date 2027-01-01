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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeViewWithColumns;
import org.eclipse.jface.viewers.TreeViewer;
import org.junit.Test;

/**
 * Specifies the saveable tree with columns: its columns come from the
 * configured EClass, and feature cells render for the initial roots without
 * an explicit refresh and for children materialized by expansion.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeWithColumnsWorkbenchTest
		extends AbstractSaveableViewerViewContractTest<TreeViewer> {

	public EmfParsleySaveableTreeWithColumnsWorkbenchTest() {
		super(VIEW_PREFIX + ".testsaveabletreeviewwithColumns", TestSaveableTreeViewWithColumns.class,
				TreeViewer.class);
	}

	@Test
	public void buildsColumnsForConfiguredEClass() {
		var tree = viewer.getTree();

		assertTrue(tree.getHeaderVisible());
		assertEquals(List.of("", "address", "First name", "Cognome", "name", "books"), columnHeaders(tree));
	}

	@Test
	public void rendersFeatureCellsBeforeAndAfterExpansion() {
		var root = assertAndGetUniqueItemByData(viewer.getTree().getItems(), library);
		assertFalse(root.getExpanded());
		assertCellText(root, "address", "Library's address");

		viewer.expandToLevel(library, 1);

		var writer = assertAndGetUniqueItemByData(root.getItems(), library.getWriters().getFirst());
		assertCellText(writer, "name", "Writer Lorenzo Bettini");
		assertCellText(writer, "address", "writer's address");
	}
}
