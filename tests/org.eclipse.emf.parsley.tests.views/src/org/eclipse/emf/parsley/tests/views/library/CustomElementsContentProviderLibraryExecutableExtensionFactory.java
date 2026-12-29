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
package org.eclipse.emf.parsley.tests.views.library;

import org.eclipse.emf.parsley.EmfParsleyGuiceModule;
import org.eclipse.emf.parsley.tests.views.ViewsActivator;

/**
 * Creates the contributed Library tree with Book roots.
 *
 * @author Lorenzo Bettini
 */
public class CustomElementsContentProviderLibraryExecutableExtensionFactory
		extends LibrarySaveableViewExecutableExtensionFactory {

	@Override
	protected EmfParsleyGuiceModule getModule() {
		return new CustomElementsContentProviderLibraryModule(ViewsActivator.getDefault());
	}
}
