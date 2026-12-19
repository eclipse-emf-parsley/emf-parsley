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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.charset.StandardCharsets;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.parsley.ui.junit4.AbstractWorkbenchTest;
import org.eclipse.ui.part.MultiPageEditorPart;
import org.eclipse.ui.part.PageBookView;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.JUnitCore;

/**
 * Exercises real contributed editors and views and their scoped cleanup.
 *
 * @author Lorenzo Bettini
 */
public class WorkbenchPartsHarnessTest extends AbstractWorkbenchTest {

	@Test
	public void opensTypedPrimaryAndSecondaryViews() throws Exception {
		var primary = openView(HarnessTestView.ID, HarnessTestView.class);
		var secondary = openView(HarnessTestView.ID, "secondary", HarnessTestView.class);
		assertNotSame(primary, secondary);
		assertSame(secondary, findView(HarnessTestView.ID, "secondary"));
		assertSame(secondary, openView(HarnessTestView.ID, "secondary", HarnessTestView.class));
		closeView(HarnessTestView.ID, "secondary");
		assertNull(findView(HarnessTestView.ID, "secondary"));
		assertSame(primary, findView(HarnessTestView.ID));
	}

	@Test
	public void opensReusesActivatesAndClosesEditors() throws Exception {
		var project = createProject("harness-editor-files");
		var first = createFile(project, "first.txt", "First");
		var second = createFile(project, "second.txt", "Second");
		assertNull(findEditor(first, HarnessTestEditor.ID));
		var firstEditor = openEditor(first, HarnessTestEditor.ID, HarnessTestEditor.class);
		assertSame(firstEditor, openEditor(first, HarnessTestEditor.ID));
		assertSame(firstEditor, findEditor(first, HarnessTestEditor.ID));
		var secondEditor = openEditor(second, HarnessTestEditor.ID, HarnessTestEditor.class);
		assertNotSame(firstEditor, secondEditor);
		assertSame(secondEditor, getActivePage().getActiveEditor());

		var view = openView(HarnessTestView.ID, HarnessTestView.class);
		activatePart(view);
		assertSame(view, getActivePage().getActivePart());
		activatePart(firstEditor);
		assertSame(firstEditor, getActivePage().getActivePart());
		closeEditor(firstEditor);
		assertNull(findEditor(first, HarnessTestEditor.ID));
		assertSame(secondEditor, findEditor(second, HarnessTestEditor.ID));
	}

	@Test
	public void cleansUpFailedSetupWithoutSavingOrClosingPreExistingParts() throws Exception {
		var project = createProject("harness-outer-project");
		var existingFile = createFile(project, "existing.txt", "Original");
		var editedFile = createFile(project, "edited.txt", "Original");
		var existing = openEditor(existingFile, HarnessTestEditor.ID, HarnessTestEditor.class);
		var view = openView(HarnessTestView.ID, HarnessTestView.class);

		FailingSetupFixture.existingFile = existingFile;
		FailingSetupFixture.editedFile = editedFile;
		try {
			var result = JUnitCore.runClasses(FailingSetupFixture.class);
			assertEquals(result.getFailures().toString(), 1, result.getFailureCount());
			var failure = result.getFailures().getFirst().getException();
			assertTrue(failure.toString(), failure instanceof AssertionError);
			assertTrue(failure.getMessage(), failure.getMessage().contains(MultiPageEditorPart.class.getName()));
			assertTrue(failure.getMessage(), failure.getMessage().contains(HarnessTestEditor.class.getName()));

			var owned = FailingSetupFixture.ownedEditor;
			assertTrue("The editor should have been disposed", owned.disposed);
			assertTrue("The editor should close before project deletion", owned.projectExistedOnDispose);
			assertEquals("Owned dirty editor should never be saved", 0, owned.saves);
			var edited = FailingSetupFixture.dirtyEditor;
			assertTrue(edited.disposed);
			assertEquals("Dirty editor on an outer fixture should never be saved", 0, edited.saves);
			assertNull(findEditor(editedFile, HarnessTestEditor.ID));
			assertNull(findEditor(FailingSetupFixture.ownedFile, HarnessTestEditor.ID));
			assertFalse(ResourcesPlugin.getWorkspace().getRoot().getProject("harness-failed-setup").exists());
			assertNull(findView(HarnessTestView.ID, "failed-setup"));
			assertSame(view, findView(HarnessTestView.ID));
			assertSame(existing, findEditor(existingFile, HarnessTestEditor.ID));
			assertFalse(existing.disposed);
			assertTrue(project.isOpen());
			assertArrayEquals("Original".getBytes(StandardCharsets.UTF_8), WorkspaceHarnessTest.read(editedFile));
		} finally {
			FailingSetupFixture.existingFile = null;
			FailingSetupFixture.editedFile = null;
			FailingSetupFixture.ownedFile = null;
			FailingSetupFixture.ownedEditor = null;
			FailingSetupFixture.dirtyEditor = null;
		}
	}

	/**
	 * Fails setup after opening both new and pre-existing parts.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class FailingSetupFixture extends AbstractWorkbenchTest {
		static IFile existingFile;
		static IFile editedFile;
		static IFile ownedFile;
		static HarnessTestEditor ownedEditor;
		static HarnessTestEditor dirtyEditor;

		@Before
		public void openPartsAndFail() throws Exception {
			openView(HarnessTestView.ID);
			openEditor(existingFile, HarnessTestEditor.ID);
			dirtyEditor = openEditor(editedFile, HarnessTestEditor.ID, HarnessTestEditor.class);
			dirtyEditor.edit("Unsaved");
			assertTrue(dirtyEditor.isDirty());
			assertThrows(AssertionError.class,
					() -> openView(HarnessTestView.ID, "failed-setup", PageBookView.class));

			ownedFile = createFile(createProject("harness-failed-setup"), "owned.txt", "Original");
			try {
				openEditor(ownedFile, HarnessTestEditor.ID, MultiPageEditorPart.class);
			} finally {
				ownedEditor = (HarnessTestEditor) findEditor(ownedFile, HarnessTestEditor.ID);
				ownedEditor.edit("Unsaved");
				assertTrue(ownedEditor.isDirty());
			}
		}

		@Test
		public void testBodyIsSkipped() {
			fail("test body ran after failed setup");
		}
	}
}
