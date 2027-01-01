/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Shell;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Checks that resource assertions observe the viewer's own resource set.
 *
 * @author Lorenzo Bettini
 */
public class LoadedResourceHarnessTest extends AbstractEmfParsleyWorkbenchTest {

	private static final URI RESOURCE_URI = URI.createURI("memory:/model.ecore");

	private Shell shell;
	private TableViewer viewer;

	@Before
	public void createViewer() {
		shell = new Shell(getWorkbenchWindow().getShell());
		viewer = new TableViewer(shell);
		viewer.setContentProvider(ArrayContentProvider.getInstance());
	}

	@After
	public void disposeViewer() {
		if (shell != null) {
			shell.dispose();
		}
	}

	@Test
	public void findsALoadedMemberUsingNormalizedUris() {
		ResourceSet local = new ResourceSetImpl();
		var resource = new ResourceImpl(RESOURCE_URI);
		resource.getContents().add(EcoreFactory.eINSTANCE.createEPackage());
		local.getResources().add(resource);
		var alias = URI.createURI("memory:/alias.ecore");
		local.getURIConverter().getURIMap().put(alias, RESOURCE_URI);
		viewer.setInput(local);

		assertSame(resource, assertAndGetLoadedResource(viewer, alias));
		assertEquals(List.of(resource), local.getResources());
		assertTrue(resource.isLoaded());
	}

	@Test
	public void rejectsALoadedResourceResolvedByDelegation() {
		ResourceSet external = new ResourceSetImpl();
		var resource = new ResourceImpl(RESOURCE_URI);
		external.getResources().add(resource);
		var model = EcoreFactory.eINSTANCE.createEPackage();
		model.setNsURI(RESOURCE_URI.toString());
		resource.getContents().add(model);
		assertTrue(resource.isLoaded());

		ResourceSet local = new ResourceSetImpl();
		local.getPackageRegistry().put(model.getNsURI(), model);
		assertSame(resource, local.getResource(RESOURCE_URI, false));
		viewer.setInput(local);

		var absent = assertThrows(AssertionError.class, () -> assertAndGetLoadedResource(viewer, RESOURCE_URI));
		assertTrue(absent.getMessage(), absent.getMessage().contains("is not in the viewer input"));
		assertTrue(local.getResources().isEmpty());
		assertEquals(List.of(resource), external.getResources());
		assertTrue(resource.isLoaded());
	}

	@Test
	public void rejectsUnloadedAndErroredMembers() {
		ResourceSet local = new ResourceSetImpl();
		var resource = new ResourceImpl(RESOURCE_URI);
		local.getResources().add(resource);
		viewer.setInput(local);

		var unloaded = assertThrows(AssertionError.class, () -> assertAndGetLoadedResource(viewer, RESOURCE_URI));
		assertTrue(unloaded.getMessage(), unloaded.getMessage().contains("is not loaded"));
		assertFalse(resource.isLoaded());

		resource.getContents().add(EcoreFactory.eINSTANCE.createEPackage());
		resource.getErrors().add(fixtureLoadError());
		var errored = assertThrows(AssertionError.class, () -> assertAndGetLoadedResource(viewer, RESOURCE_URI));
		assertTrue(errored.getMessage(), errored.getMessage().contains("has errors"));
		assertTrue(resource.isLoaded());
		assertEquals(List.of(resource), local.getResources());
	}

	@Test
	public void findsTheDirectResourceAlreadyLoadedInTheExpectedSet() {
		var owner = new ResourceSetImpl();
		var resource = new ResourceImpl(RESOURCE_URI);
		owner.getResources().add(resource);
		resource.getContents().add(EcoreFactory.eINSTANCE.createEPackage());
		viewer.setInput(resource);

		assertSame(resource, assertAndGetResourceViewerInput(viewer, RESOURCE_URI, owner));
		var wrongUri = URI.createURI("memory:/other.ecore");
		assertThrows(AssertionError.class, () -> assertAndGetResourceViewerInput(viewer, wrongUri, owner));
		assertThrows(AssertionError.class,
				() -> assertAndGetResourceViewerInput(viewer, RESOURCE_URI, new ResourceSetImpl()));
	}

	@Test
	public void findsDirectInputForAnInitializedResourceWithALoadDiagnostic() {
		var owner = new ResourceSetImpl();
		assertThrows(AssertionError.class, () -> assertAndGetResourceViewerInput(viewer, RESOURCE_URI, owner));

		var resource = new ResourceImpl(RESOURCE_URI);
		owner.getResources().add(resource);
		resource.getContents().add(EcoreFactory.eINSTANCE.createEPackage());
		resource.getErrors().add(fixtureLoadError());
		viewer.setInput(resource);

		assertSame(resource, assertAndGetResourceViewerInput(viewer, RESOURCE_URI, owner));
	}

	private static Resource.Diagnostic fixtureLoadError() {
		return new Resource.Diagnostic() {
			@Override
			public String getMessage() {
				return "Fixture load error";
			}

			@Override
			public String getLocation() {
				return RESOURCE_URI.toString();
			}

			@Override
			public int getLine() {
				return 1;
			}

			@Override
			public int getColumn() {
				return 1;
			}
		};
	}
}
