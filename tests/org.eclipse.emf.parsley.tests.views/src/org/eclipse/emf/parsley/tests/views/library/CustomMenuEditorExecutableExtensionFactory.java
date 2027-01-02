/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views.library;

import org.eclipse.emf.parsley.EmfParsleyExtensionFactory;
import org.eclipse.emf.parsley.EmfParsleyGuiceModule;
import org.eclipse.emf.parsley.edit.action.EditingMenuBuilder;
import org.eclipse.emf.parsley.tests.views.ViewsActivator;

/**
 * Creates an editor whose popup contains a custom command.
 *
 * @author Lorenzo Bettini
 */
public class CustomMenuEditorExecutableExtensionFactory extends EmfParsleyExtensionFactory {

	@Override
	protected EmfParsleyGuiceModule getModule() {
		return new EmfParsleyGuiceModule(ViewsActivator.getDefault()) {
			@Override
			public Class<? extends EditingMenuBuilder> bindEditingMenuBuilder() {
				return CustomLibraryMenuBuilder.class;
			}
		};
	}
}
