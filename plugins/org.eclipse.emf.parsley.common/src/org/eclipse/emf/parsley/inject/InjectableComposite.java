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
package org.eclipse.emf.parsley.inject;

import org.eclipse.emf.parsley.inject.parameters.CompositeParameters;
import org.eclipse.swt.widgets.Composite;

import com.google.inject.Inject;

/**
 * A facility base class for {@link Composite} instances that are meant to be
 * created via injection.
 * 
 * @author Lorenzo Bettini
 * @since 2.0
 *
 */
public class InjectableComposite extends Composite {

	@Inject
	public InjectableComposite(CompositeParameters params) {
		super(params.getParent(), params.getStyle());
	}

}
