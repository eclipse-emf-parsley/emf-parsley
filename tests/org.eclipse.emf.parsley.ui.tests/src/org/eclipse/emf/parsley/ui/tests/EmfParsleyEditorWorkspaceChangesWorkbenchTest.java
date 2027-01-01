/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.pressButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogs;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.resources.IMarker;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.Expectation;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IPageLayout;
import org.junit.Test;

/**
 * Exercises how the contributed tree editor follows changes made to its file
 * outside the editor.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorWorkspaceChangesWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final int TIMEOUT_MILLIS = 5000;
	private static final String UNSAVED_NAME = "Unsaved name";
	private static final String SAVED_NAME = "Saved name";
	private static final String CHANGED_NAME = "Externally changed library";
	private static final String NAMESPACES = "xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\""
			+ " xmlns:extlib=\"http:///org/eclipse/emf/parsley/examples/library/extlibrary.ecore/0.1.0\"";
	private static final String CHANGED_LIBRARY = """
			<?xml version="1.0" encoding="UTF-8"?>
			<extlib:Library %s name="Externally changed library"/>
			""".formatted(NAMESPACES);
	private static final String UNREADABLE_LIBRARY = """
			<?xml version="1.0" encoding="UTF-8"?>
			<extlib:Library %s name="Unreadable library" unknownFeature="value"/>
			""".formatted(NAMESPACES);
	private static final String UNRELATED_LIBRARY = """
			<?xml version="1.0" encoding="UTF-8"?>
			<extlib:Library %s name="Unrelated library"/>
			""".formatted(NAMESPACES);
	private static final String CONFLICT_TITLE = "File Conflict";
	private static final String CONFLICT_MESSAGE = "conflict with changes made outside the editor";
	private static final Expectation DISCARD_EDITOR_CHANGES = new Expectation(CONFLICT_TITLE, CONFLICT_MESSAGE, "Yes");
	private static final Expectation KEEP_EDITOR_CHANGES = new Expectation(CONFLICT_TITLE, CONFLICT_MESSAGE, "No");

	@Test
	public void reloadsCleanEditorWhenFileChanges() throws CoreException {
		var source = openLibraryEditorFixture();
		source.tree().expandToLevel(source.resource(), 1);

		replaceFileContents(source.file(), CHANGED_LIBRARY);

		var reloaded = awaitReloadedLibrary(source);
		assertEquals(CHANGED_NAME, reloaded.getName());
		awaitElementText(source.tree(), reloaded, "Library " + CHANGED_NAME);
		assertFalse(source.editor().isDirty());
	}

	@Test
	public void clearsSelectionOfReloadedObjects() throws CoreException {
		var source = openLibraryEditorFixture();
		publishSelection(source.editor(), source.tree(), source.library());

		replaceFileContents(source.file(), CHANGED_LIBRARY);

		awaitReloadedLibrary(source);
		assertTrue(source.editor().getSelection().isEmpty());
		assertEquals("Selected Nothing", readStatusLineMessage(source.editor()));
	}

	@Test
	public void reloadsExternalChangeAfterSave() throws CoreException {
		var source = openLibraryEditorFixture();
		var loaded = source.resource().getTimeStamp();
		awaitLaterTimeStamp(source.resource());
		editLibraryName(source, SAVED_NAME);
		savePartDirectly(source.editor());
		assertTrue("The save changed the resource time stamp", source.resource().getTimeStamp() > loaded);
		awaitQueuedWorkspaceHandling();
		assertSame("The editor's own save keeps the loaded model", source.library(),
				source.resource().getContents().getFirst());
		assertFalse(source.editor().isDirty());
		assertEquals(SAVED_NAME, ((Library) reloadPersistedModel(source.file()).getContents().getFirst()).getName());

		replaceFileContents(source.file(), CHANGED_LIBRARY);

		assertEquals(CHANGED_NAME, awaitReloadedLibrary(source).getName());
		assertFalse(source.editor().isDirty());
	}

	@Test
	public void keepsModelWhenActivatedAfterOwnSave() throws CoreException {
		var source = openLibraryEditorFixture();
		awaitLaterTimeStamp(source.resource());
		editLibraryName(source, SAVED_NAME);
		var unrelated = openLibraryTreeEditor(
				createFile(source.file().getProject(), "Unrelated.extlibrary", UNRELATED_LIBRARY));
		savePartDirectly(source.editor());
		awaitQueuedWorkspaceHandling();
		assertSame("The saved editor is inactive", unrelated, getActivePage().getActiveEditor());

		activatePart(source.editor());

		assertSame(source.library(), source.resource().getContents().getFirst());
		assertTrue("The command history is kept", source.commandStack().canUndo());
	}

	@Test
	public void keepsModelWhenMarkerIsAdded() throws CoreException {
		var source = openLibraryEditorFixture();

		source.file().createMarker(IMarker.TASK);
		awaitQueuedWorkspaceHandling();

		assertSame(source.library(), source.resource().getContents().getFirst());
	}

	@Test
	public void discardsUnsavedChangesWhenFileChangeIsAccepted() throws CoreException {
		var source = openLibraryEditorFixture();
		editLibraryName(source, UNSAVED_NAME);
		replaceFileContents(source.file(), CHANGED_LIBRARY);

		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> awaitReloadedLibrary(source),
				DISCARD_EDITOR_CHANGES);

		assertEquals(CHANGED_NAME, ((Library) source.resource().getContents().getFirst()).getName());
		assertFalse(source.editor().isDirty());
		assertFalse(source.commandStack().canUndo());
	}

	@Test
	public void keepsUnsavedChangesWhenFileChangeIsRejected() throws CoreException {
		var source = openLibraryEditorFixture();
		editLibraryName(source, UNSAVED_NAME);
		replaceFileContents(source.file(), CHANGED_LIBRARY);

		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, this::awaitQueuedWorkspaceHandling,
				KEEP_EDITOR_CHANGES);

		assertSame(source.library(), source.resource().getContents().getFirst());
		assertEquals(UNSAVED_NAME, source.library().getName());
		assertTrue(source.editor().isDirty());
	}

	@Test
	public void showsProblemsPageWhenChangedFileCannotBeReloaded() throws CoreException {
		var source = openLibraryEditorFixture();

		replaceFileContents(source.file(), UNREADABLE_LIBRARY);

		assertEquals(Diagnostic.ERROR, awaitProblemsPage(source.editor(), TIMEOUT_MILLIS).getDiagnostic().getSeverity());
	}

	@Test
	public void updatesProblemsPageAfterSuccessfulReload() throws CoreException {
		var source = openLibraryEditorFixture();
		replaceFileContents(source.file(), UNREADABLE_LIBRARY);
		var problems = awaitProblemsPage(source.editor(), TIMEOUT_MILLIS);

		replaceFileContents(source.file(), CHANGED_LIBRARY);

		waitUntil("no problems reported by " + problems.getPartName(), TIMEOUT_MILLIS,
				() -> problems.getDiagnostic().getSeverity() == Diagnostic.OK);
		assertEquals(CHANGED_NAME, ((Library) source.resource().getContents().getFirst()).getName());
	}

	@Test
	public void removesProblemMarkersWhenReloadResolvesLoadProblems() throws CoreException {
		var source = openLibraryEditorFixture();
		replaceFileContents(source.file(), UNREADABLE_LIBRARY);
		awaitProblemsPage(source.editor(), TIMEOUT_MILLIS);
		var tabs = (Composite) source.tree().getTree().getParent();
		pressButton(assertAndGetUniqueDescendant(tabs, Button.class,
				button -> button.isVisible() && "Create Markers".equals(button.getText()), "Create Markers button"));
		assertTrue("Problem markers created from the Problems page", problemMarkerCount(source) > 0);

		replaceFileContents(source.file(), CHANGED_LIBRARY);

		waitUntil("removal of the problem markers", TIMEOUT_MILLIS, () -> problemMarkerCount(source) == 0);
	}

	@Test
	public void reloadsChangedFileWhenEditorIsActivated() throws CoreException {
		var source = openLibraryEditorFixture();
		var unrelated = openLibraryTreeEditor(
				createFile(source.file().getProject(), "Unrelated.extlibrary", UNRELATED_LIBRARY));
		assertSame(unrelated, getActivePage().getActiveEditor());
		replaceFileContents(source.file(), CHANGED_LIBRARY);
		awaitQueuedWorkspaceHandling();
		assertSame("An inactive editor keeps its model until activated",
				source.library(), source.resource().getContents().getFirst());

		activatePart(source.editor());

		assertEquals(CHANGED_NAME, awaitReloadedLibrary(source).getName());
	}

	@Test
	public void closesCleanEditorWhenFileIsDeleted() throws CoreException {
		var source = openLibraryEditorFixture();

		source.file().delete(true, null);

		waitUntil("close of the editor of the deleted file", TIMEOUT_MILLIS,
				() -> source.tree().getTree().isDisposed());
		assertNull(findEditor(source.file(), TREE_EDITOR_ID));
	}

	@Test
	public void closesDirtyEditorOfDeletedFileWhenConfirmed() throws CoreException {
		var source = openDirtyEditorOfDeletedFile();

		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS,
				() -> getActivePage().activate(source.editor()), DISCARD_EDITOR_CHANGES);

		assertTrue(source.tree().getTree().isDisposed());
		assertNull(findEditor(source.file(), TREE_EDITOR_ID));
	}

	@Test
	public void keepsDirtyEditorOfDeletedFileWhenRejected() throws CoreException {
		var source = openDirtyEditorOfDeletedFile();
		var shell = getWorkbenchWindow().getShell();
		runWithExpectedDialogs(shell, TIMEOUT_MILLIS, () -> activatePart(source.editor()), KEEP_EDITOR_CHANGES);
		assertTrue(source.editor().isDirty());
		openView(IPageLayout.ID_TASK_LIST);

		// the rejected deletion is forgotten, so a later activation asks nothing
		runWithExpectedDialogs(shell, TIMEOUT_MILLIS, () -> activatePart(source.editor()));

		assertEquals(UNSAVED_NAME, source.library().getName());
	}

	private LibraryEditorFixture openDirtyEditorOfDeletedFile() throws CoreException {
		var source = openLibraryEditorFixture();
		editLibraryName(source, UNSAVED_NAME);
		// an unrelated active part, so that activating the editor notifies its part listener
		openView(IPageLayout.ID_TASK_LIST);
		source.file().delete(true, null);
		awaitQueuedWorkspaceHandling();
		assertSame("A dirty editor stays open until activated", source.editor(), findEditor(source.file(), TREE_EDITOR_ID));
		return source;
	}

	private Library awaitReloadedLibrary(LibraryEditorFixture source) {
		var resource = source.resource();
		waitUntil("reload of " + source.file().getFullPath(), TIMEOUT_MILLIS,
				() -> !resource.getContents().isEmpty() && resource.getContents().getFirst() != source.library());
		return (Library) resource.getContents().getFirst();
	}

	/**
	 * Counts the markers of the type the editor manages for its resources.
	 */
	private static int problemMarkerCount(LibraryEditorFixture source) {
		try {
			return source.file().findMarkers(IMarker.PROBLEM, false, IResource.DEPTH_ZERO).length;
		} catch (CoreException e) {
			throw new AssertionError("Cannot read the markers of " + source.file().getFullPath(), e);
		}
	}
}
