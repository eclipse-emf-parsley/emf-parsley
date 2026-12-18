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

import static org.junit.Assert.assertNotNull;

import org.eclipse.emf.parsley.composite.FormControlFactory;
import org.junit.Test;

public class FormControlFactoryTest extends DialogControlFactoryTest {
	
	@Override
	protected FormControlFactory createAndInitializeFactory() {
		FormControlFactory formControlFactory = new FormControlFactory();
		initialize(formControlFactory, classForControlsInstance);
		return formControlFactory;
	}

	@Test
	public void testToolkit() {
		assertNotNull(((FormControlFactory) factory).getToolkit());
	}
}
