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

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableRowDataIgnoringOrder;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookRows;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.ConcurrentLinkedQueue;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableView;
import org.eclipse.jface.viewers.TableViewer;
import org.junit.Test;

/**
 * Specifies the selection-driven table view: its rows are the objects of the
 * configured EClass contained in the selection of another part, and an empty
 * selection clears them. It also exercises, once, the selection listener
 * lifecycle inherited from {@code AbstractOnSelectionView}.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionTableViewWorkbenchTest extends AbstractOnSelectionViewerViewContractTest<TableViewer> {

	private static final String VIEW_ID = TestOnSelectionLibraryBooksTableView.DEFAULT_VIEW_ID;

	public EmfParsleySelectionTableViewWorkbenchTest() {
		super(VIEW_ID, TestOnSelectionLibraryBooksTableView.class, TableViewer.class);
	}

	@Test
	public void displaysConfiguredEClassObjectsOfSelection() {
		publishSelection(source.editor(), source.tree(), library);

		assertBookRows(viewer, library);

		publishSelection(source.editor(), source.tree(), library.getWriters().getFirst());
		assertTableRowDataIgnoringOrder(viewer);

		publishSelection(source.editor(), source.tree(), source.resource());
		assertSame(source.resource(), viewer.getInput());
		assertBookRows(viewer, library);
	}

	@Test
	public void clearsRowsWhenSelectionIsEmpty() {
		publishSelection(source.editor(), source.tree(), library);

		clearSelection(source.tree());

		assertTrue(getWorkbenchWindow().getSelectionService().getSelection().isEmpty());
		assertNull(viewer.getInput());
		assertEquals(0, viewer.getTable().getItemCount());
	}

	@Test
	public void stopsReceivingSelectionsWhenClosedAndResumesWhenReopened() throws Exception {
		var writer = library.getWriters().getFirst();
		publishSelection(source.editor(), source.tree(), library);
		closeView(VIEW_ID);
		assertTrue("The closed view's table is not disposed", viewer.getControl().isDisposed());

		// The selection service logs failures from listeners of disposed views.
		var errors = new ConcurrentLinkedQueue<IStatus>();
		withLogListener((status, plugin) -> {
			if (status.matches(IStatus.ERROR)) {
				errors.add(status);
			}
		}, () -> publishSelection(source.editor(), source.tree(), writer));
		assertTrue("Errors while publishing with the view closed: " + errors, errors.isEmpty());

		var reopened = viewTableViewer(openView(VIEW_ID, TestOnSelectionLibraryBooksTableView.class));
		assertNotSame(viewer, reopened);
		assertTableRowDataIgnoringOrder(reopened);
		publishSelection(source.editor(), source.tree(), source.resource());
		assertSame(source.resource(), reopened.getInput());
		assertBookRows(reopened, library);
	}
}
