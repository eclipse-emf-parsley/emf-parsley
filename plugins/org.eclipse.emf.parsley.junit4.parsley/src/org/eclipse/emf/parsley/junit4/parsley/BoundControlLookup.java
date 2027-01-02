/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.parsley;

import static org.eclipse.emf.parsley.composite.AbstractControlFactory.EOBJECT_KEY;
import static org.eclipse.emf.parsley.composite.AbstractControlFactory.ESTRUCTURALFEATURE_KEY;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.junit.Assert.assertNotNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;

/**
 * Scoped assertion for controls tagged by the Parsley control factory.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class BoundControlLookup {

	private BoundControlLookup() {
	}

	/**
	 * Checks that exactly one typed descendant has factory metadata identifying
	 * the supplied owner and feature by identity. Call on the root's SWT thread.
	 * Visibility, enabled state and editability do not affect the lookup.
	 *
	 * @param <C> expected control type
	 * @param root live search scope
	 * @param type expected descendant type
	 * @param owner non-null bound object
	 * @param feature non-null bound feature
	 * @return the unique matching live descendant
	 * @throws AssertionError if the owner or feature is null, the scope is
	 *         missing or disposed, the thread is wrong, or there is no unique match
	 */
	public static <C extends Control> C assertAndGetBoundControl(Composite root, Class<C> type,
			EObject owner, EStructuralFeature feature) {
		assertNotNull("Expected a bound-control owner", owner);
		assertNotNull("Expected a bound-control feature", feature);
		return assertAndGetUniqueDescendant(root, type, control ->
				control.getData(EOBJECT_KEY) == owner && control.getData(ESTRUCTURALFEATURE_KEY) == feature,
				"binding " + owner.eClass().getName() + "." + feature.getName()
						+ " (owner " + owner + ", feature " + feature + ")");
	}
}
