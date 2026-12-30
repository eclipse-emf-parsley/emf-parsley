/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.PartInitException;

/**
 * Shared Library fixture setup and observations for workbench tests.
 *
 * @author Lorenzo Bettini
 */
abstract class AbstractLibraryWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	final IFile importLibraryModel() throws CoreException {
		var project = importProject(LibraryFixtures.bundle(), LibraryFixtures.PROJECT_DIRECTORY);
		assertEquals(LibraryFixtures.PROJECT_NAME, project.getName());
		var file = project.getFile(LibraryFixtures.MODEL_FILENAME);
		assertTrue(file + " was not imported", file.isAccessible());
		return file;
	}

	final EmfTreeEditor openLibraryTreeEditor(IFile file) throws PartInitException {
		return openEditor(file, "org.eclipse.emf.parsley.editors.treeEditor", EmfTreeEditor.class);
	}

	final Resource loadedLibraryResource(TreeViewer viewer, IFile file) {
		return getLoadedResource(viewer, platformResourceURI(file));
	}

	final void assertLoadedFixtureResource(Resource resource) {
		assertTrue("Fixture resource is not loaded: " + resource.getURI(), resource.isLoaded());
		assertTrue("Fixture load errors: " + resource.getErrors(), resource.getErrors().isEmpty());
	}

	final Resource reloadPersistedModel(IFile file) {
		var resource = new ResourceSetImpl().getResource(platformResourceURI(file), true);
		assertTrue("Reload errors: " + resource.getErrors(), resource.getErrors().isEmpty());
		assertEquals("Expected a single persisted root in " + file.getFullPath(), 1, resource.getContents().size());
		return resource;
	}

	final <T extends FormDetailComposite> T detailForm(IViewPart view, Class<T> type) {
		var id = view.getSite().getId();
		var context = view.getSite().getService(IEclipseContext.class);
		assertNotNull(id + " has no part context", context);
		// The compatibility workbench stores the part parent in its local context.
		var root = context.getLocal(Composite.class);
		return requireUniqueDescendant(root, type, form -> true, id + " detail form");
	}

	final void assertEditorNotifiedBy(EmfTreeEditor editor, Runnable edit) {
		assertFalse(editor.isDirty());
		var notifications = new ArrayList<Boolean>();
		IPropertyListener listener = (source, property) -> {
			if (source == editor && property == IEditorPart.PROP_DIRTY) {
				notifications.add(editor.isDirty());
			}
		};
		editor.addPropertyListener(listener);
		try {
			edit.run();
			waitUntil("source editor dirty notification", 5000, () -> !notifications.isEmpty());
			assertEquals(List.of(true), notifications);
		} finally {
			editor.removePropertyListener(listener);
		}
	}

	final void awaitQueuedSaveableViewCallbacks(String description, int timeoutMillis) {
		var display = getDisplay();
		var reachedMarker = new boolean[1];
		// The command callback can enqueue a second callback to update selection.
		display.asyncExec(() -> display.asyncExec(() -> reachedMarker[0] = true));
		waitUntil(description, timeoutMillis, () -> reachedMarker[0]);
	}
}
