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

import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.contextMenuActionLabels;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelection;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.core.resources.IFile;
import org.eclipse.emf.common.ui.editor.ProblemEditorPart;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.ui.view.ExtendedPropertySheetPage;
import org.eclipse.emf.parsley.editors.EmfAbstractEditor;
import org.eclipse.emf.parsley.editors.EmfEditorContentOutlinePage;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.listeners.OpenDialogMouseAdapter;
import org.eclipse.emf.parsley.ui.junit4.AbstractWorkbenchTest;
import org.eclipse.emf.parsley.viewers.IStructuredViewerProvider;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseListener;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.part.IContributedContentsView;
import org.eclipse.ui.part.MultiPageEditorPart;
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
 * @since 1.21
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
	 * Checks that a live Parsley viewer has the dialog adapter registered for
	 * double-clicks. This checks wiring without opening the dialog.
	 *
	 * @param viewer the live viewer to inspect on the workbench UI thread
	 * @throws AssertionError if the adapter is not registered or the caller is
	 *         off the workbench UI thread
	 */
	protected final void assertOpenDialogMouseAdapterRegistered(StructuredViewer viewer) {
		getDisplay();
		assertTrue("No dialog mouse adapter registered on " + viewer.getControl(),
				viewer.getControl().getTypedListeners(SWT.MouseDoubleClick, MouseListener.class)
						.anyMatch(OpenDialogMouseAdapter.class::isInstance));
	}

	/**
	 * Checks that the popup of a live Parsley viewer offers the standard EMF
	 * editing actions Undo, Redo, Validate, Copy, Cut, Paste and Delete. Undo
	 * and Redo may name the command they apply to. The popup is populated for
	 * the current selection; establish the selection first.
	 *
	 * @param control the live viewer control with a Parsley context menu
	 * @throws AssertionError if the caller is off the workbench UI thread, the
	 *         control has no JFace context menu, or an action is missing
	 */
	protected final void assertStandardEditingPopupActions(Control control) {
		getDisplay();
		var labels = contextMenuActionLabels(control);
		for (var label : List.of("Undo", "Redo", "Validate", "Copy", "Cut", "Paste", "Delete")) {
			assertTrue("Missing popup action " + label + " in " + labels,
					labels.stream().anyMatch(text -> text.equals(label) || text.startsWith(label + " ")));
		}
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
	 * Loads a persisted single-root model from a workspace file in a new
	 * resource set, independently of the model open in the workbench. Call
	 * on the workbench UI thread after the write under test has completed.
	 *
	 * @param file the file to load, with a registered EMF resource factory
	 * @return the independently loaded resource
	 * @throws AssertionError if called off the workbench UI thread, the
	 *         resource reports errors or it does not have exactly one root
	 * @throws RuntimeException if EMF cannot load the file
	 */
	protected final Resource reloadPersistedModel(IFile file) {
		getDisplay();
		var resource = new ResourceSetImpl().getResource(platformResourceURI(file), true);
		assertTrue("Reload errors: " + resource.getErrors(), resource.getErrors().isEmpty());
		assertEquals("Expected a single persisted root in " + file.getFullPath(), 1, resource.getContents().size());
		return resource;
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
	protected final Resource assertAndGetLoadedResource(StructuredViewer viewer, URI uri) {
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
		assertLoadedResource(resource);
		return resource;
	}

	/**
	 * Checks that a resource has loaded without errors, without reloading it.
	 * Call on the workbench UI thread when inspecting a live part's resource.
	 *
	 * @param resource the resource to inspect
	 * @throws AssertionError if its loaded flag is unset or it reports errors
	 */
	protected final void assertLoadedResource(Resource resource) {
		assertTrue("Resource " + resource.getURI() + " is not loaded", resource.isLoaded());
		assertTrue("Resource " + resource.getURI() + " has errors: " + resource.getErrors(),
				resource.getErrors().isEmpty());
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
	protected final Resource assertAndGetResourceViewerInput(StructuredViewer viewer, URI uri, ResourceSet owner) {
		getDisplay();
		Object input = viewer.getInput();
		assertTrue("Expected a Resource viewer input but was " + input, input instanceof Resource);
		var resource = (Resource) input;
		assertEquals("Viewer input URI", uri, resource.getURI());
		assertSame("Viewer input resource set", owner, resource.getResourceSet());
		return resource;
	}

	/**
	 * Observes the two queued stages of a Parsley saveable viewer view: a
	 * command-stack callback and the selection callback it can enqueue.
	 * Call on the workbench UI thread after the command or close under test.
	 * This is not a general event-queue drain or an assertion about the view.
	 *
	 * @param description the pending operation to identify in a timeout
	 * @param timeoutMillis the maximum observation time in milliseconds
	 * @throws AssertionError if the marker is not reached or the caller is
	 *         off the workbench UI thread
	 */
	protected final void awaitQueuedSaveableViewCallbacks(String description, int timeoutMillis) {
		var display = getDisplay();
		var reachedMarker = new boolean[1];
		display.asyncExec(() -> display.asyncExec(() -> reachedMarker[0] = true));
		waitUntil(description, timeoutMillis, () -> reachedMarker[0]);
	}

	/**
	 * Waits until a multi-page EMF editor, such as a Parsley editor, selects
	 * EMF's Problems page. These editors add and select the page when their
	 * resources report problems, possibly in work queued on the display. Call
	 * on the workbench UI thread while the editor is open.
	 *
	 * @param editor the open multi-page editor
	 * @param timeoutMillis the positive wait limit in milliseconds
	 * @return the selected Problems page
	 * @throws AssertionError if the caller is off the workbench UI thread or
	 *         the editor does not select a Problems page before the deadline
	 */
	protected final ProblemEditorPart awaitProblemsPage(MultiPageEditorPart editor, int timeoutMillis) {
		waitUntil("Problems page of " + editor.getTitle(), timeoutMillis,
				() -> editor.getSelectedPage() instanceof ProblemEditorPart);
		return (ProblemEditorPart) editor.getSelectedPage();
	}

	/**
	 * Verifies the displayed Parsley Outline page and its contributing editor.
	 * Call on the UI thread with the editor active and Outline open.
	 * @param outline the live Outline view
	 * @param expectedEditor the active contributing editor
	 * @return the displayed page
	 * @throws AssertionError if page, contribution or displayed control differs
	 */
	protected final EmfEditorContentOutlinePage assertAndGetDisplayedOutlinePage(ContentOutline outline, EmfTreeEditor expectedEditor) {
		assertSame("Active editor", expectedEditor, getActivePage().getActiveEditor());
		var contributor = outline.getAdapter(IContributedContentsView.class);
		assertNotNull("Outline contributing-part adapter", contributor);
		assertSame("Outline contributing editor", expectedEditor, contributor.getContributingPart());
		var page = assertAndGetCurrentPage(outline, EmfEditorContentOutlinePage.class);
		assertSame("Displayed Outline and cached editor adapter", page, expectedEditor.getAdapter(IContentOutlinePage.class));
		assertAndGetDisplayedTree(outline, page.getControl());
		return page;
	}

	/**
	 * Returns the displayed EMF Properties page on the workbench UI thread.
	 * @param sheet the open Properties view
	 * @return its live displayed EMF page
	 * @throws AssertionError if its page or displayed tree differs
	 */
	protected final ExtendedPropertySheetPage assertAndGetDisplayedPropertiesPage(PropertySheet sheet) {
		var page = assertAndGetCurrentPage(sheet, ExtendedPropertySheetPage.class);
		assertAndGetDisplayedTree(sheet, page.getControl());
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
