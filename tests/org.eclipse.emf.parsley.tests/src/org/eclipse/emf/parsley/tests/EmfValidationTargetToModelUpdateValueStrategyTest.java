/*******************************************************************************
 * Copyright (c) 2016, 2026 RCP Vision (http://www.rcp-vision.com) and others.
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.databinding.Binding;
import org.eclipse.core.databinding.observable.value.IObservableValue;
import org.eclipse.core.databinding.observable.value.WritableValue;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.emf.databinding.EMFDataBindingContext;
import org.eclipse.emf.databinding.EMFProperties;
import org.eclipse.emf.databinding.edit.EMFEditProperties;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.internal.databinding.DatabindingValidationUtil;
import org.eclipse.emf.parsley.internal.databinding.EmfValidationTargetToModelUpdateValueStrategy;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForDefaultValidation;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForValidation;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.emf.parsley.util.DatabindingUtil;
import org.eclipse.jface.databinding.swt.ISWTObservableValue;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Text;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.inject.Inject;

/**
 * This verifies that our custom databinding update value strategy does not interfere
 * with model updates.
 * 
 * @author Lorenzo Bettini
 */
public class EmfValidationTargetToModelUpdateValueStrategyTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	@Inject
	private EditingDomain editingDomain;

	@Inject
	private DatabindingValidationUtil databindingValidationUtil;

	private EMFDataBindingContext edbc;

	@Before
	public void setupFields() {
		getOrCreateInjector().injectMembers(this);
		edbc = new EMFDataBindingContext();
	}

	@Test
	public void testUpdateModelWithErrors() {
		// error: notEmpty must be set
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		final Text text = new Text(getShell(), SWT.NONE);
		initializeDatabindingText(o, text, fixtures.getTestPackage().getClassForDefaultValidation_NotEmpty());
		assertText(text, "");
		o.setNotEmpty("test");
		assertText(text, "test");
	}

	@Test
	public void testUpdateModelWithIssuesNotErrors() {
		final ClassForValidation o = fixtures.getTestFactory().createClassForValidation();
		o.setNotEmpty("a"); // this issues a warning
		final Text text = new Text(getShell(), SWT.NONE);
		initializeDatabindingText(o, text, fixtures.getTestPackage().getClassForValidation_NotEmpty());
		assertText(text, "a");
		o.setNotEmpty("test");
		assertText(text, "test");
	}

	@Test
	public void testUpdateTargetWithStringUpdatesModel() {
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		final Text text = new Text(getShell(), SWT.NONE);
		initializeDatabindingText(o, text, fixtures.getTestPackage().getClassForDefaultValidation_NotEmpty());
		assertText(text, "");
		modifyText(text, "test");
		assertEquals("test", o.getNotEmpty());
	}

	@Test
	public void testUpdateTargetWithEmptyStringUpdatesModelWithNull() {
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		o.setNotEmpty("test");
		final Text text = new Text(getShell(), SWT.NONE);
		initializeDatabindingText(o, text, fixtures.getTestPackage().getClassForDefaultValidation_NotEmpty());
		assertText(text, "test");
		modifyText(text, "");
		assertNull(o.getNotEmpty());
	}

	@Test
	public void testUpdateTargetWithValidInteger() {
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		o.setIntegerAttribute(10);
		final Text text = new Text(getShell(), SWT.NONE);
		initializeDatabindingText(o, text, fixtures.getTestPackage().getClassForDefaultValidation_IntegerAttribute());
		assertText(text, "10");
		modifyText(text, "100");
		assertEquals(100, o.getIntegerAttribute());
	}

	@Test
	public void testUpdateTargetWithNonValidInteger() {
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		o.setIntegerAttribute(10);
		final Text text = new Text(getShell(), SWT.NONE);
		initializeDatabindingText(o, text, fixtures.getTestPackage().getClassForDefaultValidation_IntegerAttribute());
		assertText(text, "10");
		modifyText(text, "Z");
		assertEquals(10, o.getIntegerAttribute());
	}

	@Test
	public void testUpdateTargetWithReference() {
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		final ClassWithName classWithName = fixtures.getTestFactory().createClassWithName();
		classWithName.setName("Test");
		o.setNotNullReference(classWithName);
		final Combo control = new Combo(getShell(), SWT.NONE);
		initializeDatabindingCombo(o, control, fixtures.getTestPackage().getClassForDefaultValidation_NotNullReference());
		assertEquals("Test", o.getNotNullReference().getName());
	}

	@Test
	public void testFailedWriteIsReportedByBinding() {
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		final ClassWithName original = fixtures.getTestFactory().createClassWithName();
		final ClassWithName replacement = fixtures.getTestFactory().createClassWithName();
		o.setNotNullReference(original);
		final WritableValue<Object> target = new WritableValue<>();
		final Binding binding = bindWithoutEditingDomain(
			fixtures.getTestPackage().getClassForDefaultValidation_NotNullReference(), o, target);
		assertTrue(bindingStatus(binding).isOK());

		target.setValue("not a ClassWithName");

		assertSame(original, o.getNotNullReference());
		assertEquals(IStatus.ERROR, bindingStatus(binding).getSeverity());
		assertTrue(bindingStatus(binding).getException() instanceof ClassCastException);

		target.setValue(replacement);

		assertSame(replacement, o.getNotNullReference());
		assertTrue(bindingStatus(binding).isOK());
	}

	@Test
	public void testSuccessfulWriteReportsValidationError() {
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		o.setNotNullReference(fixtures.getTestFactory().createClassWithName());
		final WritableValue<Object> target = new WritableValue<>();
		final Binding binding = bindWithoutEditingDomain(
			fixtures.getTestPackage().getClassForDefaultValidation_NotNullReference(), o, target);

		target.setValue(null);

		assertNull(o.getNotNullReference());
		assertEquals(IStatus.ERROR, bindingStatus(binding).getSeverity());
		assertNull(bindingStatus(binding).getException());
	}

	@Test
	public void testWhenConverterIsNull() {
		final EmfValidationTargetToModelUpdateValueStrategy targetToModelUpdateValueStrategy =
			new EmfValidationTargetToModelUpdateValueStrategy(
				null, null, databindingValidationUtil);
		final ClassForDefaultValidation o = fixtures.getTestFactory().createClassForDefaultValidation();
		final Object converted = targetToModelUpdateValueStrategy.convert(o);
		assertSame(o, converted);
	}

	private void initializeDatabindingText(EObject o, Control control, EStructuralFeature feature) {
		final ISWTObservableValue<?> target = DatabindingUtil.observeText(control, SWT.Modify);
		initializeDatabindingInternal(feature, o, target);
	}

	private void initializeDatabindingCombo(EObject o, Control control, EStructuralFeature feature) {
		final ISWTObservableValue<?> target = DatabindingUtil.observeSelection(control);
		initializeDatabindingInternal(feature, o, target);
	}

	@SuppressWarnings("unchecked")
	private Binding initializeDatabindingInternal(EStructuralFeature feature, EObject o, ISWTObservableValue<?> target) {
		return bindTarget(target, EMFEditProperties.value(editingDomain, feature).observe(o), o, feature);
	}

	/**
	 * Without an editing domain, a failed write throws in the observable. A command
	 * stack does not report a rejected or failed command to the observable.
	 */
	@SuppressWarnings("unchecked")
	private Binding bindWithoutEditingDomain(EStructuralFeature feature, EObject o, IObservableValue<?> target) {
		return bindTarget(target, EMFProperties.value(feature).observe(o), o, feature);
	}

	private static IStatus bindingStatus(Binding binding) {
		return binding.getValidationStatus().getValue();
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	private Binding bindTarget(IObservableValue target, IObservableValue source, EObject o, EStructuralFeature feature) {
		final var targetToModelUpdateValueStrategy =
			new EmfValidationTargetToModelUpdateValueStrategy(
				o, feature, databindingValidationUtil);
		
		return edbc.bindValue(
			target, source, targetToModelUpdateValueStrategy,
				null);
	}
}
