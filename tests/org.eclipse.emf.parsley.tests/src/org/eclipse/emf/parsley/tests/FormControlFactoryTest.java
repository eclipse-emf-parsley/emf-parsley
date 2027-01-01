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

import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE;
import static org.junit.Assert.assertNotNull;

import org.eclipse.emf.parsley.composite.FormControlFactory;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

public class FormControlFactoryTest extends DialogControlFactoryTest {
	
	@Override
	protected FormControlFactory createAndInitializeFactory() {
		FormControlFactory formControlFactory = new FormControlFactory();
		initialize(formControlFactory, classForControlsInstance);
		return formControlFactory;
	}

	@Test
	public void initializesFormToolkit() {
		assertNotNull(((FormControlFactory) factory).getToolkit());
	}

	@Test
	public void createsCaptionAndBoundControlForEditingField() {
		syncExecInRealm(() -> {
			factory.createEditingField(CLASS_FOR_CONTROLS__STRING_FEATURE);

			assertAndGetUniqueDescendant(getShell(), Label.class, label -> "String Feature".equals(label.getText()),
					"string feature caption");
			assertAndGetBoundControl(getShell(), Text.class, classForControlsInstance, CLASS_FOR_CONTROLS__STRING_FEATURE);
			return null;
		});
	}
}
