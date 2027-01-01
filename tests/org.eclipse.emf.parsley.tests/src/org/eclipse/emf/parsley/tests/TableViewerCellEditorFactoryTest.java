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

import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.common.ui.celleditor.ExtendedComboBoxCellEditor;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.ui.provider.PropertyDescriptor.CheckBoxCellEditor;
import org.eclipse.emf.edit.ui.provider.PropertyDescriptor.EDataTypeCellEditor;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.emf.parsley.viewers.TableViewerCellEditorFactory;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.inject.Inject;

public class TableViewerCellEditorFactoryTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	@Inject
	private TableViewerCellEditorFactory cellEditorFactory;

	@Before
	public void setupFactory() {
		getOrCreateInjector().injectMembers(this);
	}

	@Test
	public void testNotEObject() {
		assertNull(createCellEditor("a string", fixtures.getTestPackage().getClassForControls_BooleanFeature()));
	}

	@Test
	public void testNoPropertyDescriptor() {
		// we simulate the absence of a property description specifying
		// a feature that is not present in the object's EClass
		assertNull(createCellEditor(fixtures.getClassForControlsInstance(), fixtures.getTestPackage().getTestContainer_ClassesForTable()));
	}

	@Test
	public void testReadOnlyFeature() {
		assertNull(createCellEditor(fixtures.getClassForControlsInstance(), fixtures.getTestPackage().getClassForControls_UnchangeableStringFeature()));
	}

	@Test
	public void configuresCheckboxForPrimitiveBoolean() {
		assertCheckboxConfiguration(fixtures.getTestPackage().getClassForControls_BooleanFeature(), false, false);
	}

	@Test
	public void configuresTriStateCheckboxForBoxedBoolean() {
		assertCheckboxConfiguration(fixtures.getTestPackage().getClassForControls_BooleanObjectFeature(), null, true);
	}

	@Test
	public void configuresCheckboxForCustomPrimitiveBoolean() {
		assertCheckboxConfiguration(fixtures.getTestPackage().getClassForControls_BooleanPrimitiveDataTypeFeature(),
				false, false);
	}

	@Test
	public void configuresTriStateCheckboxForCustomBoxedBoolean() {
		assertCheckboxConfiguration(fixtures.getTestPackage().getClassForControls_BooleanDataTypeFeature(), null, true);
	}

	@Test
	public void testEnumFeature() {
		assertClass(
				createCellEditor(fixtures.getClassForControlsInstance(), fixtures.getTestPackage().getClassForControls_EnumFeature()).getClass(),
				ExtendedComboBoxCellEditor.class);
	}

	@Test
	public void testNonBooleanFeature() {
		assertClass(
				createCellEditor(fixtures.getClassForControlsInstance(), fixtures.getTestPackage().getClassForControls_BigIntegerFeature()).getClass(),
				EDataTypeCellEditor.class);
	}

	private CellEditor createCellEditor(Object o, EStructuralFeature feature) {
		return cellEditorFactory.createCellEditor(getShell(), o, feature);
	}

	private void assertClass(Class<?> actual, Class<?> expected) {
		assertEquals(expected.getSimpleName(), actual.getSimpleName());
	}

	private void assertCheckboxConfiguration(EStructuralFeature feature, Boolean value, boolean grayed) {
		var editor = createCellEditor(fixtures.getClassForControlsInstance(), feature);
		assertTrue(editor instanceof CheckBoxCellEditor);
		try {
			editor.setValue(value);
			var checkbox = assertAndGetUniqueDescendant((Composite) editor.getControl(), Button.class,
					button -> (button.getStyle() & SWT.CHECK) != 0, "checkbox for " + feature.getName());
			assertFalse(checkbox.getSelection());
			assertEquals(grayed, checkbox.getGrayed());
		} finally {
			editor.dispose();
		}
	}
}
