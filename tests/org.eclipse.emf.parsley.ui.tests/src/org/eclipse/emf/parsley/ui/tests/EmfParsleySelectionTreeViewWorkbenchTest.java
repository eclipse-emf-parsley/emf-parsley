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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryTreeViewWithResourceURI;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.junit.Test;

/**
 * Exercises bundled resource loading and disposal in the contributed selection tree.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionTreeViewWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String LIBRARY_TREE_VIEW_ID = "org.eclipse.emf.parsley.tests.views.libraryview";
	private static final String SHARED_LIBRARY_URI = "platform:/plugin/org.eclipse.emf.parsley.tests.views/fixtures/MyTestProject/My.extlibrary";

	@Test
	public void loadsBundledResourceAndDisposesTreeOnClose() throws Exception {
		var view = openView(LIBRARY_TREE_VIEW_ID, TestOnSelectionLibraryTreeViewWithResourceURI.class);
		var viewer = viewTreeViewer(view);
		assertEquals(SHARED_LIBRARY_URI, TestOnSelectionLibraryTreeViewWithResourceURI.resourceUri);
		var resource = getLoadedResource(viewer, URI.createURI(SHARED_LIBRARY_URI));
		var library = (Library) resource.getContents().get(0);
		var writer = library.getWriters().get(0);

		var resourceItem = findUniqueItemByData(viewer.getTree().getItems(), resource);
		assertCellText(resourceItem, 0, SHARED_LIBRARY_URI);
		viewer.expandToLevel(resource, 1);
		var libraryItem = findUniqueItemByData(resourceItem.getItems(), library);
		assertCellText(libraryItem, 0, "Library My Library");
		viewer.expandToLevel(library, 1);
		var writerItem = findUniqueItemByData(libraryItem.getItems(), writer);
		assertCellText(writerItem, 0, "Writer Lorenzo Bettini");

		var tree = viewer.getTree();
		closeView(LIBRARY_TREE_VIEW_ID);
		assertNull(findView(LIBRARY_TREE_VIEW_ID));
		assertTrue("The closed view tree is not disposed", tree.isDisposed());
	}
}
