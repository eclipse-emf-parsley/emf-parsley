/**
 * Copyright (c) 2013, 2026 RCP Vision (http://www.rcp-vision.com) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 * 
 * Contributors:
 * Lorenzo Bettini - initial API and implementation
 */
package org.eclipse.emf.parsley.dsl.typing;

import com.google.inject.Inject;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.xtext.common.types.JvmTypeReference;
import org.eclipse.xtext.xbase.typesystem.references.LightweightTypeReference;
import org.eclipse.xtext.xbase.typesystem.references.StandardTypeReferenceOwner;
import org.eclipse.xtext.xbase.typesystem.util.CommonTypeComputationServices;

public class EmfParsleyDslTypeSystem {
	@Inject
	private CommonTypeComputationServices services;

	public boolean isConformant(final EObject context, final Class<?> expected, final JvmTypeReference actual) {
		return toLightweightTypeReference(actual, context).isSubtypeOf(expected);
	}

	public LightweightTypeReference toLightweightTypeReference(final JvmTypeReference typeRef, final EObject context) {
		return newTypeReferenceOwner(context).toLightweightTypeReference(typeRef);
	}

	protected StandardTypeReferenceOwner newTypeReferenceOwner(final EObject context) {
		return new StandardTypeReferenceOwner(services, context);
	}
}
