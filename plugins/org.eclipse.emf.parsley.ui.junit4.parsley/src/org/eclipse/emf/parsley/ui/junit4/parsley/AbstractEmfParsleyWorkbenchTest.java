/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4.parsley;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.parsley.editors.EmfAbstractEditor;
import org.eclipse.emf.parsley.ui.junit4.AbstractWorkbenchTest;
import org.eclipse.emf.parsley.viewers.IStructuredViewerProvider;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.widgets.Control;

/**
 * Base for JUnit 4 plug-in tests of EMF Parsley views and editors contributed
 * to the running workbench. It adds typed access to the live viewers and
 * already loaded resources of Parsley parts to the workspace and workbench
 * support of {@link AbstractWorkbenchTest}. Open parts with the inherited
 * methods, so that they are instantiated through their actual workbench
 * contributions, and call these helpers on the workbench UI thread while the
 * parts are open.
 *
 * @author Lorenzo Bettini
 */
public abstract class AbstractEmfParsleyWorkbenchTest extends AbstractWorkbenchTest {

	/**
	 * Returns the live viewer of an open Parsley view.
	 *
	 * @param <V> the expected viewer type
	 * @param part the open view, or other part, providing a structured viewer
	 * @param type the expected viewer class
	 * @return the actual viewer created by the part
	 * @throws AssertionError if the caller is off the UI thread, or the viewer
	 *         is missing, has another type, or its control is missing or disposed
	 */
	protected final <V extends StructuredViewer> V viewViewer(IStructuredViewerProvider part, Class<V> type) {
		getDisplay();
		return requireLiveViewer(part.getViewer(), type, part);
	}

	/**
	 * Returns the live main viewer of an open Parsley editor. This is the
	 * viewer returned by {@link EmfAbstractEditor#getViewer()}, which is not
	 * necessarily the selection provider registered with the editor site.
	 *
	 * @param <V> the expected viewer type
	 * @param editor the open editor
	 * @param type the expected viewer class
	 * @return the actual viewer created by the editor
	 * @throws AssertionError if the caller is off the UI thread, or the viewer
	 *         is missing, has another type, or its control is missing or disposed
	 */
	protected final <V extends StructuredViewer> V editorViewer(EmfAbstractEditor editor, Class<V> type) {
		getDisplay();
		return requireLiveViewer(editor.getViewer(), type, editor);
	}

	/**
	 * Returns a resource already loaded in the resource set used as the input
	 * of a viewer, without loading, creating or replacing any resource.
	 *
	 * @param viewer the live viewer whose input is a {@link ResourceSet}
	 * @param uri the URI of the expected resource
	 * @return the loaded resource contained in the viewer input
	 * @throws AssertionError if the caller is off the UI thread, the viewer
	 *         input is not a resource set, or the resource is absent, unloaded
	 *         or has load errors
	 */
	protected final Resource getLoadedResource(StructuredViewer viewer, URI uri) {
		getDisplay();
		Object input = viewer.getInput();
		assertTrue("Expected a ResourceSet viewer input but was " + input, input instanceof ResourceSet);
		Resource resource = ((ResourceSet) input).getResource(uri, false);
		assertNotNull("Resource " + uri + " is not in the viewer input " + ((ResourceSet) input).getResources(),
				resource);
		assertTrue("Resource " + uri + " is not loaded", resource.isLoaded());
		assertTrue("Resource " + uri + " has errors: " + resource.getErrors(), resource.getErrors().isEmpty());
		return resource;
	}

	private static <V extends StructuredViewer> V requireLiveViewer(Viewer viewer, Class<V> type, Object owner) {
		assertTrue(owner + " expected viewer " + type.getName() + " but was "
				+ (viewer == null ? "null" : viewer.getClass().getName()), type.isInstance(viewer));
		Control control = viewer.getControl();
		assertTrue("The viewer control of " + owner + " is missing or disposed",
				control != null && !control.isDisposed());
		return type.cast(viewer);
	}
}
