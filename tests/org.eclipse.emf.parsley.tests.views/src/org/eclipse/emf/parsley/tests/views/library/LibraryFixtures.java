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

import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * Locations of the shared Library model fixture contained in this bundle.
 * The fixture directory is a plain Eclipse project that tests can import into
 * the workspace; the same model file is also read directly from the bundle by
 * {@link TestOnSelectionLibraryTreeViewWithResourceURI}.
 *
 * @author Lorenzo Bettini
 */
public final class LibraryFixtures {

	/**
	 * The project fixture directory, relative to the bundle root.
	 */
	public static final String PROJECT_DIRECTORY = "fixtures/MyTestProject";

	/**
	 * The name of the project described by the fixture.
	 */
	public static final String PROJECT_NAME = "MyTestProject";

	/**
	 * The Library model file name inside the project fixture.
	 */
	public static final String MODEL_FILENAME = "My.extlibrary";

	/**
	 * The Library model entry, relative to the bundle root.
	 */
	public static final String MODEL_ENTRY = PROJECT_DIRECTORY + "/" + MODEL_FILENAME;

	private LibraryFixtures() {
	}

	/**
	 * Returns the installed bundle containing the fixtures, without requiring
	 * the bundle to be active.
	 *
	 * @return the bundle that defines this class
	 * @throws IllegalStateException if this class was not loaded by an OSGi bundle
	 */
	public static Bundle bundle() {
		Bundle bundle = FrameworkUtil.getBundle(LibraryFixtures.class);
		if (bundle == null) {
			throw new IllegalStateException("Library fixtures are not loaded from an OSGi bundle");
		}
		return bundle;
	}
}
