/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.runtime.IPath;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceImpl;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.parsley.editors.listeners.ResourceDeltaVisitor;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises the classification of workspace changes to the files of a resource
 * set, without a workspace.
 *
 * @author Lorenzo Bettini
 */
public class ResourceDeltaVisitorTest {

	private static final String PATH = "/project/My.extlibrary";
	private static final long TIME_STAMP = 1_000_000_000_000L;
	private static final long LATER_TIME_STAMP = TIME_STAMP + 1000;

	private final ResourceSet resourceSet = new ResourceSetImpl();
	private final Resource resource = new ResourceImpl(URI.createPlatformResourceURI(PATH, true));
	private final Collection<Resource> savedResources = new ArrayList<>();
	private final ResourceDeltaVisitor visitor = new ResourceDeltaVisitor();

	@Before
	public void setUp() {
		resourceSet.getResources().add(resource);
		resource.setTimeStamp(TIME_STAMP);
		visitor.init(resourceSet, savedResources);
	}

	@Test
	public void reportsChangedFile() {
		visitFile(PATH, IResourceDelta.CHANGED, IResourceDelta.CONTENT, LATER_TIME_STAMP);

		assertReported(List.of(resource), List.of());
	}

	@Test
	public void reportsChangedContentsTogetherWithMarkers() {
		visitFile(PATH, IResourceDelta.CHANGED, IResourceDelta.CONTENT | IResourceDelta.MARKERS, LATER_TIME_STAMP);

		assertReported(List.of(resource), List.of());
	}

	@Test
	public void reportsRemovedFile() {
		visitFile(PATH, IResourceDelta.REMOVED, IResourceDelta.NO_CHANGE, IResource.NULL_STAMP);

		assertReported(List.of(), List.of(resource));
	}

	@Test
	public void ignoresMarkerOnlyChange() {
		visitFile(PATH, IResourceDelta.CHANGED, IResourceDelta.MARKERS, TIME_STAMP);

		assertReported(List.of(), List.of());
	}

	@Test
	public void ignoresAddedFile() {
		visitFile(PATH, IResourceDelta.ADDED, IResourceDelta.NO_CHANGE, TIME_STAMP);

		assertReported(List.of(), List.of());
	}

	@Test
	public void ignoresFileOutsideResourceSetWithoutLoadingIt() {
		visitFile("/project/Other.extlibrary", IResourceDelta.CHANGED, IResourceDelta.CONTENT, TIME_STAMP);

		assertReported(List.of(), List.of());
		assertEquals(List.of(resource), resourceSet.getResources());
	}

	@Test
	public void visitsMembersOfChangedFolder() {
		assertTrue(visitor.visit(
				delta(IResource.FOLDER, "/project", IResourceDelta.CHANGED, IResourceDelta.NO_CHANGE, TIME_STAMP)));

		assertReported(List.of(), List.of());
	}

	@Test
	public void ignoresRecordedSaveOnce() {
		savedResources.add(resource);

		visitFile(PATH, IResourceDelta.CHANGED, IResourceDelta.CONTENT, TIME_STAMP);

		assertReported(List.of(), List.of());
		assertTrue(savedResources.isEmpty());

		visitFile(PATH, IResourceDelta.CHANGED, IResourceDelta.CONTENT, LATER_TIME_STAMP);

		assertReported(List.of(resource), List.of());
	}

	@Test
	public void reportsChangeLaterThanRecordedSave() {
		savedResources.add(resource);

		visitFile(PATH, IResourceDelta.CHANGED, IResourceDelta.CONTENT, LATER_TIME_STAMP);

		assertReported(List.of(resource), List.of());
		assertTrue(savedResources.isEmpty());
	}

	private void visitFile(String path, int kind, int flags, long timeStamp) {
		visitor.visit(delta(IResource.FILE, path, kind, flags, timeStamp));
	}

	private void assertReported(List<Resource> changed, List<Resource> removed) {
		assertEquals(changed, visitor.getChangedResources());
		assertEquals(removed, visitor.getRemovedResources());
	}

	private static IResourceDelta delta(int type, String path, int kind, int flags, long timeStamp) {
		var changed = mock(IResource.class);
		when(changed.getType()).thenReturn(type);
		when(changed.getLocalTimeStamp()).thenReturn(timeStamp);
		var delta = mock(IResourceDelta.class);
		when(delta.getResource()).thenReturn(changed);
		when(delta.getFullPath()).thenReturn(IPath.fromPortableString(path));
		when(delta.getKind()).thenReturn(kind);
		when(delta.getFlags()).thenReturn(flags);
		return delta;
	}
}
