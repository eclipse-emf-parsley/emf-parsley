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

import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME__NAME;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.EmfParsleyJavaGuiceModule;
import org.eclipse.emf.parsley.composite.AbstractControlFactory;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.FormFactory;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.emf.parsley.ui.provider.FeaturesProvider;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.forms.widgets.ScrolledForm;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Lorenzo Bettini
 */
public class FormDetailCompositeTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	/**
	 * For testing the case when isDisposed returns true while the form title
	 * adapter gets a notifyChanged
	 */
	static class FormDetailCompositeWithCustomIsDisposed extends FormDetailComposite {
		private boolean constructorCalled = false;

		public FormDetailCompositeWithCustomIsDisposed(Composite parent, int style) {
			super(parent, style);
			// during the constructor, isDisposed is called and during
			// the constructor isDisposed must NOT return true
			constructorCalled = true;
		}

		@Override
		public boolean isDisposed() {
			if (!constructorCalled)
				return super.isDisposed();
			else
				return true;
		}

	}

	@Test
	public void updatesTitleWhenModelChangesInEditingDomain() {
		syncExecInRealm(() -> {
			var injector = getOrCreateInjector();
			var owner = fixtures.createClassWithName("Initial");
			var form = createDetailForm();
			try {
				form.init(owner, injector.getInstance(EditingDomain.class));

				assertTitleUpdates(form, owner);
			} finally {
				form.dispose();
			}
			return null;
		});
	}

	@Test
	public void updatesTitleWhenModelChangesWithoutEditingDomain() {
		syncExecInRealm(() -> {
			var owner = fixtures.createClassWithName("Initial");
			var form = createDetailForm();
			try {
				form.init(owner);

				assertTitleUpdates(form, owner);
			} finally {
				form.dispose();
			}
			return null;
		});
	}

	@Test
	public void updatesBoundTextWhenModelChanges() {
		syncExecInRealm(() -> {
			var injector = getOrCreateInjector();
			var owner = fixtures.createClassWithName("Initial");
			var form = createDetailForm();
			try {
				form.init(owner, injector.getInstance(EditingDomain.class));
				var text = requireBoundControl(form, Text.class, owner, CLASS_WITH_NAME__NAME);
				assertEquals("Initial", text.getText());

				owner.setName("Changed");

				assertEquals("Changed", text.getText());
			} finally {
				form.dispose();
			}
			return null;
		});
	}

	@Test
	public void disposesBeforeInitialization() { // NOSONAR: we just ensure it doesn't throw
		syncExecInRealm(() -> {
			createDetailForm().dispose();
			return null;
		});
	}

	@Test
	public void disposesWhenWidgetReportsDisposed() { // NOSONAR: we just ensure it doesn't throw
		syncExecInRealm(() -> {
			var form = injectMembers(new FormDetailCompositeWithCustomIsDisposed(getShell(), SWT.NONE));
			form.init(fixtures.createClassWithName("Initial"));
			form.dispose();
			return null;
		});
	}

	private FormDetailComposite createDetailForm() {
		return getOrCreateInjector().getInstance(FormFactory.class).createFormDetailComposite(getShell(), SWT.NONE);
	}

	private static void assertTitleUpdates(FormDetailComposite form, ClassWithName owner) {
		var scrolled = requireUniqueDescendant(form, ScrolledForm.class, candidate -> true, "detail form title");
		assertEquals("Class With Name Initial", scrolled.getText());

		owner.setName("Changed");

		assertEquals("Class With Name Changed", scrolled.getText());
	}

	@Test
	public void createsFieldsForConfiguredFeatures() {
		syncExecInRealm(() -> {
			var injector = createInjector(new EmfParsleyJavaGuiceModule() {
				@Override
				public Class<? extends FeaturesProvider> bindFeaturesProvider() {
					return SingleFieldFeatures.class;
				}
			});
			var owner = fixtures.getClassForControlsInstance();
			var form = injector.getInstance(FormFactory.class).createFormDetailComposite(getShell(), SWT.NONE);
			try {
				form.init(owner);
				var onlyField = requireUniqueDescendant(form, Control.class,
						control -> control.getData(AbstractControlFactory.EOBJECT_KEY) == owner,
						"configured field for the form owner");
				assertTrue(onlyField instanceof Text);
				assertSame(CLASS_FOR_CONTROLS__STRING_FEATURE,
						onlyField.getData(AbstractControlFactory.ESTRUCTURALFEATURE_KEY));
			} finally {
				form.dispose();
			}
			return null;
		});
	}

	/**
	 * Supplies the form fixture with one configured feature.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class SingleFieldFeatures extends FeaturesProvider {
		@Override
		protected void buildMap(EClassToEStructuralFeatureMap map) {
			map.mapTo(CLASS_FOR_CONTROLS, CLASS_FOR_CONTROLS__STRING_FEATURE);
		}
	}
}
