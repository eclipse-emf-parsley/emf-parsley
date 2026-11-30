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
import org.eclipse.swt.layout.GridLayout;

import com.google.inject.Inject;

public class DialogDetailComposite extends AbstractDetailComposite {

	@Inject
	private CompositeFactory compositeFactory;

	/**
	 * @since 2.0
	 */
	@Inject
	public DialogDetailComposite(CompositeParameters compositeParameters, EObjectParameter eObjectParameter) {
		super(compositeParameters, eObjectParameter);

		setLayout(new GridLayout(2, false));
	}

	/**
	 * @since 2.0
	 */
	@Override
	protected DialogControlFactory createControlFactory(EObject object, EditingDomain editingDomain) {
		return compositeFactory.createDialogControlFactory(this, object, editingDomain);
	}

}
