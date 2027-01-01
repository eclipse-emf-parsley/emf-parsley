/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.ecore.EcorePackage.Literals.ENAMED_ELEMENT__NAME;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.parsley.composite.DialogControlFactory;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Checks scoped lookup using real factory bindings on lightweight Ecore objects.
 *
 * @author Lorenzo Bettini
 */
public class BoundControlLookupTest extends AbstractEmfParsleyApplicationTest {

	@Test
	public void findsOnlyTheScopedBindingRegardlessOfWidgetState() {
		syncExecInRealm(() -> {
			var scope = new Composite(getShell(), SWT.NONE);
			var owner = EcoreFactory.eINSTANCE.createEClass();
			var factory = factory(owner, new Composite(scope, SWT.NONE));
			var outside = factory(owner, getShell());
			try {
				outside.create(ENAMED_ELEMENT__NAME);
				var text = (Text) factory.create(ENAMED_ELEMENT__NAME);
				text.setEditable(false);
				text.setEnabled(false);
				text.setVisible(false);
				assertSame(text, assertAndGetBoundControl(scope, Text.class, owner, ENAMED_ELEMENT__NAME));
			} finally {
				outside.dispose();
				factory.dispose();
			}
			return null;
		});
	}

	@Test
	public void reportsMissingAmbiguousAndInvalidBindingKeys() {
		syncExecInRealm(() -> {
			var scope = new Composite(getShell(), SWT.NONE);
			var owner = EcoreFactory.eINSTANCE.createEClass();
			var factory = factory(owner, scope);
			try {
				new Text(scope, SWT.NONE);
				assertFailure("bound-control owner",
						() -> assertAndGetBoundControl(scope, Text.class, null, ENAMED_ELEMENT__NAME));
				assertFailure("bound-control feature",
						() -> assertAndGetBoundControl(scope, Text.class, owner, null));
				assertFailure("expected:<1> but was:<0>",
						() -> assertAndGetBoundControl(scope, Text.class, owner, ENAMED_ELEMENT__NAME));
				factory.create(ENAMED_ELEMENT__NAME);
				var otherOwner = EcoreFactory.eINSTANCE.createEClass();
				var otherFeature = EcoreFactory.eINSTANCE.createEAttribute();
				otherFeature.setName(ENAMED_ELEMENT__NAME.getName());
				assertFailure("expected:<1> but was:<0>",
						() -> assertAndGetBoundControl(scope, Text.class, otherOwner, ENAMED_ELEMENT__NAME));
				assertFailure("expected:<1> but was:<0>",
						() -> assertAndGetBoundControl(scope, Text.class, owner, otherFeature));
				factory.create(ENAMED_ELEMENT__NAME);
				assertFailure("expected:<1> but was:<2>",
						() -> assertAndGetBoundControl(scope, Text.class, owner, ENAMED_ELEMENT__NAME));
			} finally {
				factory.dispose();
			}
			return null;
		});
	}

	private DialogControlFactory factory(EClass owner, Composite parent) {
		var factory = getOrCreateInjector().getInstance(DialogControlFactory.class);
		factory.init(null, owner, parent);
		return factory;
	}

	private static void assertFailure(String message, Runnable lookup) {
		var failure = assertThrows(AssertionError.class, lookup::run);
		assertTrue(failure.getMessage(), failure.getMessage().contains(message));
	}
}
