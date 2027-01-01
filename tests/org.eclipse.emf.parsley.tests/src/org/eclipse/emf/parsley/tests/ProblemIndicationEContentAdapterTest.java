/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.XMIException;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.eclipse.emf.parsley.internal.editors.util.ProblemIndicationEContentAdapter;
import org.junit.Test;

/**
 * Exercises how the Parsley editors observe the problems of the resources in
 * their resource set, without a workbench.
 *
 * @author Lorenzo Bettini
 */
public class ProblemIndicationEContentAdapterTest {

	private static final String EMPTY_XMI = "<xmi:XMI xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\"/>";

	private final ResourceSet resourceSet = new ResourceSetImpl();
	private final List<Resource> changed = new ArrayList<>();
	private final List<Resource> noLongerObserved = new ArrayList<>();
	private final ProblemIndicationEContentAdapter adapter = new ProblemIndicationEContentAdapter(changed::add,
			noLongerObserved::add);

	@Test
	public void reportsLoadOfResourceAddedToObservedResourceSet() throws IOException {
		resourceSet.eAdapters().add(adapter);
		var resource = addResource("Added.xmi");
		assertTrue(changed.isEmpty());

		load(resource);

		assertEquals(Set.of(resource), Set.copyOf(changed));
	}

	@Test
	public void reportsErrorAndWarningChangesOfResourcesAlreadyInResourceSet() {
		var resource = addResource("Existing.xmi");
		resourceSet.eAdapters().add(adapter);

		resource.getErrors().add(new XMIException("Error"));
		resource.getWarnings().add(new XMIException("Warning"));

		assertEquals(List.of(resource, resource), changed);
	}

	@Test
	public void ignoresOtherResourceChangesAndDoesNotObserveContents() throws IOException {
		var resource = addResource("Existing.xmi");
		load(resource);
		var content = EcoreFactory.eINSTANCE.createEPackage();
		resource.getContents().add(content);
		resourceSet.eAdapters().add(adapter);

		content.setName("edited");
		resource.getContents().add(EcoreFactory.eINSTANCE.createEPackage());
		resource.setModified(true);

		assertTrue(changed.isEmpty());
		assertTrue(resource.eAdapters().contains(adapter));
		assertFalse(content.eAdapters().contains(adapter));
	}

	@Test
	public void stopsObservingOnlyResourceRemovedFromResourceSet() {
		var removed = addResource("Removed.xmi");
		var remaining = addResource("Remaining.xmi");
		resourceSet.eAdapters().add(adapter);

		resourceSet.getResources().remove(removed);
		removed.getErrors().add(new XMIException("Error"));
		remaining.getErrors().add(new XMIException("Error"));

		assertEquals(List.of(removed), noLongerObserved);
		assertEquals(List.of(remaining), changed);
	}

	@Test
	public void keepsObservingUnloadedAndReloadedResource() throws IOException {
		var resource = addResource("Reloaded.xmi");
		load(resource);
		resourceSet.eAdapters().add(adapter);

		resource.unload();
		assertEquals(Set.of(resource), Set.copyOf(changed));
		changed.clear();
		load(resource);

		assertEquals(Set.of(resource), Set.copyOf(changed));
		assertTrue(noLongerObserved.isEmpty());
	}

	private Resource addResource(String fileName) {
		var resource = new XMIResourceImpl(URI.createFileURI("/resources/" + fileName));
		resourceSet.getResources().add(resource);
		return resource;
	}

	private static void load(Resource resource) throws IOException {
		resource.load(new ByteArrayInputStream(EMPTY_XMI.getBytes(StandardCharsets.UTF_8)), null);
	}
}
