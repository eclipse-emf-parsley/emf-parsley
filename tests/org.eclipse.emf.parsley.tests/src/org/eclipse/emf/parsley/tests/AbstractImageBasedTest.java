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

import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.runtime.ui.IImageHelper;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.swt.graphics.Image;
import org.eclipse.xtext.xbase.lib.Extension;
import org.junit.Rule;

public abstract class AbstractImageBasedTest extends AbstractEmfParsleyApplicationTest {

	public static final String TEST_IMAGE = "test_image.png";

	@Rule
	@Extension
	public EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	protected AdapterFactoryLabelProvider getDelegateLabelProvider() {
		return getOrCreateInjector().getInstance(AdapterFactoryLabelProvider.class);
	}

	protected IImageHelper getImageHelper() {
		return getOrCreateInjector().getInstance(IImageHelper.class);
	}

	protected Image loadTestImage() {
		return getImageHelper().getImage(TEST_IMAGE);
	}

}
