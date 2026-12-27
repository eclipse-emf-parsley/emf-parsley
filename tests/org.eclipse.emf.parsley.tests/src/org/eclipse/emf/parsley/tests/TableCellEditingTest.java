/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.assertEditingCompleted;
import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.requireActiveEditorControl;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtEventWait.waitUntil;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__DATE_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__ENUM_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.stream.IntStream;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.ui.celleditor.ExtendedComboBoxCellEditor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.EmfParsleyJavaGuiceModule;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForControls;
import org.eclipse.emf.parsley.tests.models.testmodels.EnumForControls;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.emf.parsley.ui.provider.TableFeaturesProvider;
import org.eclipse.emf.parsley.viewers.TableViewerCellEditorFactory;
import org.eclipse.emf.parsley.viewers.TableViewerColumnBuilder;
import org.eclipse.emf.parsley.viewers.TableViewerEditableColumnBuilder;
import org.eclipse.emf.parsley.viewers.ViewerFactory;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.inject.Singleton;

/**
 * Exercises Parsley cell editing through a real JFace table and EMF resource.
 *
 * @author Lorenzo Bettini
 */
public class TableCellEditingTest extends AbstractEmfParsleyApplicationTest {

	private static final int STRING = 0;
	private static final int DEFAULT_STRING = 1;
	private static final int DATE = 2;
	private static final int ENUM = 3;

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	private TableViewer viewer;
	private ClassForControls model;
	private RecordingCellEditorFactory cellEditorFactory;

	@Before
	public void createEditableTable() {
		var injector = createInjector(new EmfParsleyJavaGuiceModule() {
			@Override
			public Class<? extends TableViewerColumnBuilder> bindTableViewerColumnBuilder() {
				return TableViewerEditableColumnBuilder.class;
			}

			@Override
			public Class<? extends TableFeaturesProvider> bindTableFeaturesProvider() {
				return EditingFeatures.class;
			}

			public Class<? extends TableViewerCellEditorFactory> bindTableViewerCellEditorFactory() {
				return RecordingCellEditorFactory.class;
			}
		});
		cellEditorFactory = injector.getInstance(RecordingCellEditorFactory.class);
		var resource = fixtures.createResourceInResouceSet(injector.getInstance(EditingDomain.class).getResourceSet());
		resource.setURI(URI.createURI("memory:/cell-editing.xmi"));
		model = fixtures.getClassForControlsInstance();
		resource.getContents().add(model);
		getShell().setLayout(new FillLayout());
		getShell().setSize(680, 220);
		viewer = injector.getInstance(ViewerFactory.class).createTableViewer(getShell(), SWT.FULL_SELECTION,
				CLASS_FOR_CONTROLS);
		viewer.setInput(resource);
		getShell().open();
	}

	@After
	public void cancelRemainingEdit() {
		if (viewer != null && !viewer.getControl().isDisposed() && viewer.isCellEditorActive()) {
			viewer.cancelEditing();
		}
	}

	@Test
	public void commitsStringThroughViewer() {
		assertNull(model.getStringFeature());
		var text = activateText(STRING, "");
		text.setText("a new value");
		assertTrue(cellEditorFactory.editor.isValueValid());
		assertNull(model.getStringFeature());
		viewer.applyEditorValue();
		assertEditingCompleted(viewer, cellEditorFactory.editor);
		assertEquals("a new value", model.getStringFeature());
		assertUpdatedCell(STRING, "stringFeature", "a new value");
	}

	@Test
	public void cancelsChangedString() {
		var text = activateText(DEFAULT_STRING, "default");
		text.setText("discard this edit");
		assertTrue(cellEditorFactory.editor.isValueValid());
		viewer.cancelEditing();
		assertDefaultStringUnchanged();
	}

	@Test
	public void appliesUnchangedDefaultWithoutWriting() {
		var writes = new AdapterImpl() {
			int count;

			@Override
			public void notifyChanged(Notification notification) {
				if (notification.getEventType() == Notification.SET
						&& notification.getFeature() == CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT) {
					count++;
				}
			}
		};
		model.eAdapters().add(writes);
		try {
			var text = activateText(DEFAULT_STRING, "default");
			text.setText("default");
			assertTrue(cellEditorFactory.editor.isValueValid());
			viewer.applyEditorValue();
			assertDefaultStringUnchanged();
			assertEquals("SET notifications for an unchanged default, including touches", 0, writes.count);
		} finally {
			model.eAdapters().remove(writes);
		}
	}

