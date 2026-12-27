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
import org.eclipse.emf.parsley.tests.views.ViewsActivator;

/**
 * Creates the contributed saveable Library trees with their fixture bindings.
 *
 * @author Lorenzo Bettini
 */
public class LibrarySaveableViewExecutableExtensionFactory extends EmfParsleyExtensionFactory {

	@Override
	protected EmfParsleyGuiceModule getModule() {
		return new LibrarySaveableViewModule(ViewsActivator.getDefault());
	}
}
