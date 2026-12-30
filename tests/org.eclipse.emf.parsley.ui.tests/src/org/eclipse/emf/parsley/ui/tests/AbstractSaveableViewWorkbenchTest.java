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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.views.AbstractSaveableView;
import org.eclipse.emf.parsley.views.AbstractSaveableViewerView;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.ui.PartInitException;
import org.junit.After;

/**
 * Opens owned saveable-view fixtures and reverses their unsaved edits before
 * the harness closes them and deletes the project.
 *
 * @author Lorenzo Bettini
 */
abstract class AbstractSaveableViewWorkbenchTest extends AbstractLibraryWorkbenchTest {

	static final String VIEW_PREFIX = "org.eclipse.emf.parsley.tests.views";
	static final String TREE_VIEW_ID = VIEW_PREFIX + ".testsaveabletreeview";
	static final String TREE_FORM_ID = VIEW_PREFIX + ".testsaveableresourcetreeformview";
	static final int TIMEOUT_MILLIS = 5000;

	private final List<SaveableViewFixture<?, ?>> fixtures = new ArrayList<>();

	/**
	 * The file and live objects of the contributed view's owned fixture.
	 *
	 * @author Lorenzo Bettini
	 */
	record SaveableViewFixture<V extends StructuredViewer, M extends EObject>(
			IFile file, AbstractSaveableViewerView view, V viewer, M model, BasicCommandStack stack) {
	}

	final <V extends StructuredViewer> SaveableViewFixture<V, Library> openLibraryView(
			String id, Class<? extends AbstractSaveableViewerView> viewType, Class<V> viewerType)
			throws CoreException {
		var library = openSaveableView(importLibraryModel(), id, viewType, viewerType, Library.class);
		assertLoadedResource(library.model().eResource());
		return library;
	}

	final <V extends StructuredViewer, M extends EObject> SaveableViewFixture<V, M> openSaveableView(
			IFile file, String id, Class<? extends AbstractSaveableViewerView> viewType, Class<V> viewerType,
			Class<M> modelType) throws PartInitException {
		assertNull("The test requires its own view " + id, getActivePage().findViewReference(id));
		var view = openView(id, viewType);
		activatePart(view);
		var viewer = viewViewer(view, viewerType);
		var domain = view.getEditingDomain();
		var resource = requireResourceViewerInput(viewer, platformResourceURI(file), domain.getResourceSet());
		assertEquals("Expected a single model root in " + file.getFullPath(), 1, resource.getContents().size());
		assertFalse(view.isDirty());
		var model = modelType.cast(resource.getContents().getFirst());
		var opened = new SaveableViewFixture<>(file, view, viewer, model, (BasicCommandStack) domain.getCommandStack());
		fixtures.add(opened);
		return opened;
	}

	/**
	 * Waits for the view's queued dirty notifications, then checks their exact
	 * order and the view's current dirty state.
	 */
	final void awaitDirtyNotifications(AbstractSaveableView view, List<Boolean> notifications,
			List<Boolean> expected) {
		waitUntil("dirty notifications " + expected + " from " + view.getPartName(), TIMEOUT_MILLIS,
				() -> notifications.size() >= expected.size());
		assertEquals(expected, notifications);
		assertEquals(expected.getLast(), view.isDirty());
	}

	/**
	 * Saves the view directly and checks that the save completed and left it clean.
	 */
	final void saveOwnedView(AbstractSaveableView view) {
		var monitor = new NullProgressMonitor();
		view.doSave(monitor);
		assertFalse("Saving " + view.getPartName() + " was cancelled", monitor.isCanceled());
		assertFalse(view.isDirty());
	}

	@After
	public final void undoUnsavedFixtureEdits() {
		for (var fixture : fixtures.reversed()) {
			var stack = fixture.stack();
			if (stack.getMostRecentCommand() != null) {
				while (stack.isSaveNeeded() && stack.canUndo()) {
					stack.undo();
				}
				assertFalse("Undo should leave the test-owned view clean", fixture.view().isDirty());
				awaitQueuedSaveableViewCallbacks("queued cleanup for " + fixture.view().getPartName(), TIMEOUT_MILLIS);
			}
		}
	}
}
