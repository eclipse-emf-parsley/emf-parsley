/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4.tests;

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
import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.commands.common.NotDefinedException;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.parsley.ui.junit4.AbstractWorkbenchTest;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.SubToolBarManager;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.ui.IWorkbenchCommandConstants;
import org.eclipse.ui.part.MultiPageEditorPart;
import org.eclipse.ui.part.PageBookView;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises real contributed editors and views and their scoped cleanup.
 *
 * @author Lorenzo Bettini
 */
public class WorkbenchPartsHarnessTest extends AbstractWorkbenchTest {

	@Test
	public void selectsAndClearsInTheActiveView() throws Exception {
		var view = openView(HarnessTestView.ID, HarnessTestView.class);
		var viewer = requireTableViewer(view.viewer());
		var element = new Object();
		viewer.setInput(new Object[] { element });
		activatePart(view);
		select(viewer, element);
		assertPartSelection(view, viewer, element);

		clearSelection(viewer);
		assertTrue(viewer.getSelection().isEmpty());
		assertTrue(view.getSite().getSelectionProvider().getSelection().isEmpty());
		assertTrue(getWorkbenchWindow().getSelectionService().getSelection().isEmpty());
	}

	@Test
	public void runsVisibleViewToolBarActionsByLabel() throws Exception {
		var view = openView(HarnessTestView.ID, "toolbar", HarnessTestView.class);
		var toolBar = view.getViewSite().getActionBars().getToolBarManager();
		var runs = new ArrayList<String>();
		toolBar.add(action("&Direct", runs));
		var disabled = action("Disabled", runs);
		disabled.setEnabled(false);
		toolBar.add(disabled);
		var visiblePage = new SubToolBarManager(toolBar);
		visiblePage.add(action("From &Page", runs));
		visiblePage.setVisible(true);
		var hiddenPage = new SubToolBarManager(toolBar);
		hiddenPage.add(action("Hidden", runs));
		hiddenPage.setVisible(false);

		runViewToolBarAction(view, "Direct");
		runViewToolBarAction(view, "From Page");

		assertEquals(List.of("&Direct", "From &Page"), runs);
		for (var label : List.of("Disabled", "Hidden", "Missing")) {
			assertThrows(label, AssertionError.class, () -> runViewToolBarAction(view, label));
		}
		assertEquals(2, runs.size());
	}

	private static Action action(String text, List<String> runs) {
		return new Action(text) {
			@Override
			public void run() {
				runs.add(getText());
			}
		};
	}

	@Test
	public void publishesSelectionFromTheActivatedPart() throws Exception {
		var source = openView(HarnessTestView.ID, HarnessTestView.class);
		var active = openView(HarnessTestView.ID, "publication", HarnessTestView.class);
		var element = new Object();
		source.viewer().setInput(new Object[] { element });
		activatePart(active);

		publishSelection(source, source.viewer(), element);

		assertSame(source, getActivePage().getActivePart());
		assertEquals(new StructuredSelection(element), getWorkbenchWindow().getSelectionService().getSelection());
	}

	@Test
	public void rejectsInactivePartsAndMismatchedSelectionSources() throws Exception {
		var first = openView(HarnessTestView.ID, HarnessTestView.class);
		var second = openView(HarnessTestView.ID, "selection", HarnessTestView.class);
		var element = new Object();
		first.viewer().setInput(new Object[] { element });
		activatePart(second);
		select(first.viewer(), element);
		var inactive = assertThrows(AssertionError.class,
				() -> assertPartSelection(first, first.viewer(), element));
		assertTrue(inactive.getMessage(), inactive.getMessage().contains("active part"));
		assertSame(second, getActivePage().getActivePart());

		var other = new Object();
		second.viewer().setInput(new Object[] { other });
		select(second.viewer(), other);
		var wrongPartSelection = assertThrows(AssertionError.class,
				() -> assertPartSelection(second, first.viewer(), element));
		assertTrue(wrongPartSelection.getMessage(),
				wrongPartSelection.getMessage().contains("registered selection provider"));
		var wrongSource = assertThrows(AssertionError.class,
				() -> assertPartSelection(second, second.viewer(), element));
		assertTrue(wrongSource.getMessage(), wrongSource.getMessage().contains("part selection source"));
	}

