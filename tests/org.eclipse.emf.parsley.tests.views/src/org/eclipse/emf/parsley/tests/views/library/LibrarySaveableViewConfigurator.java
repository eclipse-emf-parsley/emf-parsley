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

import org.eclipse.emf.common.util.URI;

/**
 * Configures the shared Library views to use the imported workspace model.
 *
 * @author Lorenzo Bettini
 */
public class LibrarySaveableViewConfigurator extends LibraryTableConfigurator {

	private static final URI RESOURCE_URI = URI.createPlatformResourceURI(
			LibraryFixtures.PROJECT_NAME + "/" + LibraryFixtures.MODEL_FILENAME, true);

	/**
	 * Supplies the resource URI when the saveable Library tree opens.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the Library fixture in the test workspace
	 */
	public URI resourceURI(TestSaveableTreeView requestor) {
		return RESOURCE_URI;
	}

	/**
	 * Supplies the resource URI when the Library tree with explicit columns opens.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the Library fixture in the test workspace
	 */
	public URI resourceURI(TestSaveableTreeViewWithSpecificColumns requestor) {
		return RESOURCE_URI;
	}
}
