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

import com.google.inject.Inject;

/**
 * A generic wrapper for an parameter that can be used in a constructor
 * annotated with {@link Inject} that should be created only through one of our
 * factories.
 * 
 * @author Lorenzo Bettini
 * @since 2.0
 *
 */
@FactoryParameter
public class GenericInjectableParameter<T> implements InjectableParameter {
	private T wrapped;

	public GenericInjectableParameter() {
		// required by Guice
	}

	public GenericInjectableParameter(T wrapped) {
		this.wrapped = wrapped;
	}

	public final T getWrapped() {
		return wrapped;
	}
}
