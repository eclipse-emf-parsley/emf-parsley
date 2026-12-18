/*******************************************************************************
 * Copyright (c) 2015, 2026 RCP Vision (http://www.rcp-vision.com) and others.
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
package org.eclipse.emf.parsley.tests.swtbot.factories;

import org.eclipse.emf.parsley.EmfParsleyGuiceModule;
import org.eclipse.emf.parsley.edit.action.EditingMenuBuilder;
import org.eclipse.emf.parsley.tests.swtbot.menu.CustomLibraryMenuBuilder;
import org.eclipse.emf.parsley.tests.swtbot.EmfParsleyGuiceModuleWithConfigurator;
import org.eclipse.emf.parsley.tests.swtbot.activator.EmfParsleySwtBotTestsActivator;

/**
 * Uses a custom menu builder
 * 
 * @author Lorenzo Bettini
 * 
 */
public class CustomMenuBuilderLibraryExecutableExtensionFactory extends
		EmfParsleyTestsExecutableExtensionFactory {

	@Override
	protected EmfParsleyGuiceModule getModule() {
		return new EmfParsleyGuiceModuleWithConfigurator(EmfParsleySwtBotTestsActivator.getDefault()) {

			@Override
			public Class<? extends EditingMenuBuilder> bindEditingMenuBuilder() {
				return CustomLibraryMenuBuilder.class;
			}

		};
	}

}
