/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.tests.ResourceDiagnosticsTest.LIBRARY;
import static org.eclipse.emf.parsley.tests.ResourceDiagnosticsTest.createResource;
import static org.eclipse.emf.parsley.tests.ResourceDiagnosticsTest.libraryResourceSet;
import static org.eclipse.emf.parsley.tests.ResourceDiagnosticsTest.load;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.xmi.XMIException;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.internal.editors.util.ProblemIndicationEContentAdapter;
import org.junit.Test;

/**
 * Exercises how the Parsley editors observe the problems of the resources in
 * their resource set, without a workbench.
 *
 * @author Lorenzo Bettini
 */
public class ProblemIndicationEContentAdapterTest {

	private final ResourceSet resourceSet = libraryResourceSet();
	private final List<Resource> reported = new ArrayList<>();
	private final ProblemIndicationEContentAdapter adapter = new ProblemIndicationEContentAdapter(reported::add);

	@Test
	public void reportsLoadOfResourceAddedToObservedResourceSet() throws IOException {
		resourceSet.eAdapters().add(adapter);
		var resource = createResource(resourceSet, "Library.extlibrary");
		assertTrue(reported.isEmpty());

		load(resource, LIBRARY);

		assertEquals(Set.of(resource), Set.copyOf(reported));
	}

	@Test
	public void reportsErrorAndWarningChangesOfResourcesAlreadyInResourceSet() throws IOException {
		var resource = loadedLibraryResource();
		resourceSet.eAdapters().add(adapter);

		resource.getErrors().add(new XMIException("Error"));
		resource.getWarnings().add(new XMIException("Warning"));

		assertEquals(List.of(resource, resource), reported);
	}

	@Test
	public void ignoresOtherResourceChangesAndDoesNotObserveContents() throws IOException {
		var resource = loadedLibraryResource();
		var library = (Library) resource.getContents().getFirst();
		resourceSet.eAdapters().add(adapter);

		library.setName("Edited name");
		resource.getContents().add(EXTLibraryFactory.eINSTANCE.createLibrary());
		resource.setModified(true);

		assertTrue(reported.isEmpty());
		assertTrue(resource.eAdapters().contains(adapter));
		assertFalse(library.eAdapters().contains(adapter));
	}

	@Test
	public void stopsObservingResourceRemovedFromResourceSet() throws IOException {
		var resource = loadedLibraryResource();
		resourceSet.eAdapters().add(adapter);

		resourceSet.getResources().remove(resource);
		resource.getErrors().add(new XMIException("Error"));

		assertFalse(resource.eAdapters().contains(adapter));
		assertTrue(reported.isEmpty());
	}

	private Resource loadedLibraryResource() throws IOException {
		var resource = createResource(resourceSet, "Library.extlibrary");
		load(resource, LIBRARY);
		return resource;
	}
}
