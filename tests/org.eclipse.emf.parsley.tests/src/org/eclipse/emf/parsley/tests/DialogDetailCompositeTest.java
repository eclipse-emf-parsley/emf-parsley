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
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME__NAME;
import static org.junit.Assert.assertEquals;

import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.composite.DialogDetailComposite;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.inject.Inject;
import com.google.inject.Injector;

/**
 * @author Lorenzo Bettini
 */
public class DialogDetailCompositeTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	@Inject
	private EditingDomain editingDomain;

	private DialogDetailComposite dialogDetailComposite;

	@Before
	public void setupTestCase() {
		Injector injector = getOrCreateInjector();
		injector.injectMembers(this);
		dialogDetailComposite = new DialogDetailComposite(getShell(), SWT.NONE);
		injector.injectMembers(dialogDetailComposite);
	}

	@Test
	public void testInitWithEditingDomain() { // NOSONAR: we just ensure it doesn't throw
		ClassWithName o = fixtures.getTestFactory().createClassWithName();
		o.setName("Test");
		dialogDetailComposite.init(o, editingDomain);
	}

	@Test
	public void testInitWithoutEditingDomain() { // NOSONAR: we just ensure it doesn't throw
		ClassWithName o = fixtures.getTestFactory().createClassWithName();
		o.setName("Test");
		dialogDetailComposite.init(o);
	}

	@Test
	public void createsCaptionedFieldForConfiguredFeature() {
		syncExecInRealmVoid(() -> {
			var model = fixtures.createClassWithName("Test");

			dialogDetailComposite.init(model, editingDomain);

			assertAndGetUniqueDescendant(dialogDetailComposite, Label.class,
					label -> "Name".equals(label.getText()), "caption of the name field");
			assertEquals("Test", assertAndGetBoundControl(dialogDetailComposite, Text.class, model,
					CLASS_WITH_NAME__NAME).getText());
		});
	}

}
