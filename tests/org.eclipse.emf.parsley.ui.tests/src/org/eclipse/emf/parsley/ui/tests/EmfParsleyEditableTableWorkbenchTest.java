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

import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.assertEditingCompleted;
import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.requireActiveEditorControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findColumnIndex;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireRedoCommand;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.requireUndoCommand;
import static org.eclipse.emf.parsley.tests.views.ObservingTableViewerCellEditorFactory.captureCellEditor;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForControls;
import org.eclipse.emf.parsley.tests.models.testmodels.TestContainer;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.emf.parsley.views.SaveableTableView;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.ISaveablePart;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises cell editing through the existing contributed editable table.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditableTableWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String VIEW_ID = "org.eclipse.emf.parsley.tests.editabletable";
	private static final String STRING_COLUMN = "stringFeature";
	private static final String EDITED_VALUE = "revised text";
	private static final int TIMEOUT_MILLIS = 5000;

	private IFile file;
	private SaveableTableView view;
	private TableViewer viewer;
	private Resource resource;
	private ClassForControls model;
	private CommandStack stack;

	@Before
	public void openContributedEditableTable() throws Exception {
		assertNull("The test requires its own editable table view", getActivePage().findViewReference(VIEW_ID));
		var project = createProject(LibraryFixtures.PROJECT_NAME);
		file = project.getFile("TestContainer.xmi");
		view = openView(VIEW_ID, SaveableTableView.class);
		viewer = viewTableViewer(view);
		var domain = view.getEditingDomain();
		resource = requireResourceViewerInput(viewer, platformResourceURI(file), domain.getResourceSet());
		model = controlsOf(resource);
		stack = domain.getCommandStack();
	}

	@Test
	public void displaysConfiguredColumnsForItsLoadedObjects() {
		assertSame(resource, model.eResource());
		assertSame(model, row().getData());
		assertEquals(List.of("booleanFeature", "booleanObjectFeature", "booleanDataTypeFeature",
				"booleanPrimitiveDataTypeFeature", "enumFeature", STRING_COLUMN, "stringDataTypeFeature",
				"stringFeatureWithDefault", "bigDecimalFeature", "bigIntegerFeature", "doubleFeature",
				"doubleObjectFeature", "intFeature", "intObjectFeature", "floatFeature", "floatObjectFeature",
				"shortFeature", "shortObjectFeature", "byteFeature", "byteObjectFeature", "dateFeature",
				"referenceToClassWithName", "multiReferenceFeature"), columnHeaders(viewer.getTable()));
	}

	@Test
	public void commitsStringInContributedEditableTable() {
		assertCellText(row(), STRING_COLUMN, "");

		applyTextEdit(STRING_COLUMN, EDITED_VALUE);

		awaitCellText(STRING_COLUMN, EDITED_VALUE);
	}

	@Test
	public void staysCleanAfterApplyingAnUnchangedDefault() {
		applyTextEdit("stringFeatureWithDefault", "default");

		assertCleanWithoutUndo();
	}

	@Test
	public void staysCleanAfterRejectingInvalidDateInput() {
		applyTextEdit("dateFeature", "2000");

		assertCleanWithoutUndo();
	}

	@Test
	public void notifiesDirtyStateAfterEditingAndSaving() {
		var notifications = new ArrayList<Boolean>();
		IPropertyListener listener = (source, property) -> {
			if (source == view && property == ISaveablePart.PROP_DIRTY) {
				notifications.add(view.isDirty());
			}
		};
		assertFalse(view.isDirty());
		view.addPropertyListener(listener);
		try {
			applyTextEdit(STRING_COLUMN, EDITED_VALUE);
			waitUntil("editable view to report the edit", TIMEOUT_MILLIS, () -> !notifications.isEmpty());
			assertEquals(List.of(true), notifications);

			saveView();

			assertEquals(List.of(true, false), notifications);
		} finally {
			view.removePropertyListener(listener);
		}
	}

	@Test
	public void persistsAppliedCellEditOnExplicitSave() {
		applyTextEdit(STRING_COLUMN, EDITED_VALUE);

		saveView();

		var saved = new ResourceSetImpl().getResource(platformResourceURI(file), true);
		assertTrue("Reload errors: " + saved.getErrors(), saved.getErrors().isEmpty());
		assertEquals(EDITED_VALUE, controlsOf(saved).getStringFeature());
	}

	@Test
	public void routesUndoAndRedoForSavedCellEdits() {
		activatePart(view);
		applyTextEdit(STRING_COLUMN, EDITED_VALUE);
		var command = requireUndoCommand(stack, SetCommand.class);
		assertEquals("Set", command.getLabel());
		saveView();

		undo();

		assertSame(command, requireRedoCommand(stack, SetCommand.class));
		assertTrue(view.isDirty());
		awaitCellText(STRING_COLUMN, "");
		saveView();

		redo();

		assertSame(command, requireUndoCommand(stack, SetCommand.class));
		assertTrue(view.isDirty());
		awaitCellText(STRING_COLUMN, EDITED_VALUE);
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
				saveView();
			}
		}
	}

	private void applyTextEdit(String header, String value) {
		int column = findColumnIndex(viewer.getTable(), header);
		var editor = captureCellEditor(viewer, model, column);
		requireActiveEditorControl(viewer, editor, Text.class).setText(value);
		viewer.applyEditorValue();
		assertEditingCompleted(viewer, editor);
	}

	private void assertCleanWithoutUndo() {
		assertFalse(view.isDirty());
		assertFalse(stack.canUndo());
	}

	private void saveView() {
		processPendingEvents();
		var monitor = new NullProgressMonitor();
		view.doSave(monitor);
		assertFalse("Saving the owned table was cancelled", monitor.isCanceled());
		assertFalse("The owned editable table should be clean after saving", view.isDirty());
	}

	private void awaitCellText(String header, String value) {
		int column = findColumnIndex(viewer.getTable(), header);
		waitUntil(header + " to render as " + value, TIMEOUT_MILLIS, () -> value.equals(row().getText(column)));
	}

	private TableItem row() {
		return findUniqueItemByData(viewer.getTable().getItems(), model);
	}

	private static ClassForControls controlsOf(Resource resource) {
		assertEquals(1, resource.getContents().size());
		var container = (TestContainer) resource.getContents().getFirst();
		assertEquals(1, container.getClassesForControls().size());
		return container.getClassesForControls().getFirst();
	}
}
