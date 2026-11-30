/**
 * <copyright>
 *
 * Copyright (c) 2008, 2013, 2026 itemis AG and others.
 * All rights reserved.   This program and the accompanying materials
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

import org.eclipse.emf.parsley.inject.parameters.CompositeParameter;
import org.eclipse.emf.parsley.inject.parameters.EObjectParameter;
import org.eclipse.emf.parsley.ui.provider.DialogFeatureCaptionProvider;
import org.eclipse.emf.parsley.widgets.DialogWidgetFactory;
import org.eclipse.swt.widgets.Composite;

import com.google.inject.Inject;

/**
 * An implementation specific for dialogs.
 * 
 * @author Lorenzo Bettini - initial API and implementation
 * 
 */
public class DialogControlFactory extends AbstractControlFactory {

	private Composite parent;

	/**
	 * @since 2.0
	 */
	@Inject
	public DialogControlFactory(CompositeParameter compositeParameter, EObjectParameter eObjectParameter) {
		super(eObjectParameter);
		this.parent = compositeParameter.getComposite();
	}

	@Override
	public Composite getParent() {
		return parent;
	}

	/**
	 * @since 2.0
	 */
	@Override
	protected DialogWidgetFactory createWidgetFactory(CompositeFactory factory) {
		return factory.createDialogWidgetFactory(parent);
	}

	/**
	 * @since 2.0
	 */
	@Override
	protected DialogFeatureCaptionProvider createFeatureLabelCaptionProvider(CompositeFactory compositeFactory) {
		return compositeFactory.createFeatureLabelCaptionProvider();
	}
}
