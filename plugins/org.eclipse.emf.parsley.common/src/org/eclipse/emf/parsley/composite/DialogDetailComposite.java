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


import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;

import com.google.inject.Inject;

public class DialogDetailComposite extends AbstractDetailComposite {

	@Inject
	private DialogControlFactory dialogControlFactory;

	/**
	 * @deprecated Use {@link #DialogDetailComposite(Composite, int, int)}
	 */
	@Deprecated
	public DialogDetailComposite(Composite parent, int style) {
		this(parent, style, 2);
	}

	/**
	 * @since 1.3
	 */
	public DialogDetailComposite(Composite parent, int style, int gridColumns) {
		super(parent, style);

		setLayout(new GridLayout(gridColumns, false));
	}

	@Override
	protected void initControlFactory(EditingDomain domain, EObject model) {
		dialogControlFactory.init(domain, model, this);
	}

	@Override
	protected void createControlForFeature(EClass eClass, EStructuralFeature feature) {
		dialogControlFactory.createEditingField(feature);
	}

}
