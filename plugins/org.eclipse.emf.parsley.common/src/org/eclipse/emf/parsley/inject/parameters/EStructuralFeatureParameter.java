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
 * Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.inject.parameters;

import org.eclipse.emf.ecore.EStructuralFeature;

import com.google.inject.Inject;

/**
 * A wrapper class for parameters for an {@link EStructuralFeature} that can be
 * used in a constructor annotated with {@link Inject}.
 * 
 * @author Lorenzo Bettini
 * @since 2.0
 *
 */
@FactoryParameter
public class EStructuralFeatureParameter extends GenericInjectableParameter<EStructuralFeature> {

	public EStructuralFeatureParameter() {
		// required by Guice
	}

	public EStructuralFeatureParameter(EStructuralFeature eStructuralFeature) {
		super(eStructuralFeature);
	}

	public final EStructuralFeature getEStructuralFeature() {
		return getWrapped();
	}
}