	@Test
	public void rejectsMalformedDateOnApply() {
		assertNull(model.getDateFeature());
		var text = activateText(DATE, "");
		text.setText("2000");
		assertEquals("2000", text.getText());
		var editor = cellEditorFactory.editor;
		assertFalse(editor.isValueValid());
		assertTrue("Expected a date validation message",
				editor.getErrorMessage() != null && !editor.getErrorMessage().isBlank());
		viewer.applyEditorValue();
		assertEditingCompleted(viewer, cellEditorFactory.editor);
		assertNull(model.getDateFeature());
		assertCellText(row(), DATE, "");
	}

	@Test
	public void commitsEnumFromComboDefaultSelection() {
		assertEquals(EnumForControls.FIRST, model.getEnumFeature());
		assertCellText(row(), ENUM, "FIRST");
		var editor = activate(ENUM);
		assertTrue(editor instanceof ExtendedComboBoxCellEditor);
		var combo = requireActiveEditorControl(viewer, editor, CCombo.class);
		assertEquals("FIRST", combo.getItem(combo.getSelectionIndex()));
		assertEquals(EnumForControls.FIRST, editor.getValue());

		var choices = combo.getItems();
		var second = IntStream.range(0, choices.length).filter(i -> "SECOND".equals(choices[i])).toArray();
		assertEquals("SECOND choice count", 1, second.length);
		combo.setListVisible(false);
		combo.select(second[0]);
		assertEquals(second[0], combo.getSelectionIndex());
		assertEquals(EnumForControls.FIRST, model.getEnumFeature());
		combo.notifyListeners(SWT.DefaultSelection, new Event());
		assertEditingCompleted(viewer, cellEditorFactory.editor);
		assertEquals(EnumForControls.SECOND, model.getEnumFeature());
		assertUpdatedCell(ENUM, "enumFeature", "SECOND");
	}

	private Text activateText(int column, String initial) {
		assertCellText(row(), column, initial);
		var text = requireActiveEditorControl(viewer, activate(column), Text.class);
		assertEquals(initial, text.getText());
		return text;
	}

	private CellEditor activate(int column) {
		assertFalse(viewer.isCellEditorActive());
		cellEditorFactory.editor = null;
		cellEditorFactory.created = 0;
		cellEditorFactory.capturing = true;
		try {
			viewer.editElement(model, column);
			assertEquals("Editors created during activation", 1, cellEditorFactory.created);
			return cellEditorFactory.editor;
		} finally {
			cellEditorFactory.capturing = false;
		}
	}

	private void assertDefaultStringUnchanged() {
		assertEditingCompleted(viewer, cellEditorFactory.editor);
		assertEquals("default", model.getStringFeatureWithDefault());
		assertFalse(model.eIsSet(CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT));
		assertCellText(row(), DEFAULT_STRING, "default");
	}

	private void assertUpdatedCell(int column, String feature, String expected) {
		waitUntil(getDisplay(), feature + " on " + model + " to render as " + expected, 5000,
				() -> expected.equals(row().getText(column)));
		assertCellText(row(), column, expected);
	}

	private TableItem row() {
		return findUniqueItemByData(viewer.getTable().getItems(), model);
	}

	/**
	 * Supplies the pilot columns in creation order.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class EditingFeatures extends TableFeaturesProvider {

		@Override
		public List<EStructuralFeature> getFeatures(EClass type) {
			return List.of(CLASS_FOR_CONTROLS__STRING_FEATURE, CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT,
					CLASS_FOR_CONTROLS__DATE_FEATURE, CLASS_FOR_CONTROLS__ENUM_FEATURE);
		}
	}

	/**
	 * Records the production editor created for a fixture activation.
	 *
	 * @author Lorenzo Bettini
	 */
	@Singleton
	public static class RecordingCellEditorFactory extends TableViewerCellEditorFactory {
		private CellEditor editor;
		private boolean capturing;
		private int created;

		@Override
		public CellEditor createCellEditor(Composite parent, Object element, EStructuralFeature feature) {
			var created = super.createCellEditor(parent, element, feature);
			if (capturing) {
				this.created++;
				editor = created;
			}
			return created;
		}
	}
}
