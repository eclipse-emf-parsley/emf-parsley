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
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.XMLResource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceFactoryImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.parsley.resource.ResourceSaveStrategy;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsFactory;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Exercises the file persistence unit without creating a workbench.
 *
 * @author Lorenzo Bettini
 */
public class EditingDomainSaveStrategyTest {
	@Rule
	public final TemporaryFolder folder = new TemporaryFolder();

	private final BasicCommandStack stack = new BasicCommandStack();
	private final AdapterFactoryEditingDomain domain = new AdapterFactoryEditingDomain(
			new ReflectiveItemProviderAdapterFactory(), stack, new HashMap<Resource, Boolean>());
	private final List<Resource> writes = new ArrayList<>();
	private final ResourceSaveStrategy strategy = new ResourceSaveStrategy() {
		@Override
		public boolean save(Resource resource) throws IOException {
			writes.add(resource);
			resource.save(Map.of(XMLResource.OPTION_ENCODING, "UTF-16"));
			return true;
		}
	};

	@Test
	public void callsTheExistingSaveOverrideForThePrimaryAndPersistedEmptySecondary() throws IOException {
		var emptied = persisted("deleted");
		var primary = persisted("primary");
		var readOnly = persisted("reference");
		var unloaded = persisted("unloaded");
		var unused = create(domain.getResourceSet(), "unused");
		var scratch = new XMIResourceFactoryImpl().createResource(null);
		domain.getResourceSet().getResources().add(scratch);
		scratch.getContents().add(named("Scratch"));
		emptied.getContents().clear();
		unloaded.unload();
		domain.getResourceToReadOnlyMap().put(readOnly, true);
		var resources = List.copyOf(domain.getResourceSet().getResources());

		assertTrue(strategy.saveEditingDomain(domain, primary, null));

		assertEquals(List.of(primary, emptied), writes);
		assertTrue(reload(emptied).getContents().isEmpty());
		assertEquals("Original", name(reload(readOnly)));
		assertEquals("Original", name(reload(unloaded)));
		assertFalse(unloaded.isLoaded());
		assertFalse(unused.isLoaded());
		assertEquals("Scratch", name(scratch));
		assertEquals(resources, domain.getResourceSet().getResources());
	}

	@Test
	public void refusesAVisibleMixedPersistenceUnitBeforeWritingAnyFile() throws IOException {
		var primary = persisted("primary");
		var foreign = new XMIResourceFactoryImpl().createResource(URI.createURI("other:/foreign"));
		domain.getResourceSet().getResources().add(foreign);
		foreign.getContents().add(named("Other"));

		assertThrows(IOException.class, () -> strategy.saveEditingDomain(domain, primary, null));

		assertTrue(writes.isEmpty());
		assertEquals("Original", name(reload(primary)));
	}

	@Test
	public void alreadyCancelledSaveDoesNotCallTheStrategy() throws IOException {
		var primary = persisted("primary");
		var monitor = new NullProgressMonitor();
		monitor.setCanceled(true);

		assertFalse(strategy.saveEditingDomain(domain, primary, monitor));

		assertTrue(monitor.isCanceled());
		assertTrue(writes.isEmpty());
	}

	@Test
	public void stopsAfterRefusalAndCanRetryTheWholeUnit() throws IOException {
		var first = persisted("primary");
		var second = persisted("secondary");
		var third = persisted("later");
		rename(first, "First edit");
		rename(second, "Second edit");
		rename(third, "Third edit");
		var rejecting = new ResourceSaveStrategy() {
			@Override
			public boolean save(Resource resource) throws IOException {
				if (resource == second) {
					writes.add(second);
					return false;
				}
				return strategy.save(resource);
			}
		};

		assertFalse(rejecting.saveEditingDomain(domain, first, null));

		assertEquals(List.of(first, second), writes);
		assertEquals("First edit", name(reload(first)));
		assertEquals("Original", name(reload(second)));
		assertEquals("Original", name(reload(third)));
		assertTrue(stack.isSaveNeeded());

		writes.clear();
		assertTrue(strategy.saveEditingDomain(domain, first, null));
		assertEquals(List.of(first, second, third), writes);
		assertEquals("Second edit", name(reload(second)));
		assertEquals("Third edit", name(reload(third)));
		assertTrue("The view owns the save point", stack.isSaveNeeded());
	}

	@Test
	public void sharedResourceSetDoesNotAuthorizeASecondStackToSaveTheUnit() throws IOException {
		var primary = persisted("primary");
		persisted("secondary");
		var otherDomain = new AdapterFactoryEditingDomain(new ReflectiveItemProviderAdapterFactory(),
				new BasicCommandStack(), domain.getResourceSet());

		assertThrows(IOException.class, () -> strategy.saveEditingDomain(otherDomain, primary, null));

		assertTrue(writes.isEmpty());
	}

	private Resource persisted(String name) throws IOException {
		var resource = create(domain.getResourceSet(), name);
		resource.getContents().add(named("Original"));
		resource.save(null);
		return resource;
	}

	private Resource create(ResourceSet resources, String name) {
		var uri = URI.createFileURI(folder.getRoot().toPath().resolve(name + ".xmi").toString());
		var resource = new XMIResourceFactoryImpl().createResource(uri);
		resources.getResources().add(resource);
		return resource;
	}

	private static Resource reload(Resource resource) throws IOException {
		var isolated = new ResourceSetImpl();
		var reloaded = new XMIResourceFactoryImpl().createResource(resource.getURI());
		isolated.getResources().add(reloaded);
		reloaded.load(null);
		assertTrue(reloaded.getErrors().toString(), reloaded.getErrors().isEmpty());
		return reloaded;
	}

	private void rename(Resource resource, String name) {
		var command = SetCommand.create(domain, resource.getContents().getFirst(),
				TestmodelsPackage.Literals.CLASS_WITH_NAME__NAME, name);
		assertTrue(command.canExecute());
		stack.execute(command);
	}

	private static ClassWithName named(String name) {
		var result = TestmodelsFactory.eINSTANCE.createClassWithName();
		result.setName(name);
		return result;
	}

	private static String name(Resource resource) {
		return ((ClassWithName) resource.getContents().getFirst()).getName();
	}
}
