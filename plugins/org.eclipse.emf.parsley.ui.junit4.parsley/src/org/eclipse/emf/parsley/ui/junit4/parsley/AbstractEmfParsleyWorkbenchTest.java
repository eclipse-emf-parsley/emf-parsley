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

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelection;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.ui.view.ExtendedPropertySheetPage;
import org.eclipse.emf.parsley.editors.EmfAbstractEditor;
import org.eclipse.emf.parsley.editors.EmfEditorContentOutlinePage;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.ui.junit4.AbstractWorkbenchTest;
import org.eclipse.emf.parsley.viewers.IStructuredViewerProvider;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.part.IContributedContentsView;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.eclipse.ui.views.contentoutline.IContentOutlinePage;
import org.eclipse.ui.views.properties.PropertySheet;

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
	 * Returns the live tree viewer of an open Parsley view on the workbench UI thread.
	 *
	 * @param part the open part providing a viewer
	 * @return the part's tree viewer
	 * @throws AssertionError if the checks of {@link #viewViewer(IStructuredViewerProvider, Class)} fail
	 */
	protected final TreeViewer viewTreeViewer(IStructuredViewerProvider part) {
		return viewViewer(part, TreeViewer.class);
	}

	/**
	 * Returns the live table viewer of an open Parsley view on the workbench UI thread.
	 *
	 * @param part the open part providing a viewer
	 * @return the part's table viewer
	 * @throws AssertionError if the checks of {@link #viewViewer(IStructuredViewerProvider, Class)} fail
	 */
	protected final TableViewer viewTableViewer(IStructuredViewerProvider part) {
		return viewViewer(part, TableViewer.class);
	}

	/**
	 * Returns the live main tree viewer of an open Parsley editor on the workbench UI thread.
	 *
	 * @param editor the open editor
	 * @return the editor's tree viewer
	 * @throws AssertionError if the checks of {@link #editorViewer(EmfAbstractEditor, Class)} fail
	 */
	protected final TreeViewer editorTreeViewer(EmfAbstractEditor editor) {
		return editorViewer(editor, TreeViewer.class);
	}

	/**
	 * Returns the live main table viewer of an open Parsley editor on the workbench UI thread.
	 *
	 * @param editor the open editor
	 * @return the editor's table viewer
	 * @throws AssertionError if the checks of {@link #editorViewer(EmfAbstractEditor, Class)} fail
	 */
	protected final TableViewer editorTableViewer(EmfAbstractEditor editor) {
		return editorViewer(editor, TableViewer.class);
	}

	/**
	 * Converts a workspace file handle to an encoded EMF platform resource URI.
	 * This only uses the handle's path and can be called from any thread.
	 *
	 * @param file the non-null workspace file handle
	 * @return the platform resource URI for the file's full workspace path
	 */
	protected static URI platformResourceURI(IFile file) {
		return URI.createPlatformResourceURI(file.getFullPath().toString(), true);
	}

	/**
	 * Returns a resource already loaded in the resource set used as the input
	 * of a viewer, without loading, creating or replacing any resource. Searches
	 * the set's own resource list in order using its URI converter to normalize
	 * the requested and candidate URIs.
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
		var resourceSet = (ResourceSet) input;
		var converter = resourceSet.getURIConverter();
		var normalizedURI = converter.normalize(uri);
		Resource resource = resourceSet.getResources().stream()
				.filter(candidate -> candidate.getURI() != null
						&& normalizedURI.equals(converter.normalize(candidate.getURI())))
				.findFirst()
				.orElse(null);
		assertNotNull("Resource " + uri + " is not in the viewer input " + resourceSet.getResources(), resource);
		assertTrue("Resource " + uri + " is not loaded", resource.isLoaded());
		assertTrue("Resource " + uri + " has errors: " + resource.getErrors(), resource.getErrors().isEmpty());
		return resource;
	}

	/**
	 * Returns the direct resource input of a live viewer on the workbench UI
	 * thread. Checks its identity in the supplied resource set. The resource can
	 * represent an initialized model with no persisted file yet.
	 *
	 * @param viewer the live viewer whose input is expected to be a resource
	 * @param uri the expected resource URI
	 * @param owner the expected editing domain's resource set
	 * @return the resource already used by the viewer
	 * @throws AssertionError if the caller is off the UI thread or the input has
	 *         a different type, URI or owner
	 */
	protected final Resource requireResourceViewerInput(StructuredViewer viewer, URI uri, ResourceSet owner) {
		getDisplay();
		Object input = viewer.getInput();
		assertTrue("Expected a Resource viewer input but was " + input, input instanceof Resource);
		var resource = (Resource) input;
		assertEquals("Viewer input URI", uri, resource.getURI());
		assertSame("Viewer input resource set", owner, resource.getResourceSet());
		return resource;
	}

	/**
	 * Verifies the displayed Parsley Outline page and its contributing editor.
	 * Call on the UI thread with the editor active and Outline open.
	 * @param outline the live Outline view
	 * @param expectedEditor the active contributing editor
	 * @return the displayed page
	 * @throws AssertionError if page, contribution or displayed control differs
	 */
	protected final EmfEditorContentOutlinePage displayedOutlinePage(ContentOutline outline, EmfTreeEditor expectedEditor) {
		assertSame("Active editor", expectedEditor, getActivePage().getActiveEditor());
		var contributor = outline.getAdapter(IContributedContentsView.class);
		assertNotNull("Outline contributing-part adapter", contributor);
		assertSame("Outline contributing editor", expectedEditor, contributor.getContributingPart());
		var page = requireCurrentPage(outline, EmfEditorContentOutlinePage.class);
		assertSame("Displayed Outline and cached editor adapter", page, expectedEditor.getAdapter(IContentOutlinePage.class));
		assertDisplayedTree(outline, page.getControl());
		return page;
	}

	/**
	 * Returns the displayed EMF Properties page on the workbench UI thread.
	 * @param sheet the open Properties view
	 * @return its live displayed EMF page
	 * @throws AssertionError if its page or displayed tree differs
	 */
	protected final ExtendedPropertySheetPage displayedPropertiesPage(PropertySheet sheet) {
		var page = requireCurrentPage(sheet, ExtendedPropertySheetPage.class);
		assertDisplayedTree(sheet, page.getControl());
		return page;
	}

	/**
	 * Asserts the single identical EMF Properties input on the UI thread.
	 * @param page the live EMF page
	 * @param expected the expected input object
	 * @throws AssertionError if the input differs
	 */
	protected final void assertPropertiesInput(ExtendedPropertySheetPage page, Object expected) {
		var input = page.getInput();
		assertNotNull("Displayed Properties input", input);
		assertEquals("Number of objects in displayed Properties", 1, input.size());
		assertSame("Object in displayed Properties", expected, input.getFirst());
	}

	/**
	 * Asserts viewer, registered provider and native tree selection for an editor.
	 * Call on the UI thread with a live editor and materialized tree items.
	 * @param editor the open Parsley editor
	 * @param expected the selected object
	 * @param expectedItem the selected native item
	 * @throws AssertionError if any selection differs
	 */
	protected final void assertEditorSelection(EmfTreeEditor editor, Object expected, TreeItem expectedItem) {
		var viewer = editorTreeViewer(editor);
		assertSingleSelection("editor viewer", expected, viewer.getSelection());
		assertPartProviderSelection(editor, expected);
		assertSingleSelectedItem("editor", viewer.getTree(), expectedItem);
	}

}
