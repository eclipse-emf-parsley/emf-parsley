/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.PERSON__FIRST_NAME;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogAllowingProgress;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.common.ui.URIEditorInput;
import org.eclipse.emf.common.ui.editor.ProblemEditorPart;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Exercises how the contributed tree editor loads, reports and saves its
 * resources.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorPersistenceWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final int TIMEOUT_MILLIS = 5000;
	private static final String EDITED_NAME = "Edited name";
	private static final String FIXTURE_NAME = "My Library";
	private static final String SAVE_AS_TITLE = "Resource";
	private static final String NAMESPACES = "xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\""
			+ " xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\""
			+ " xmlns:extlib=\"http:///org/eclipse/emf/parsley/examples/library/extlibrary.ecore/0.1.0\"";
	private static final String REFERENCING_LIBRARY = """
			<?xml version="1.0" encoding="UTF-8"?>
			<extlib:Library %s name="Referencing">
			  <stock xsi:type="extlib:Book" title="Referencing Book" author="Writers.extlibrary#//@writers.0"/>
			</extlib:Library>
			""".formatted(NAMESPACES);
	private static final String WRITERS_LIBRARY = """
			<?xml version="1.0" encoding="UTF-8"?>
			<extlib:Library %s name="Writers">
			  <writers firstName="Referenced" lastName="Writer" books="Referencing.extlibrary#//@stock.0"/>
			</extlib:Library>
			""".formatted(NAMESPACES);
	private static final String LIBRARY_WITH_UNKNOWN_FEATURE = """
			<?xml version="1.0" encoding="UTF-8"?>
			<extlib:Library %s name="Readable library" unknownFeature="value"/>
			""".formatted(NAMESPACES);

	@Test
	public void savesEditsToItsFile() throws CoreException {
		var source = openLibraryEditorFixture();
		editLibraryName(source, EDITED_NAME);

		savePartDirectly(source.editor());

		assertEquals(EDITED_NAME, persistedLibrary(source.file()).getName());
	}

	@Test
	public void notifiesCleanStateAfterSave() throws CoreException {
		var source = openLibraryEditorFixture();
		var editor = source.editor();

		withDirtyNotifications(editor, notifications -> {
			editLibraryName(source, EDITED_NAME);
			awaitDirtyNotifications(editor, notifications, List.of(true));

			savePartDirectly(editor);

			assertEquals(List.of(true, false), notifications);
		});
	}

	@Test
	public void savesModifiedReferencedResource() throws CoreException {
		var project = importLibraryModel().getProject();
		var writers = createFile(project, "Writers.extlibrary", WRITERS_LIBRARY);
		var editor = openLibraryTreeEditor(createFile(project, "Referencing.extlibrary", REFERENCING_LIBRARY));
		var domain = editor.getEditingDomain();
		var root = (Library) domain.getResourceSet().getResources().getFirst().getContents().getFirst();
		// resolving the reference demand-loads the second resource into the editor's resource set
		var author = ((Book) root.getStock().getFirst()).getAuthor();
		domain.getCommandStack().execute(SetCommand.create(domain, author, PERSON__FIRST_NAME, EDITED_NAME));

		savePartDirectly(editor);

		assertEquals(EDITED_NAME, persistedLibrary(writers).getWriters().getFirst().getFirstName());
	}

	@Test
	public void showsProblemsPageForFileWithLoadErrors() throws CoreException {
		var file = createFile(importLibraryModel().getProject(), "Unknown.extlibrary", LIBRARY_WITH_UNKNOWN_FEATURE);

		var editor = openLibraryTreeEditor(file);

		var diagnostic = ((ProblemEditorPart) editor.getSelectedPage()).getDiagnostic();
		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertEquals("Problems encountered in file \"" + platformResourceURI(file) + "\"",
				diagnostic.getChildren().getFirst().getMessage());
		// the page labels come from the resources of the EMF Ecore editor
		var tabs = (CTabFolder) editorTreeViewer(editor).getTree().getParent();
		assertEquals(List.of("Ecore", "Problems"), Arrays.stream(tabs.getItems()).map(CTabItem::getText).toList());
	}

	@Test
	public void savesAsResourceChosenInDialog() throws CoreException {
		var source = openLibraryEditorFixture();
		editLibraryName(source, EDITED_NAME);
		var copy = source.file().getProject().getFile("Copy.extlibrary");

		runWithExpectedDialogAllowingProgress(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS,
				source.editor()::doSaveAs, SAVE_AS_TITLE, chooseResource(copy, "OK"));

		assertEquals(platformResourceURI(copy), source.resource().getURI());
		assertEquals(platformResourceURI(copy), ((URIEditorInput) source.editor().getEditorInput()).getURI());
		assertEquals(copy.getName(), source.editor().getPartName());
		assertFalse(source.editor().isDirty());
		assertEquals(EDITED_NAME, persistedLibrary(copy).getName());
		assertEquals(FIXTURE_NAME, persistedLibrary(source.file()).getName());
	}

	@Test
	public void keepsResourceAndChangesWhenSaveAsIsCancelled() throws CoreException {
		var source = openLibraryEditorFixture();
		editLibraryName(source, EDITED_NAME);
		var copy = source.file().getProject().getFile("Copy.extlibrary");

		runWithExpectedDialog(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, source.editor()::doSaveAs,
				SAVE_AS_TITLE, chooseResource(copy, "Cancel"));

		assertEquals(platformResourceURI(source.file()), source.resource().getURI());
		assertEquals(source.file().getName(), source.editor().getPartName());
		assertTrue(source.editor().isDirty());
		assertFalse(copy.exists());
		assertEquals(FIXTURE_NAME, persistedLibrary(source.file()).getName());
	}

	private static Consumer<Shell> chooseResource(IFile file, String button) {
		return dialog -> {
			requireUniqueDescendant(dialog, Text.class, Text::isVisible, "resource URI field")
					.setText(platformResourceURI(file).toString());
			pressDialogButton(dialog, button);
		};
	}

	private Library persistedLibrary(IFile file) {
		return (Library) reloadPersistedModel(file).getContents().getFirst();
	}
}
