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

import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookTable;

import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTableView;
import org.eclipse.jface.viewers.TableViewer;
import org.junit.Test;

/**
 * Specifies the saveable table view: the objects of the configured EClass in
 * the view's resource are its rows, and the EClass features its columns.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTableViewWorkbenchTest extends AbstractSaveableViewerViewContractTest<TableViewer> {

	public EmfParsleySaveableTableViewWorkbenchTest() {
		super(VIEW_PREFIX + ".testsaveabletableview", TestSaveableResourceTableView.class, TableViewer.class);
	}

	@Test
	public void displaysConfiguredEClassAsColumnsAndRows() {
		assertBookTable(viewer, library);
	}
}
