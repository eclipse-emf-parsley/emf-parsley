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

/**
 * Interface for parameters that we can inject into constructors with our own
 * specific factories; class implementing this interface should also be
 * annotated with {@link FactoryParameter} and must have a no-arg constructor.
 * 
 * @author Lorenzo Bettini - initial API and implementation
 * @since 2.0
 *
 */
public interface InjectableParameter {

}
