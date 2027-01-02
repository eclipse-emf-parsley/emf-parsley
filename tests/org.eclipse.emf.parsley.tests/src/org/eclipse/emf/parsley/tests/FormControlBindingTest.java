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

import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectComboItem;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.composite.FormControlFactory;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForControls;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.forms.widgets.FormToolkit;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

/**
 * Exercises bindings on controls created by the form control factory.
 *
 * @author Lorenzo Bettini
 */
public class FormControlBindingTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	private EditingDomain domain;
	private ClassForControls owner;
	private FormToolkit toolkit;
	private FormControlFactory factory;

	@Before
	public void createFactory() {
		var injector = getOrCreateInjector();
		domain = injector.getInstance(EditingDomain.class);
		var resource = fixtures.createResourceInResouceSet(domain.getResourceSet());
		resource.setURI(URI.createURI("memory:/form-control-binding.xmi"));
		owner = fixtures.getClassForControlsInstance();
		resource.getContents().add(owner);
		factory = new FormControlFactory();
		initialize(factory, owner);
		toolkit = factory.getToolkit();
	}

	@Override
	protected EditingDomain getEditingDomain() {
		return domain;
	}

	@After
	public void disposeFactoryAndToolkit() {
		syncExecInRealm(() -> {
			try {
				if (factory != null) {
					factory.dispose();
				}
			} finally {
				if (toolkit != null) {
					toolkit.dispose();
				}
			}
			return null;
		});
	}

	@Test
	public void clearsOptionalReferenceFromBlankComboItem() {
		syncExecInRealm(() -> {
			var candidate = fixtures.createClassWithName(owner.eResource(), "Candidate");
			owner.setReferenceToClassWithName(candidate);
			var combo = (Combo) factory.create(CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME);
			assertSame(candidate, owner.getReferenceToClassWithName());
			assertEquals("Class With Name Candidate", combo.getText());

			selectComboItem(combo, "");

			assertNull(owner.getReferenceToClassWithName());
			return null;
		});
	}

	@Test
	public void clearsOptionalReferenceFromBlankComboItemWithoutEditingDomain() {
		syncExecInRealmVoid(() -> {
			var candidate = fixtures.createClassWithName(owner.eResource(), "Candidate");
			owner.setReferenceToClassWithName(candidate);
			factory.init(null, owner, getShell(), toolkit);
			var combo = (Combo) factory.create(CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME);
			assertEquals("Class With Name Candidate", combo.getText());

			selectComboItem(combo, "");

			assertNull(owner.getReferenceToClassWithName());
		});
	}

	@Test
	public void unsetsUnsettableReferenceFromBlankComboItem() {
		assertBlankComboItemUnsetsReference(domain);
	}

	@Test
	public void unsetsUnsettableReferenceFromBlankComboItemWithoutEditingDomain() {
		assertBlankComboItemUnsetsReference(null);
	}

	/**
	 * An unsettable reference distinguishes an explicit null from an unset value.
	 */
	private void assertBlankComboItemUnsetsReference(EditingDomain editingDomain) {
		syncExecInRealmVoid(() -> {
			var reference = createUnsettableReference();
			var unsettableOwner = EcoreUtil.create(reference.getEContainingClass());
			owner.eResource().getContents().add(unsettableOwner);
			unsettableOwner.eSet(reference, fixtures.createClassWithName(owner.eResource(), "Candidate"));
			factory.init(editingDomain, unsettableOwner, getShell(), toolkit);
			var combo = (Combo) factory.create(reference);
			assertEquals("Class With Name Candidate", combo.getText());

			selectComboItem(combo, "");

			assertNull(unsettableOwner.eGet(reference));
			assertFalse(unsettableOwner.eIsSet(reference));
		});
	}

	private static EReference createUnsettableReference() {
		var ecoreFactory = EcoreFactory.eINSTANCE;
		var reference = ecoreFactory.createEReference();
		reference.setName("unsettableReference");
		reference.setEType(CLASS_WITH_NAME);
		reference.setUnsettable(true);
		var ownerClass = ecoreFactory.createEClass();
		ownerClass.setName("UnsettableOwner");
		ownerClass.getEStructuralFeatures().add(reference);
		var ownerPackage = ecoreFactory.createEPackage();
		ownerPackage.setName("unsettable");
		ownerPackage.setNsPrefix("unsettable");
		ownerPackage.setNsURI("http://unsettable");
		ownerPackage.getEClassifiers().add(ownerClass);
		return reference;
	}

	@Test
	public void stopsUpdatingControlAfterFactoryDisposal() {
		syncExecInRealm(() -> {
			owner.setStringFeature("Initial");
			var text = (Text) factory.create(CLASS_FOR_CONTROLS__STRING_FEATURE);
			owner.setStringFeature("Bound update");
			assertEquals("Bound update", text.getText());

			factory.dispose();
			factory = null;
			owner.setStringFeature("After disposal");

			assertEquals("Bound update", text.getText());
			return null;
		});
	}
}
