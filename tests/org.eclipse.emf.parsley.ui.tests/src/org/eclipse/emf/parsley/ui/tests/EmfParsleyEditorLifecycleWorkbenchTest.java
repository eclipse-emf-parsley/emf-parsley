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
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.editors.EmfAbstractEditor;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPropertyListener;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises the two asynchronous editor update stages around workbench disposal.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorLifecycleWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String EDITOR_ID = "org.eclipse.emf.parsley.editors.treeEditor";
	private static final String NEW_NAME = "Edited Library";

	private IFile file;
	private EmfTreeEditor editor;
	private TreeViewer viewer;
	private Library library;
	private Writer writer;

	private final List<Boolean> dirtyNotifications = new ArrayList<>();
	private final List<Object> selections = new ArrayList<>();
	private final ConcurrentLinkedQueue<IStatus> callbackProblems = new ConcurrentLinkedQueue<>();
	private final ILogListener logListener = (status, plugin) -> {
		if (isEditorCallbackProblem(status)) {
			callbackProblems.add(status);
		}
	};
	private final IPropertyListener dirtyListener = (source, property) -> {
		if (source == editor && property == IEditorPart.PROP_DIRTY) {
			dirtyNotifications.add(editor.isDirty());
		}
	};
	private final ISelectionChangedListener selectionListener = event -> selections.add(event.getSelection());

	@Before
	public void openContributedEditor() throws Exception {
		var project = importProject(LibraryFixtures.bundle(), LibraryFixtures.PROJECT_DIRECTORY);
		file = project.getFile(LibraryFixtures.MODEL_FILENAME);
		editor = openEditor(file, EDITOR_ID, EmfTreeEditor.class);
		viewer = editorTreeViewer(editor);
		library = (Library) getLoadedResource(viewer, platformResourceURI(file)).getContents().getFirst();
		writer = library.getWriters().getFirst();
		activatePart(editor);
		select(viewer, writer);
		assertPartSelection(editor, viewer, writer);
		Platform.addLogListener(logListener);
		editor.addPropertyListener(dirtyListener);
		editor.addSelectionChangedListener(selectionListener);
	}

	@After
	public void removeListeners() {
		Platform.removeLogListener(logListener);
		if (editor != null) {
			editor.removePropertyListener(dirtyListener);
			editor.removeSelectionChangedListener(selectionListener);
		}
	}

	@Test
	public void ignoresCommandCallbackAfterEditorClose() {
		editLibraryName();
		closeEditor(editor);
		assertEditorClosed();
		int selectionsOnClose = selections.size();
		dispatchThroughSelectionStage();
		assertNoCallbackProblems();
		assertEquals("Dirty notifications after editor disposal", List.of(), dirtyNotifications);
		assertEquals("Selection updates after editor disposal", selectionsOnClose, selections.size());
	}

	@Test
	public void ignoresDeferredSelectionAfterEditorClose() {
		editLibraryName();
		var close = new Runnable() {
			Object selected;
			List<Boolean> notifications;
			int selectionsOnClose;

			@Override
			public void run() {
				selected = viewer.getStructuredSelection().getFirstElement();
				notifications = List.copyOf(dirtyNotifications);
				closeEditor(editor);
				selectionsOnClose = selections.size();
			}
		};
		// The command stage is ahead of this close. The selection it queues is behind it.
		getDisplay().asyncExec(close);
		dispatchThroughSelectionStage();
		assertEditorClosed();
		assertNoCallbackProblems();
		assertEquals("Dirty notification before close", List.of(true), close.notifications);
		assertSame("Selection when the editor closed", writer, close.selected);
		assertEquals("Selection updates after editor disposal", close.selectionsOnClose, selections.size());
	}

	@Test
	public void selectsAffectedObjectWhileEditorIsLive() {
		editLibraryName();
		waitUntil("dirty notification and selection of the edited Library in " + file.getFullPath(), 5000,
				() -> !dirtyNotifications.isEmpty() && viewer.getStructuredSelection().getFirstElement() == library);
		assertEquals(List.of(true), dirtyNotifications);
		assertPartSelection(editor, viewer, library);
		assertNoCallbackProblems();
	}

	private void editLibraryName() {
		assertFalse(editor.isDirty());
		var domain = editor.getEditingDomain();
		var command = SetCommand.create(domain, library, EXTLibraryPackage.Literals.LIBRARY__NAME, NEW_NAME);
		assertTrue(command.canExecute());
		domain.getCommandStack().execute(command);
		assertEquals(NEW_NAME, library.getName());
		assertSame(command, domain.getCommandStack().getUndoCommand());
		assertTrue(editor.isDirty());
		assertEquals("Command notification should still be queued", List.of(), dirtyNotifications);
		assertSame(writer, viewer.getStructuredSelection().getFirstElement());
	}

	private void assertEditorClosed() {
		assertNull("The test editor should be closed", findEditor(file, EDITOR_ID));
		assertTrue("The editor's tree should be disposed", viewer.getTree().isDisposed());
		assertFalse("The workbench display should remain live", getDisplay().isDisposed());
	}

	private void dispatchThroughSelectionStage() {
		var display = getDisplay();
		var reachedMarker = new boolean[1];
		display.asyncExec(() -> display.asyncExec(() -> reachedMarker[0] = true));
		waitUntil("queued command and selection stages for " + file.getFullPath(), 5000, () -> reachedMarker[0]);
	}

	private void assertNoCallbackProblems() {
		assertTrue("Unexpected editor callback diagnostics: " + callbackProblems, callbackProblems.isEmpty());
	}

	private static boolean isEditorCallbackProblem(IStatus status) {
		var message = status.getMessage();
		if (message.contains("IWorkbenchSite.getShell() was called after part disposal") && message.contains(EDITOR_ID)) {
			return true;
		}
		for (Throwable failure = status.getException(); failure != null; failure = failure.getCause()) {
			for (var frame : failure.getStackTrace()) {
				if (frame.getClassName().equals(EmfAbstractEditor.class.getName())
						&& (frame.getMethodName().contains("setSelectionToViewer")
								|| frame.getMethodName().equals("postCommandStackChanged"))) {
					return true;
				}
			}
		}
		return false;
	}
}
