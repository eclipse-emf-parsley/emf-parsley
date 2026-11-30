/*******************************************************************************
 * Copyright (c) 2018 RCP Vision (http://www.rcp-vision.com) and others.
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

import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.parsley.composite.CompositeFactory;
import org.eclipse.emf.parsley.composite.TableFormComposite;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.swt.SWT;
import org.junit.Before;
import org.junit.Test;

/**
 * Make sure we can instantiate all our composites via dependency injection.
 */
public class TableFormCompositeTest extends AbstractEmfParsleyApplicationTest {

	private TableFormComposite tableFormComposite;

	private final org.eclipse.emf.ecore.EClass type = EcorePackage.eINSTANCE.getEObject();

	@Before
	public void setupComposite() {
		var injector = getOrCreateInjector();
		tableFormComposite = injector
			.getInstance(CompositeFactory.class)
			.createTableFormComposite(getShell(), SWT.NONE, type);
	}

	@Test
	public void testUpdateWithNullObject() {
		tableFormComposite.update(null);
		assertNull(tableFormComposite.getViewer().getInput());
	}

	@Test
	public void testUpdateWithObject() {
		var arg = new Object();
		tableFormComposite.update(arg);
		assertSame(arg, tableFormComposite.getViewer().getInput());
	}
}
