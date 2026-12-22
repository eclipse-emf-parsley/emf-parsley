/*******************************************************************************
 * Copyright (c) 2014, 2026 RCP Vision (http://www.rcp-vision.com) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 * 
 * Contributors:
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.junit.Assert.assertEquals;

import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.parsley.internal.viewers.GenericFeatureViewerComparator;
import org.eclipse.jface.viewers.ColumnLayoutData;
import org.eclipse.jface.viewers.ColumnWeightData;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Layout;
import org.eclipse.swt.widgets.TableColumn;
import org.junit.Test;

public class TableViewerColumnBuilderTest extends AbstractViewerTest {

	@Test
	public void testTableColumnHeader() {
		buildAndFillTableViewer(
			fixtures.getTestContainer().getClassesForControls(), fixtures.getTestPackage().getClassForControls()
		);
		syncExecVoid(() -> {
			// the first feature of ClassForControls
			var headers = columnHeaders(tableViewer.getTable());
			assertEquals("booleanFeature", headers.get(0));
			assertEquals("booleanObjectFeature", headers.get(1));
		});
	}

	@Test
	public void testCustomColumnWeights() {
		buildAndFillTableViewer(
			createInjector(
				new EmfParsleyGuiceModuleForTesting() {
					@Override
					public List<Integer> valueTableColumnWeights() {
						return Arrays.asList(5, 2);
					}
				}
			),
			fixtures.getTestContainer().getClassesForControls(), fixtures.getTestPackage().getClassForControls()
		);
		syncExecVoid(() -> {
			List<ColumnLayoutData> columnData = tableLayoutColumnData(tableViewer.getTable().getLayout());
			assertColumnWeight(columnData.get(0), 5);
			assertColumnWeight(columnData.get(1), 2);
			// 3 is the default one
			assertColumnWeight(columnData.get(2), 3);
		});
	}

	@Test
	public void testTableRowSize() {
		buildAndFillTableViewer(
			fixtures.getTestContainer(), fixtures.getTestPackage().getClassWithName()
		);
		syncExecVoid(() -> {
			assertEquals(numOfElements, tableViewer.getTable().getItems().length);
		});
	}

	@Test
	public void testTableRowTextForString() {
		buildAndFillTableViewer(
			fixtures.getTestContainer(), fixtures.getTestPackage().getClassWithName()
		);
		syncExecVoid(() -> {
			assertCellText(tableViewer.getTable().getItems()[0], 0, "name 0");
		});
	}

	@Test
	public void testTableRowTextForEObject() {
		buildAndFillTableViewer(
			fixtures.getTestContainer(), fixtures.getTestPackage().getClassForTable()
		);
		syncExecVoid(() -> {
			assertCellText(tableViewer.getTable().getItems()[0], 0, "Class With Name name 0");
			assertCellText(tableViewer.getTable().getItems()[0], 1, "Class With Name name 0");
		});
	}

	@Test
	public void testSortableColumnBuilder() {
		final int SORT_NONE = 0;
		final int SORT_UP = 128;
		final int SORT_DOWN = 1024;

		buildAndFillTableViewer(
			fixtures.getTestContainer().getClassesForControls(), fixtures.getTestPackage().getClassForControls()
		);
		syncExecVoid(() -> {
			TableColumn[] tableColumns = tableViewer.getTable().getColumns();
			GenericFeatureViewerComparator genericFeatureViewerComparator = (GenericFeatureViewerComparator) tableViewer.getComparator();
			int columnIndex = 0;
			// for each column order change is tested for each direction
			for (TableColumn column : tableColumns) {
				assertEquals(SORT_NONE, tableViewer.getTable().getSortDirection());
				column.notifyListeners(SWT.Selection, new Event());
				// make sure that the property index of the comparator is updated
				// according to the right column
				assertEquals(columnIndex,
					genericFeatureViewerComparator.getPropertyIndex());
				columnIndex++;
				assertEquals(column, tableViewer.getTable().getSortColumn());
				assertEquals(SORT_UP, tableViewer.getTable().getSortDirection());

				column.notifyListeners(SWT.Selection, new Event());
				assertEquals(column, tableViewer.getTable().getSortColumn());
				assertEquals(SORT_DOWN, tableViewer.getTable().getSortDirection());

				column.notifyListeners(SWT.Selection, new Event());
				assertEquals(column, tableViewer.getTable().getSortColumn());
				assertEquals(SORT_NONE, tableViewer.getTable().getSortDirection());
			}
		});
	}

	@SuppressWarnings("unchecked")
	private List<ColumnLayoutData> tableLayoutColumnData(Layout layout) {
		// columns is a private field in TableLayout so we must
		// use reflection to access it (there's no accessor method either)
		try {
			var columns = layout.getClass().getDeclaredField("columns");
			columns.setAccessible(true);
			return (List<ColumnLayoutData>) columns.get(layout);
		} catch (NoSuchFieldException | IllegalAccessException e) {
			throw new RuntimeException(e);
		}
	}

	private void assertColumnWeight(ColumnLayoutData data, int expectedWeight) {
		assertEquals(expectedWeight, ((ColumnWeightData) data).weight);
	}
}
