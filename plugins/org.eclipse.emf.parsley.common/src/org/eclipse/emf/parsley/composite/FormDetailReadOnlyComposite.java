/*******************************************************************************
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
 *******************************************************************************/
package org.eclipse.emf.parsley.composite;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.inject.parameters.CompositeParameters;
import org.eclipse.emf.parsley.inject.parameters.EObjectParameter;

import com.google.inject.Inject;

/**
 * A version of the form where all controls are by default readonly
 * controls.
 *
 * @author Lorenzo Bettini - Initial contribution and API
 *
 */
public class FormDetailReadOnlyComposite extends FormDetailComposite {

	/**
	 * @since 2.0
	 */
	@Inject
	public FormDetailReadOnlyComposite(CompositeParameters compositeParameters, EObjectParameter eObjectParameter) {
		super(compositeParameters, eObjectParameter);
	}

	@Override
	protected FormControlFactory createControlFactory(EObject object, EditingDomain editingDomain) {
		FormControlFactory formControlFactory = super.createControlFactory(object, editingDomain);
		formControlFactory.setReadonly(true);
		return formControlFactory;
	}
}
