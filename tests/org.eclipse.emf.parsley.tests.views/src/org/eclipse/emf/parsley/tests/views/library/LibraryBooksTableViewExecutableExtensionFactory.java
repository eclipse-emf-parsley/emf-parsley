/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views.library;

import org.eclipse.emf.parsley.EmfParsleyExtensionFactory;
import org.eclipse.emf.parsley.EmfParsleyGuiceModule;
import org.eclipse.emf.parsley.config.Configurator;
import org.eclipse.emf.parsley.edit.ui.provider.TableViewerContentProvider;
import org.eclipse.emf.parsley.tests.views.ViewsActivator;

/**
 * Creates the shared Library books table view, configured for books and
 * using {@link CustomLibraryTableViewerContentProvider}.
 *
 * @author Lorenzo Bettini
 */
public class LibraryBooksTableViewExecutableExtensionFactory extends EmfParsleyExtensionFactory {

	@Override
	protected EmfParsleyGuiceModule getModule() {
		return new EmfParsleyGuiceModule(ViewsActivator.getDefault()) {

			@Override
			public Class<? extends Configurator> bindConfigurator() {
				return LibraryTableConfigurator.class;
			}

			@Override
			public Class<? extends TableViewerContentProvider> bindTableViewerContentProvider() {
				return CustomLibraryTableViewerContentProvider.class;
			}

		};
	}

}
