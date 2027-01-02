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
import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.assertAndGetActiveEditorControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtEventWait.waitUntil;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.pressButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__BIG_DECIMAL_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__BIG_INTEGER_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__BOOLEAN_DATA_TYPE_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__BOOLEAN_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__BOOLEAN_OBJECT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__BOOLEAN_PRIMITIVE_DATA_TYPE_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__BYTE_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__BYTE_OBJECT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__DATE_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__DOUBLE_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__DOUBLE_OBJECT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__ENUM_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__FLOAT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__FLOAT_OBJECT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__INT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__INT_OBJECT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__SHORT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__SHORT_OBJECT_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_DATA_TYPE_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT;
import static org.eclipse.emf.parsley.tests.FeatureEditorDialogTestSupport.addChoice;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.ui.celleditor.ExtendedComboBoxCellEditor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.EmfParsleyJavaGuiceModule;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForControls;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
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
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.Text;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.inject.Injector;
import com.google.inject.Singleton;

/**
 * Exercises Parsley cell editing through a real JFace table and EMF resource.
 *
 * @author Lorenzo Bettini
 */
public class TableCellEditingTest extends AbstractEmfParsleyApplicationTest {

	private static final String CANDIDATE_LABEL = "Class With Name Selected candidate";
	private static final String REFERENCE_DIALOG = "Multi Reference Feature -- Class For Controls";

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	private Injector injector;
	private EditingDomain domain;
	private Resource resource;
	private TableViewer viewer;
	private ClassForControls model;
	private RecordingCellEditorFactory cellEditorFactory;

	@Before
	public void createEditingFixture() {
		injector = createInjector(new EmfParsleyJavaGuiceModule() {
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
		domain = injector.getInstance(EditingDomain.class);
		resource = fixtures.createResourceInResouceSet(domain.getResourceSet());
		resource.setURI(URI.createURI("memory:/cell-editing.xmi"));
		model = fixtures.getClassForControlsInstance();
		resource.getContents().add(model);
		getShell().setLayout(new FillLayout());
		getShell().setSize(680, 220);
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
		var text = activateText(CLASS_FOR_CONTROLS__STRING_FEATURE, "");
		text.setText("a new value");
		assertTrue(cellEditorFactory.editor.isValueValid());
		assertNull(model.getStringFeature());
		viewer.applyEditorValue();
		assertEditingCompleted(viewer, cellEditorFactory.editor);
		assertEquals("a new value", model.getStringFeature());
		assertUpdatedCell(CLASS_FOR_CONTROLS__STRING_FEATURE, "a new value");
	}

	@Test
	public void cancelsChangedString() {
		var text = activateText(CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT, "default");
		text.setText("discard this edit");
		assertTrue(cellEditorFactory.editor.isValueValid());
		viewer.cancelEditing();
		assertDefaultStringUnchanged();
	}

	@Test
	public void cancelsPendingTextOnEscape() {
		var text = activateText(CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT, "default");
		text.setText("discard this edit");
		var escape = new Event();
		escape.character = SWT.ESC;
		escape.keyCode = SWT.ESC;

		text.notifyListeners(SWT.KeyDown, escape);

		assertDefaultStringUnchanged();
		assertFalse(domain.getCommandStack().canUndo());
	}

	/**
	 * Delivers the event that SWT sends when the editor loses the focus. It does not
	 * move the focus, which would depend on the activation of the test's window.
	 */
	@Test
	public void commitsPendingTextOnFocusOutEvent() {
		var text = activateText(CLASS_FOR_CONTROLS__STRING_FEATURE, "");
		text.setText("keep this edit");
		assertNull(model.getStringFeature());

		text.notifyListeners(SWT.FocusOut, new Event());

		assertEditingCompleted(viewer, cellEditorFactory.editor);
		assertEquals("keep this edit", model.getStringFeature());
		assertUpdatedCell(CLASS_FOR_CONTROLS__STRING_FEATURE, "keep this edit");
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
			var text = activateText(CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT, "default");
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
		var text = activateText(CLASS_FOR_CONTROLS__DATE_FEATURE, "");
		text.setText("2000");
		assertEquals("2000", text.getText());
		var editor = cellEditorFactory.editor;
		assertFalse(editor.isValueValid());
		assertTrue("Expected a date validation message",
				editor.getErrorMessage() != null && !editor.getErrorMessage().isBlank());
		viewer.applyEditorValue();
		assertEditingCompleted(viewer, cellEditorFactory.editor);
		assertNull(model.getDateFeature());
		assertCellText(row(), 0, "");
	}

	@Test
	public void commitsCustomStringDatatype() {
		assertTextEdit(CLASS_FOR_CONTROLS__STRING_DATA_TYPE_FEATURE, "", "revised text", "revised text", "revised text");
	}

	@Test
	public void replacesNonemptyStringDefault() {
		assertTextEdit(CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT, "default", "revised text",
				"revised text", "revised text");
	}

	@Test
	public void commitsPrimitiveBooleanFromCheckbox() {
		assertCheckboxEdit(CLASS_FOR_CONTROLS__BOOLEAN_FEATURE, false, true);
	}

	@Test
	public void commitsBoxedBooleanFromCheckbox() {
		assertCheckboxEdit(CLASS_FOR_CONTROLS__BOOLEAN_OBJECT_FEATURE, null, false);
	}

	@Test
	public void commitsCustomBoxedBooleanFromCheckbox() {
		assertCheckboxEdit(CLASS_FOR_CONTROLS__BOOLEAN_DATA_TYPE_FEATURE, null, false);
	}

	@Test
	public void commitsCustomPrimitiveBooleanFromCheckbox() {
		assertCheckboxEdit(CLASS_FOR_CONTROLS__BOOLEAN_PRIMITIVE_DATA_TYPE_FEATURE, false, true);
	}

	@Test
	public void commitsBigDecimalFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__BIG_DECIMAL_FEATURE, "", "100.9", new BigDecimal("100.9"), "100.9");
	}

