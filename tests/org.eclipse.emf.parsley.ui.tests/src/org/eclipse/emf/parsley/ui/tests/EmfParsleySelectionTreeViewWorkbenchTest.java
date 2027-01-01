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

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.displayedElements;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.junit.Assert.assertEquals;

import org.eclipse.emf.parsley.views.OnSelectionTreeView;
import org.eclipse.jface.viewers.TreeViewer;
import org.junit.Test;

/**
 * Specifies the selection-driven tree view: it displays the children of the
 * object selected in another part with their labels.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionTreeViewWorkbenchTest extends AbstractOnSelectionViewerViewContractTest<TreeViewer> {

	public EmfParsleySelectionTreeViewWorkbenchTest() {
		super("org.eclipse.emf.parsley.emftreeview", OnSelectionTreeView.class, TreeViewer.class);
	}

	@Test
	public void displaysChildrenOfSelectionWithLabels() {
		publishSelection(source.editor(), source.tree(), library);

		var items = viewer.getTree().getItems();
		assertSameElementsIgnoringOrder(library.eContents(), displayedElements(viewer));
		assertEquals("Writer Lorenzo Bettini", assertAndGetUniqueItemByData(items, library.getWriters().getFirst()).getText());
		assertEquals("Book Lorenzo's Book", assertAndGetUniqueItemByData(items, library.getBooks().getFirst()).getText());
	}
}
