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

import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME__NAME;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.provider.ItemProviderAdapter;
import org.eclipse.emf.parsley.EmfParsleyJavaGuiceModule;
import org.eclipse.emf.parsley.composite.AbstractControlFactory;
import org.eclipse.emf.parsley.composite.FormControlFactory;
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
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.inject.Inject;
import com.google.inject.Injector;

/**
 * @author Lorenzo Bettini
 */
public class FormDetailCompositeTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	@Inject
	EditingDomain editingDomain;

	private TestableFormDetailComposite formDetailComposite;

	static class TestableFormDetailComposite extends FormDetailComposite {
		/**
		 * public for tests
		 */
		public TestableFormDetailComposite(Composite parent, int style) {
			super(parent, style);
		}

		@Override
		public ScrolledForm getScrolledForm() {
			return super.getScrolledForm();
		}

	}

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

	@Before
	public void setupTestCase() {
		Injector injector = getOrCreateInjector();
		injector.injectMembers(this);
		formDetailComposite = new TestableFormDetailComposite(getShell(), SWT.NONE);
		injector.injectMembers(formDetailComposite);
	}

	@Test
	public void testTitleIsUpdatedOnObjectChange() {
		ClassWithName o = fixtures.getTestFactory().createClassWithName();
		o.setName("Test");
		formDetailComposite.init(o, editingDomain);
		assertEquals("Class With Name Test", formDetailComposite.getScrolledForm().getText());
		syncExecVoid(() -> assertEquals("Test",
				assertAndGetBoundControl(formDetailComposite, Text.class, o, CLASS_WITH_NAME__NAME).getText()));
		o.setName("Changed");
		syncExecVoid(() -> {
			assertEquals("Class With Name Changed", formDetailComposite.getScrolledForm().getText());
			assertEquals("Changed",
					assertAndGetBoundControl(formDetailComposite, Text.class, o, CLASS_WITH_NAME__NAME).getText());
		});
		formDetailComposite.dispose();
	}

	@Test
	public void testTitleIsUpdatedOnObjectChangeWithoutEditingDomain() {
		ClassWithName o = fixtures.getTestFactory().createClassWithName();
		o.setName("Test");
		formDetailComposite.init(o);
		assertEquals("Class With Name Test", formDetailComposite.getScrolledForm().getText());
		o.setName("Changed");
		syncExecVoid(() -> {
			assertEquals("Class With Name Changed", formDetailComposite.getScrolledForm().getText());
		});
		formDetailComposite.dispose();
	}

	@Test
	public void testDisposeWhenInitIsNotCalled() { // NOSONAR: we just ensure it doesn't throw
		Injector injector = getOrCreateInjector();
		FormDetailComposite composite = new FormDetailComposite(getShell(), SWT.NONE);
		injector.injectMembers(composite);
		composite.dispose();
	}

	@Test
	public void testDisposeWhenWidgetIsDisposed() { // NOSONAR: we just ensure it doesn't throw
		Injector injector = getOrCreateInjector();
		FormDetailCompositeWithCustomIsDisposed composite = new FormDetailCompositeWithCustomIsDisposed(getShell(), SWT.NONE);
		injector.injectMembers(composite);
		ClassWithName o = fixtures.getTestFactory().createClassWithName();
		o.setName("Test");
		composite.init(o);
		o.setName("Changed");
		composite.dispose();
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
				var onlyField = assertAndGetUniqueDescendant(form, Control.class,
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

	@Test
	public void stopsObservingModelWhenFormIsDisposed() {
		syncExecInRealmVoid(() -> {
			var owner = fixtures.getClassForControlsInstance();
			var form = getOrCreateInjector().getInstance(FormFactory.class)
					.createFormDetailComposite(getShell(), SWT.NONE);
			form.init(owner);
			assertFalse(modelObservers(owner).isEmpty());

			form.dispose();

			assertEquals(List.of(), modelObservers(owner));
		});
	}

	@Test
	public void stopsObservingModelWhenParentIsDisposed() {
		syncExecInRealmVoid(() -> {
			var owner = fixtures.getClassForControlsInstance();
			var parent = new Composite(getShell(), SWT.NONE);
			var form = getOrCreateInjector().getInstance(FormFactory.class)
					.createFormDetailComposite(parent, SWT.NONE);
			form.init(owner);
			assertFalse(modelObservers(owner).isEmpty());

			parent.dispose();

			assertEquals(List.of(), modelObservers(owner));
		});
	}

	@Test
	public void disposingFormKeepsBindingsOfOtherFormWithSameFactory() {
		syncExecInRealmVoid(() -> {
			var injector = getOrCreateInjector();
			var sharedFactory = injector.getInstance(FormControlFactory.class);
			var formFactory = injector.getInstance(FormFactory.class);
			var owner = fixtures.getTestFactory().createClassWithName();
			var disposedForm = formFactory.createFormDetailComposite(getShell(), SWT.NONE);
			disposedForm.setFormControlFactory(sharedFactory);
			disposedForm.init(owner);
			var otherForm = formFactory.createFormDetailComposite(getShell(), SWT.NONE);
			otherForm.setFormControlFactory(sharedFactory);
			otherForm.init(owner);

			disposedForm.dispose();
			owner.setName("Changed");

			assertEquals("Changed",
					assertAndGetBoundControl(otherForm, Text.class, owner, CLASS_WITH_NAME__NAME).getText());
		});
	}

	/**
	 * Returns the adapters that observe the object for a form. Item providers are
	 * excluded, because they belong to the adapter factory of the label provider.
	 */
	static List<Adapter> modelObservers(EObject object) {
		return object.eAdapters().stream()
				.filter(adapter -> !(adapter instanceof ItemProviderAdapter))
				.toList();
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
