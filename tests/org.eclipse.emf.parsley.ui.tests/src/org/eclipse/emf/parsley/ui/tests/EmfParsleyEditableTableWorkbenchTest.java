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

import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.requireActiveEditorControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findColumnIndex;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.tests.views.ObservingTableViewerCellEditorFactory.captureCellEditor;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.parsley.tests.models.testmodels.TestContainer;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.emf.parsley.views.SaveableTableView;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Text;
import org.junit.After;
import org.junit.Test;

/**
 * Exercises cell editing through the existing contributed editable table.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditableTableWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String VIEW_ID = "org.eclipse.emf.parsley.tests.editabletable";
	private static final String EXPECTED_VALUE = "a new value";

	private SaveableTableView view;
	private TableViewer viewer;

	@Test
	public void commitsStringInContributedEditableTable() throws Exception {
		assertNull("The test requires its own editable table view", getActivePage().findViewReference(VIEW_ID));
		var project = createProject(LibraryFixtures.PROJECT_NAME);
		view = openView(VIEW_ID, SaveableTableView.class);
		viewer = viewTableViewer(view);
		assertTrue("Expected the view's live Resource input", viewer.getInput() instanceof Resource);
		var resource = (Resource) viewer.getInput();
		assertEquals(platformResourceURI(project.getFile("TestContainer.xmi")), resource.getURI());
		assertEquals(1, resource.getContents().size());
		var container = (TestContainer) resource.getContents().getFirst();
		assertEquals(1, container.getClassesForControls().size());
		var model = container.getClassesForControls().getFirst();
		assertSame(resource, model.eResource());
		var table = viewer.getTable();
		int column = findColumnIndex(table, "stringFeature");
		assertEquals(5, column);
		assertCellText(findUniqueItemByData(table.getItems(), model), column, "");
		assertNull(model.getStringFeature());

		var editor = captureCellEditor(viewer, model, column);
		var text = requireActiveEditorControl(viewer, editor, Text.class);
		assertEquals("", text.getText());
		text.setText(EXPECTED_VALUE);
		assertTrue(editor.isValueValid());
		assertNull(model.getStringFeature());
		viewer.applyEditorValue();
		assertFalse("Viewer still has an active editor", viewer.isCellEditorActive());
		assertFalse("Cell editor still visible", editor.isActivated());
		assertEquals(EXPECTED_VALUE, model.getStringFeature());
		waitUntil(resource.getURI() + " stringFeature to render as " + EXPECTED_VALUE, 5000,
				() -> EXPECTED_VALUE.equals(findUniqueItemByData(table.getItems(), model).getText(column)));
		assertCellText(findUniqueItemByData(table.getItems(), model), column, EXPECTED_VALUE);
	}

	@After
	public void finishOwnedViewEdit() {
		if (view == null) {
			return;
		}
		try {
			if (viewer != null && !viewer.getControl().isDisposed() && viewer.isCellEditorActive()) {
				viewer.cancelEditing();
			}
		} finally {
			if (view.isDirty()) {
				view.doSave(new NullProgressMonitor());
				assertFalse("The owned editable table should be clean after saving", view.isDirty());
			}
		}
	}
}