	@Test
	public void commitsBigIntegerFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__BIG_INTEGER_FEATURE, "", "100", BigInteger.valueOf(100), "100");
	}

	@Test
	public void commitsPrimitiveDoubleFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__DOUBLE_FEATURE, "0.0", "100", 100.0d, "100.0");
	}

	@Test
	public void commitsBoxedDoubleFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__DOUBLE_OBJECT_FEATURE, "", "100", 100.0d, "100.0");
	}

	@Test
	public void commitsPrimitiveIntFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__INT_FEATURE, "0", "100", 100, "100");
	}

	@Test
	public void commitsBoxedIntFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__INT_OBJECT_FEATURE, "", "100", 100, "100");
	}

	@Test
	public void commitsPrimitiveFloatFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__FLOAT_FEATURE, "0.0", "100", 100.0f, "100.0");
	}

	@Test
	public void commitsBoxedFloatFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__FLOAT_OBJECT_FEATURE, "", "100", 100.0f, "100.0");
	}

	@Test
	public void commitsPrimitiveShortFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__SHORT_FEATURE, "0", "100", (short) 100, "100");
	}

	@Test
	public void commitsBoxedShortFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__SHORT_OBJECT_FEATURE, "", "100", (short) 100, "100");
	}

	@Test
	public void commitsPrimitiveByteFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__BYTE_FEATURE, "0", "100", (byte) 100, "100");
	}

	@Test
	public void commitsBoxedByteFromText() {
		assertTextEdit(CLASS_FOR_CONTROLS__BYTE_OBJECT_FEATURE, "", "100", (byte) 100, "100");
	}

	@Test
	public void commitsValidDateFromText() {
		var expected = Date.from(LocalDate.of(2000, 11, 11).atStartOfDay(ZoneId.systemDefault()).toInstant());
		assertTextEdit(CLASS_FOR_CONTROLS__DATE_FEATURE, "", "2000-11-11", expected, expected.toString());
	}

	@Test
	public void commitsEnumFromComboDefaultSelection() {
		var editor = activate(CLASS_FOR_CONTROLS__ENUM_FEATURE);
		assertCellText(row(), 0, "FIRST");
		assertEquals(EnumForControls.FIRST, editor.getValue());

		selectComboChoice(editor, "FIRST", "SECOND");

		assertEquals(EnumForControls.SECOND, model.getEnumFeature());
		assertUpdatedCell(CLASS_FOR_CONTROLS__ENUM_FEATURE, "SECOND");
	}

	@Test
	public void commitsSingleReferenceFromComboDefaultSelection() {
		var candidate = createReferenceChoices();
		var editor = activate(CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME);
		assertCellText(row(), 0, "");
		assertNull(model.getReferenceToClassWithName());

		selectComboChoice(editor, "", CANDIDATE_LABEL);

		assertSame(candidate, model.getReferenceToClassWithName());
		assertUpdatedCell(CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME, CANDIDATE_LABEL);
	}

	@Test
	public void commitsMultipleReferenceSelectionOnDialogAcceptance() {
		var candidate = createReferenceChoices();
		var editor = activate(CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE);
		assertCellText(row(), 0, "");
		assertEquals(List.of(), editor.getValue());

		editReferenceSelection(editor, shell -> {
			addChoice(shell, candidate);
			assertTrue(model.getMultiReferenceFeature().isEmpty());
			pressDialogButton(shell, "OK");
		});

		assertEditingCompleted(viewer, editor);
		assertEquals(List.of(candidate), model.getMultiReferenceFeature());
		assertUpdatedCell(CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE, CANDIDATE_LABEL);
	}

	@Test
	public void discardsReferenceSelectionOnDialogCancellation() {
		var candidate = createReferenceChoices();
		var editor = activate(CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE);

		editReferenceSelection(editor, shell -> {
			addChoice(shell, candidate);
			pressDialogButton(shell, "Cancel");
		});

		assertEquals(List.of(), editor.getValue());
		viewer.cancelEditing();
		assertEditingCompleted(viewer, editor);
		assertTrue(model.getMultiReferenceFeature().isEmpty());
		assertFalse(domain.getCommandStack().canUndo());
	}

	@Test
	public void restoresReferenceListThroughUndoAndRedo() {
		var candidate = createReferenceChoices();
		var editor = activate(CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE);
		editReferenceSelection(editor, shell -> {
			addChoice(shell, candidate);
			pressDialogButton(shell, "OK");
		});

		var stack = domain.getCommandStack();
		assertTrue(stack.canUndo());
		stack.undo();
		assertTrue(model.getMultiReferenceFeature().isEmpty());

		assertTrue(stack.canRedo());
		stack.redo();
		assertEquals(List.of(candidate), model.getMultiReferenceFeature());
	}

	private void assertTextEdit(EStructuralFeature feature, String initial, String input, Object expected,
			String label) {
		var text = activateText(feature, initial);
		text.setText(input);

		applyValidEdit(feature);

		assertEquals(feature.getName(), expected, model.eGet(feature));
		assertUpdatedCell(feature, label);
	}

	private void assertCheckboxEdit(EStructuralFeature feature, Boolean initial, boolean expected) {
		var editor = activate(feature);
		var control = assertAndGetActiveEditorControl(viewer, editor, Composite.class);
		var checkbox = assertAndGetUniqueDescendant(control, Button.class, button -> (button.getStyle() & SWT.CHECK) != 0,
				"checkbox for " + feature.getName());
		assertCellText(row(), 0, initial == null ? "" : initial.toString());
		assertEquals(initial, editor.getValue());
		assertFalse(checkbox.getSelection());
		assertEquals(initial == null, checkbox.getGrayed());

		checkbox.setSelection(true);
		checkbox.notifyListeners(SWT.Selection, new Event());
		applyValidEdit(feature);

		assertEquals(expected, model.eGet(feature));
		assertUpdatedCell(feature, Boolean.toString(expected));
	}

	private void selectComboChoice(CellEditor editor, String initialLabel, String choiceLabel) {
		assertTrue(editor instanceof ExtendedComboBoxCellEditor);
		var combo = assertAndGetActiveEditorControl(viewer, editor, CCombo.class);
		assertEquals(initialLabel, combo.getText());
		var choices = combo.getItems();
		var matches = IntStream.range(0, choices.length).filter(i -> choiceLabel.equals(choices[i])).toArray();
		assertEquals("Choice count for " + choiceLabel, 1, matches.length);
		combo.setListVisible(false);
		combo.select(matches[0]);
		combo.notifyListeners(SWT.DefaultSelection, new Event());
		assertEditingCompleted(viewer, editor);
	}

	private ClassWithName createReferenceChoices() {
		fixtures.createClassWithName(resource, "Other candidate");
		return fixtures.createClassWithName(resource, "Selected candidate");
	}

	private void editReferenceSelection(CellEditor editor, Consumer<Shell> interact) {
		var control = assertAndGetActiveEditorControl(viewer, editor, Composite.class);
		var browse = assertAndGetUniqueDescendant(control, Button.class, button -> "...".equals(button.getText()),
				"reference selection button");
		runWithExpectedDialog(getShell(), 5000, () -> pressButton(browse),
				REFERENCE_DIALOG, interact);
	}

	private Text activateText(EStructuralFeature feature, String initial) {
		var editor = activate(feature);
		var text = assertAndGetActiveEditorControl(viewer, editor, Text.class);
		assertCellText(row(), 0, initial);
		assertEquals(initial, text.getText());
		return text;
	}

	private void applyValidEdit(EStructuralFeature feature) {
		var editor = cellEditorFactory.editor;
		assertTrue("Expected valid input for " + feature.getName(), editor.isValueValid());
		viewer.applyEditorValue();
		assertEditingCompleted(viewer, editor);
	}

	private CellEditor activate(EStructuralFeature feature) {
		injector.getInstance(EditingFeatures.class).feature = feature;
		viewer = injector.getInstance(ViewerFactory.class).createTableViewer(getShell(), SWT.FULL_SELECTION,
				CLASS_FOR_CONTROLS);
		viewer.setInput(resource);
		getShell().open();
		getShell().layout();

		cellEditorFactory.capturing = true;
		try {
			viewer.editElement(model, 0);
			assertEquals("Editors created for " + feature.getName(), 1, cellEditorFactory.created);
			return cellEditorFactory.editor;
		} finally {
			cellEditorFactory.capturing = false;
		}
	}

	private void assertDefaultStringUnchanged() {
		assertEditingCompleted(viewer, cellEditorFactory.editor);
		assertEquals("default", model.getStringFeatureWithDefault());
		assertFalse(model.eIsSet(CLASS_FOR_CONTROLS__STRING_FEATURE_WITH_DEFAULT));
		assertCellText(row(), 0, "default");
	}

	private void assertUpdatedCell(EStructuralFeature feature, String expected) {
		waitUntil(getDisplay(), feature.getName() + " to render as " + expected, 5000,
				() -> expected.equals(row().getText(0)));
	}

	private TableItem row() {
		return assertAndGetUniqueItemByData(viewer.getTable().getItems(), model);
	}

	/**
	 * Configures the production viewer with the single feature under test.
	 *
	 * @author Lorenzo Bettini
	 */
	@Singleton
	public static class EditingFeatures extends TableFeaturesProvider {
		private EStructuralFeature feature;

		@Override
		public List<EStructuralFeature> getFeatures(EClass type) {
			return List.of(feature);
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
			var newEditor = super.createCellEditor(parent, element, feature);
			if (capturing) {
				created++;
				editor = newEditor;
			}
			return newEditor;
		}
	}
}
