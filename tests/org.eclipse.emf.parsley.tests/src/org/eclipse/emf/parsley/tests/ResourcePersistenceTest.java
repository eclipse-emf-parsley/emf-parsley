/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.attribute.FileTime;
import java.util.HashMap;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.provider.ComposedAdapterFactory;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.internal.editors.util.ResourcePersistence;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

/**
 * Exercises the selection and the saving of the resources persisted by the
 * Parsley editors, with real files and without a workbench.
 *
 * @author Lorenzo Bettini
 */
public class ResourcePersistenceTest {

	private static final String ORIGINAL_NAME = "My Library";
	private static final String EDITED_NAME = "Edited name";

	@Rule
	public final TemporaryFolder folder = new TemporaryFolder();

	private final AdapterFactoryEditingDomain editingDomain = new AdapterFactoryEditingDomain(
			new ComposedAdapterFactory(), new BasicCommandStack(), new HashMap<>());

	@Test
	public void selectsFirstResourceEvenIfEmptyAndNeverPersisted() {
		assertTrue(shouldSave(createResource(file("New.extlibrary")), true));
	}

	@Test
	public void selectsLaterResourceWithContentsEvenIfNeverPersisted() {
		assertTrue(shouldSave(createLibrary(file("New.extlibrary")), false));
	}

	@Test
	public void selectsLaterEmptyResourceOnlyIfPersisted() throws IOException {
		assertTrue(shouldSave(createResource(folder.newFile("Emptied.extlibrary")), false));
		assertFalse(shouldSave(createResource(file("Missing.extlibrary")), false));
	}

	@Test
	public void skipsReadOnlyResourceEvenIfFirst() {
		var resource = createLibrary(file("ReadOnly.extlibrary"));
		editingDomain.getResourceToReadOnlyMap().put(resource, true);

		assertFalse(shouldSave(resource, true));
		assertFalse(shouldSave(resource, false));
	}

	@Test
	public void writesContentsAndReportsChangedTimeStamp() throws IOException {
		var file = file("New.extlibrary");

		assertTrue(ResourcePersistence.save(createLibrary(file), ResourcePersistence.saveOptions()));

		assertEquals(ORIGINAL_NAME, persistedLibrary(file).getName());
	}

	@Test
	public void writesEditedContentsOfPersistedResource() throws IOException {
		var file = file("Library.extlibrary");
		var resource = createLibrary(file);
		resource.save(null);
		((Library) resource.getContents().getFirst()).setName(EDITED_NAME);

		ResourcePersistence.save(resource, ResourcePersistence.saveOptions());

		assertEquals(EDITED_NAME, persistedLibrary(file).getName());
	}

	@Test
	public void writesPersistedResourceWhoseContentsWereRemoved() throws IOException {
		var file = file("Library.extlibrary");
		var resource = createLibrary(file);
		resource.save(null);
		resource.getContents().clear();

		ResourcePersistence.save(resource, ResourcePersistence.saveOptions());

		assertTrue(reload(file).getContents().isEmpty());
	}

	@Test
	public void leavesFileOfUnchangedResourceUntouched() throws IOException {
		var file = file("Library.extlibrary");
		var resource = createLibrary(file);
		resource.save(null);
		var bytes = Files.readAllBytes(file.toPath());
		// a time in the past, so that writing the file again would change it
		var past = FileTime.fromMillis(1_000_000_000_000L);
		Files.setLastModifiedTime(file.toPath(), past);

		assertFalse(ResourcePersistence.save(resource, ResourcePersistence.saveOptions()));

		assertArrayEquals(bytes, Files.readAllBytes(file.toPath()));
		assertEquals(past, Files.getLastModifiedTime(file.toPath()));
	}

	@Test
	public void propagatesWriteFailure() throws IOException {
		// a regular file in place of the parent directory refuses the write on every platform
		var resource = createLibrary(new File(folder.newFile("parent"), "Library.extlibrary"));
		var timeStamp = resource.getTimeStamp();

		assertThrows(IOException.class, () -> ResourcePersistence.save(resource, ResourcePersistence.saveOptions()));

		assertEquals(timeStamp, resource.getTimeStamp());
	}

	private boolean shouldSave(Resource resource, boolean first) {
		var uriConverter = editingDomain.getResourceSet().getURIConverter();
		return ResourcePersistence.shouldSave(resource, first, editingDomain,
				candidate -> uriConverter.exists(candidate.getURI(), null));
	}

	private File file(String name) {
		return new File(folder.getRoot(), name);
	}

	private Resource createResource(File file) {
		var resource = new XMIResourceImpl(URI.createFileURI(file.getPath()));
		editingDomain.getResourceSet().getResources().add(resource);
		return resource;
	}

	private Resource createLibrary(File file) {
		var resource = createResource(file);
		var library = EXTLibraryFactory.eINSTANCE.createLibrary();
		library.setName(ORIGINAL_NAME);
		resource.getContents().add(library);
		return resource;
	}

	private static Library persistedLibrary(File file) throws IOException {
		return (Library) reload(file).getContents().getFirst();
	}

	private static Resource reload(File file) throws IOException {
		var resource = new XMIResourceImpl(URI.createFileURI(file.getPath()));
		resource.load(null);
		return resource;
	}
}
