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

package org.eclipse.emf.parsley.dialogs;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.composite.CompositeFactory;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.inject.parameters.DialogParameters;
import org.eclipse.emf.parsley.inject.parameters.EObjectParameter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;

import com.google.inject.Inject;

/**
 * @author Lorenzo Bettini - Initial contribution and API
 */
public class DetailFormBasedDialog extends AbstractDetailDialog {

	@Inject
	private CompositeFactory compositeFactory;

	/**
	 * @since 2.0
	 */
	@Inject
	public DetailFormBasedDialog(DialogParameters params, EObjectParameter eObjectParameter) {
		super(params, eObjectParameter);
	}

	/**
	 * @since 2.0
	 */
	@Override
	protected FormDetailComposite createDetailComposite(Composite composite, EObject object, EditingDomain editingDomain) {
		return compositeFactory.createFormDetailComposite(composite, SWT.NONE, object, editingDomain);
	}

}
