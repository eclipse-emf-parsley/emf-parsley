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
import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.assertAndGetActiveEditorControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetColumnIndex;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitCellText;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetRedoCommand;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.eclipse.emf.parsley.tests.views.ObservingTableViewerCellEditorFactory.captureCellEditor;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForControls;
import org.eclipse.emf.parsley.tests.models.testmodels.TestContainer;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.emf.parsley.views.SaveableTableView;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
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
	private static final String NEXT_COLUMN = "stringDataTypeFeature";
	private static final String EDITED_VALUE = "revised text";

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
		resource = assertAndGetResourceViewerInput(viewer, platformResourceURI(file), domain.getResourceSet());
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

		awaitCellText(viewer, model, STRING_COLUMN, EDITED_VALUE);
	}

	/**
	 * Delivers the mouse events to the listeners of the table. The viewer then commits
	 * the pending edit before it opens the next editor. This does not show that the
	 * platform moves the focus, which depends on the activation of the window.
	 */
	@Test
	public void commitsPendingTextWhenAnotherCellIsClicked() {
		var table = viewer.getTable();
		select(viewer, model);
		waitUntil("layout of the table columns", 5000,
				() -> Arrays.stream(table.getColumns()).allMatch(column -> column.getWidth() > 0));
		table.notifyListeners(SWT.MouseDown, mousePressIn(STRING_COLUMN));
		var text = assertAndGetOpenTextEditor();
		var nextPress = mousePressIn(NEXT_COLUMN);
		text.setText(EDITED_VALUE);
		assertSame("The edit is still pending", text, assertAndGetOpenTextEditor());
		assertNull(model.getStringFeature());
		assertFalse(view.isDirty());

		table.notifyListeners(SWT.MouseDown, nextPress);

		assertTrue("The previous editor is closed", text.isDisposed() || !text.isVisible());
		assertNotSame("Another cell editor is open", text, assertAndGetOpenTextEditor());
		assertEquals(EDITED_VALUE, model.getStringFeature());
		assertTrue(view.isDirty());
		awaitCellText(viewer, model, STRING_COLUMN, EDITED_VALUE);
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
		assertFalse(view.isDirty());
		withDirtyNotifications(view, notifications -> {
			applyTextEdit(STRING_COLUMN, EDITED_VALUE);
			awaitDirtyNotifications(view, notifications, List.of(true));

			saveView();

			assertEquals(List.of(true, false), notifications);
		});
	}

	@Test
	public void persistsAppliedCellEditOnExplicitSave() {
		applyTextEdit(STRING_COLUMN, EDITED_VALUE);

		saveView();

		var saved = reloadPersistedModel(file);
		assertEquals(EDITED_VALUE, controlsOf(saved).getStringFeature());
	}

	@Test
	public void routesUndoAndRedoForSavedCellEdits() {
		activatePart(view);
		applyTextEdit(STRING_COLUMN, EDITED_VALUE);
		var command = assertAndGetUndoCommand(stack, SetCommand.class);
		assertEquals("Set", command.getLabel());
		saveView();

		undo();

		assertSame(command, assertAndGetRedoCommand(stack, SetCommand.class));
		assertTrue(view.isDirty());
		awaitCellText(viewer, model, STRING_COLUMN, "");
		saveView();

		redo();

		assertSame(command, assertAndGetUndoCommand(stack, SetCommand.class));
		assertTrue(view.isDirty());
		awaitCellText(viewer, model, STRING_COLUMN, EDITED_VALUE);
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

	/**
	 * Scrolls to a cell and creates a mouse press in it, without changing the selection.
	 */
	private Event mousePressIn(String header) {
		var table = viewer.getTable();
		int column = assertAndGetColumnIndex(table, header);
		table.showColumn(table.getColumn(column));
		var bounds = row().getBounds(column);
		var press = new Event();
		press.button = 1;
		press.count = 1;
		press.x = bounds.x + bounds.width / 2;
		press.y = bounds.y + bounds.height / 2;
		return press;
	}

	private Text assertAndGetOpenTextEditor() {
		assertTrue("The viewer has an active cell editor", viewer.isCellEditorActive());
		return assertAndGetUniqueDescendant(viewer.getTable(), Text.class, Text::isVisible, "open text editor");
	}

	private void applyTextEdit(String header, String value) {
		int column = assertAndGetColumnIndex(viewer.getTable(), header);
		var editor = captureCellEditor(viewer, model, column);
		assertAndGetActiveEditorControl(viewer, editor, Text.class).setText(value);
		viewer.applyEditorValue();
		assertEditingCompleted(viewer, editor);
	}

	private void assertCleanWithoutUndo() {
		assertFalse(view.isDirty());
		assertFalse(stack.canUndo());
	}

	private void saveView() {
		processPendingEvents();
		savePartDirectly(view);
	}

	private TableItem row() {
		return assertAndGetUniqueItemByData(viewer.getTable().getItems(), model);
	}

	private static ClassForControls controlsOf(Resource resource) {
		assertEquals(1, resource.getContents().size());
		var container = (TestContainer) resource.getContents().getFirst();
		assertEquals(1, container.getClassesForControls().size());
		return container.getClassesForControls().getFirst();
	}
}
