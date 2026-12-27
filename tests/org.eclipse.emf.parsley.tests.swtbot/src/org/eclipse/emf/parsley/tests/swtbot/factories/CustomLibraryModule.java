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
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.swtbot.factories;

import org.eclipse.emf.parsley.config.Configurator;
import org.eclipse.emf.parsley.tests.swtbot.views.TestConfigurator;
import org.eclipse.emf.parsley.tests.views.library.LibrarySaveableViewModule;
import org.eclipse.ui.plugin.AbstractUIPlugin;

public class CustomLibraryModule extends LibrarySaveableViewModule {

	public CustomLibraryModule(AbstractUIPlugin plugin) {
		super(plugin);
	}

	@Override
	public Class<? extends Configurator> bindConfigurator() {
		return TestConfigurator.class;
	}
}