	@Test
	public void reportsMismatchedAndDisposedViewers() {
		var shell = new Shell(getWorkbenchWindow().getShell());
		try {
			var viewer = new TableViewer(shell);
			assertSame(viewer, requireTableViewer(viewer));
			var wrongType = assertThrows(AssertionError.class, () -> requireTreeViewer(viewer));
			assertTrue(wrongType.getMessage(), wrongType.getMessage().contains("expected viewer"));
			assertTrue(wrongType.getMessage(), wrongType.getMessage().contains(TableViewer.class.getName()));
			viewer.getControl().dispose();
			var disposed = assertThrows(AssertionError.class, () -> requireTableViewer(viewer));
			assertTrue(disposed.getMessage(), disposed.getMessage().contains("missing or disposed"));
		} finally {
			shell.dispose();
		}
	}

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
	public void preservesPreExistingViewsAndDisposesOwnedSecondaryOnTeardown() throws Exception {
		var page = getActivePage();
		var primary = openView(HarnessTestView.ID, HarnessTestView.class);
		var occupied = openView(HarnessTestView.ID, SecondaryViewFixture.OCCUPIED_ID, HarnessTestView.class);
		var primaryReference = page.findViewReference(HarnessTestView.ID);
		var occupiedReference = page.findViewReference(HarnessTestView.ID, SecondaryViewFixture.OCCUPIED_ID);

		try {
			var result = FixtureRunner.run(SecondaryViewFixture.class);
			assertEquals(result.getFailures().toString(), 0, result.getFailureCount());
			assertEquals(1, result.getRunCount());
			assertSame(primaryReference, page.findViewReference(HarnessTestView.ID));
			assertSame(occupiedReference, page.findViewReference(HarnessTestView.ID, SecondaryViewFixture.OCCUPIED_ID));
			assertSame(primary, findView(HarnessTestView.ID));
			assertSame(occupied, findView(HarnessTestView.ID, SecondaryViewFixture.OCCUPIED_ID));
			assertNull(page.findViewReference(HarnessTestView.ID, SecondaryViewFixture.OWNED_ID));
			assertTrue("The owned secondary view's table was not disposed", SecondaryViewFixture.ownedTable.isDisposed());
		} finally {
			SecondaryViewFixture.ownedTable = null;
		}
	}

	/**
	 * Reuses existing views and leaves a new secondary view to inherited cleanup.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class SecondaryViewFixture extends AbstractWorkbenchTest {
		private static final String OCCUPIED_ID = "outer-fixture";
		private static final String OWNED_ID = "inner-fixture";
		private static Table ownedTable;

		@FixtureRunner.Body
		public void reusesExistingViewsAndOpensOwnedSecondary() throws Exception {
			var primary = findView(HarnessTestView.ID);
			var occupied = findView(HarnessTestView.ID, OCCUPIED_ID);
			assertSame(primary, openView(HarnessTestView.ID));
			assertSame(occupied, openView(HarnessTestView.ID, OCCUPIED_ID));

			var owned = openView(HarnessTestView.ID, OWNED_ID, HarnessTestView.class);
			assertNotSame(occupied, owned);
			ownedTable = owned.viewer().getTable();
			assertFalse(ownedTable.isDisposed());
		}
	}

	@Test
	public void routesSaveToTheActiveSaveableView() throws Exception {
		var view = openView(HarnessSaveableView.ID, HarnessSaveableView.class);
		var saveId = IWorkbenchCommandConstants.FILE_SAVE;
		activatePart(view);
		view.edit();
		try {
			waitUntil("Save enabled for the fixture view", 5000, workbenchCommand(saveId)::isEnabled);
			saveActivePart();
			assertFalse(view.isDirty());
		} finally {
			if (view.isDirty()) {
				view.doSave(new NullProgressMonitor());
			}
		}
	}

	@Test
	public void savesPartDirectlyWithoutActivatingIt() throws Exception {
		var view = openView(HarnessSaveableView.ID, HarnessSaveableView.class);
		var active = openView(HarnessTestView.ID, HarnessTestView.class);
		activatePart(active);
		view.edit();

		savePartDirectly(view);

		assertFalse(view.isDirty());
		assertSame(active, getActivePage().getActivePart());
	}

	@Test
	public void reportsDirectSaveRefusedThroughItsMonitor() throws Exception {
		var view = openView(HarnessSaveableView.ID, HarnessSaveableView.class);
		view.edit();
		view.refuseSave = true;
		try {
			var failure = assertThrows(AssertionError.class, () -> savePartDirectly(view));
			assertTrue(failure.getMessage(), failure.getMessage().contains("was cancelled"));
			assertTrue(view.isDirty());
		} finally {
			view.refuseSave = false;
			view.doSave(new NullProgressMonitor());
		}
	}

	@Test
	public void reportsTheCommandIdAndCauseWhenExecutionFails() {
		var commandId = "org.eclipse.emf.parsley.ui.junit4.tests.undefinedCommand";
		var failure = assertThrows(AssertionError.class, () -> executeWorkbenchCommand(commandId));
		assertTrue(failure.getMessage().contains(commandId));
		assertTrue(failure.getCause() instanceof NotDefinedException);
	}

	@Test
	public void refusesToCloseDirtyViewWithoutSaveOnClose() throws Exception {
		var view = openView(HarnessSaveableView.ID, HarnessSaveableView.class);
		try {
			view.edit();
			assertTrue(view.isDirty());
			assertFalse(view.isSaveOnCloseNeeded());
			var failure = assertThrows(AssertionError.class, () -> closeView(HarnessSaveableView.ID));
			assertTrue(failure.getMessage(), failure.getMessage().contains("requires a save before closing"));
			assertSame(view, findView(HarnessSaveableView.ID));
			assertTrue(view.isDirty());
		} finally {
			view.doSave(new NullProgressMonitor());
		}
		closeView(HarnessSaveableView.ID);
		assertNull(findView(HarnessSaveableView.ID));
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
			var result = FixtureRunner.run(FailingSetupFixture.class);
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

		@FixtureRunner.Body
		public void testBodyIsSkipped() {
			fail("test body ran after failed setup");
		}
	}
}
