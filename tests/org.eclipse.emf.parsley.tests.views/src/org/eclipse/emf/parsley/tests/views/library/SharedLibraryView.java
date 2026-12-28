/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views.library;

import java.io.IOException;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.EmfParsleyGuiceModule;
import org.eclipse.emf.parsley.tests.views.ViewsActivator;

import com.google.inject.Provider;

/**
 * Opens an owned Library file and uses the editing domain supplied during part creation.
 *
 * @author Lorenzo Bettini
 */
public class SharedLibraryView extends TestConfirmingLibraryView {
	private static final ThreadLocal<EditingDomain> DOMAIN = new ThreadLocal<>();

	private int saveHookCalls;

	/**
	 * Supplies one editing domain to view factories invoked on the current UI thread.
	 * The caller must close the scope on that thread after opening the views.
	 *
	 * @param domain the test-owned editing domain
	 * @return the scope that removes the binding
	 * @throws IllegalStateException if a domain is already bound on this thread
	 */
	public static AutoCloseable bindDomain(EditingDomain domain) {
		if (DOMAIN.get() != null) {
			throw new IllegalStateException("A test editing domain is already bound");
		}
		DOMAIN.set(domain);
		return DOMAIN::remove;
	}

	@Override
	protected URI createResourceURI() {
		return URI.createPlatformResourceURI(
				LibraryFixtures.PROJECT_NAME + "/" + getViewSite().getSecondaryId() + ".extlibrary", true);
	}

	@Override
	protected void saveResourceAndUpdateDirtyState() throws IOException {
		saveHookCalls++;
		super.saveResourceAndUpdateDirtyState();
	}

	/**
	 * Returns the number of calls to the overridden save hook on the fixture's UI thread.
	 *
	 * @return the number of save attempts routed through the hook
	 */
	public int getSaveHookCalls() {
		return saveHookCalls;
	}

	/**
	 * Creates the contributed view with the current test's domain binding.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class Factory extends LibrarySaveableViewExecutableExtensionFactory {
		@Override
		protected EmfParsleyGuiceModule getModule() {
			return new LibrarySaveableViewModule(ViewsActivator.getDefault()) {
				@Override
				public Class<? extends Provider<EditingDomain>> provideEditingDomain() {
					return DomainProvider.class;
				}
			};
		}
	}

	/**
	 * Reads the scoped editing domain while the workbench creates the fixture part.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class DomainProvider implements Provider<EditingDomain> {
		@Override
		public EditingDomain get() {
			var domain = DOMAIN.get();
			if (domain == null) {
				throw new IllegalStateException("The view requires a test editing domain");
			}
			return domain;
		}
	}
}
