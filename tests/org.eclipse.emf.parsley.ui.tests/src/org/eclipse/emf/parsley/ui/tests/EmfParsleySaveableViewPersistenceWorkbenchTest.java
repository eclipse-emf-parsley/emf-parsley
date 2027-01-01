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

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogs;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_VALIDATION__NOT_EMPTY;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.TEST_CONTAINER__OBJECTS_FOR_VALIDATION;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertWriterRemoved;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.edit.command.AddCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.examples.library.AudioVisualItem;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Borrower;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.Expectation;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForValidation;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.models.testmodels.TestContainer;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsFactory;
import org.eclipse.emf.parsley.tests.views.ViewsSaveableTreeFormView;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableTreeView;
import org.eclipse.jface.viewers.TreeViewer;
import org.junit.Test;

/**
 * Specifies how a saveable view loads, tracks and saves its resource. These
 * responsibilities are shared by every saveable view, so representative
 * contributions exercise them once.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableViewPersistenceWorkbenchTest extends AbstractSaveableViewWorkbenchTest {

	private static final String VALIDATING_VIEW_ID = VIEW_PREFIX;
	private static final String EDITED_NAME = "Edited name";
	private static final String CORRECTED_VALUE = "Corrected valid value";
	private static final Expectation VALIDATION_ERRORS =
			new Expectation("Validation Errors", "Problems encountered during validation", "OK");

	@Test
	public void notifiesDirtyStateWhenCommandChangesItsResource() throws CoreException {
		var fixture = openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class, TreeViewer.class);
		var view = fixture.view();

		withDirtyNotifications(view, notifications -> {
			fixture.stack().execute(SetCommand.create(view.getEditingDomain(), fixture.model(), LIBRARY__NAME,
					EDITED_NAME));

			assertTrue(view.isDirty());
			assertTrue(view.isSaveOnCloseNeeded());
			awaitDirtyNotifications(view, notifications, List.of(true));
		});
	}

	@Test
	public void notifiesCleanStateAfterSave() throws CoreException {
		var fixture = openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class, TreeViewer.class);
		var view = fixture.view();

		withDirtyNotifications(view, notifications -> {
			fixture.stack().execute(SetCommand.create(view.getEditingDomain(), fixture.model(), LIBRARY__NAME,
					EDITED_NAME));
			awaitDirtyNotifications(view, notifications, List.of(true));

			savePartDirectly(view);

			assertEquals(List.of(true, false), notifications);
			assertFalse(fixture.stack().isSaveNeeded());
		});
	}

	@Test
	public void persistsDeletionWithClearedReferences() throws CoreException {
		var fixture = openLibraryView(TREE_VIEW_ID, TestSaveableTreeView.class, TreeViewer.class);
		var writer = fixture.model().getWriters().getFirst();
		execute(fixture, DeleteCommand.create(fixture.view().getEditingDomain(), writer));

		savePartDirectly(fixture.view());

		var resource = reloadPersistedModel(fixture.file());
		assertTrue("Reload warnings: " + resource.getWarnings(), resource.getWarnings().isEmpty());
		var persisted = (Library) resource.getContents().getFirst();
		assertWriterRemoved(persisted);
		assertEquals("My Library", persisted.getName());
		assertEquals(List.of("Lorenzo's Book", "Another Book", "My Video", "My Damaged Video"),
				persisted.getStock().stream().map(item -> item instanceof Book book ? book.getTitle()
						: ((AudioVisualItem) item).getTitle()).toList());
		assertEquals(List.of("Foo"), persisted.getBorrowers().stream().map(Borrower::getFirstName).toList());
	}

	@Test
	public void initializesMissingResourceWithoutCreatingFile() throws CoreException {
		var fixture = openMissingTestContainer();
		var container = fixture.model();

		assertEquals("Test Container",
				assertAndGetUniqueItemByData(fixture.viewer().getTree().getItems(), container).getText());
		assertEquals(1, container.getClassesForControls().size());
		assertEquals(List.of("First Class With Name", "Second Class With Name"),
				container.getClassesWithName().stream().map(ClassWithName::getName).toList());
		assertFalse(fixture.view().isDirty());
		assertFalse(fixture.file().exists());
	}

	@Test
	public void refusedSaveCancelsMonitorAndKeepsUnsavedChanges() throws CoreException {
		var fixture = openMissingTestContainer();
		var view = fixture.view();
		addInvalidObject(fixture);
		var monitor = new NullProgressMonitor();

		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> view.doSave(monitor),
				VALIDATION_ERRORS);

		assertTrue(monitor.isCanceled());
		assertTrue(view.isDirty());
		assertTrue(fixture.stack().isSaveNeeded());
		assertFalse(fixture.file().exists());
	}

	@Test
	public void savesInSamePartAfterRefusedSave() throws CoreException {
		var fixture = openMissingTestContainer();
		var view = fixture.view();
		var invalid = addInvalidObject(fixture);
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS,
				() -> view.doSave(new NullProgressMonitor()), VALIDATION_ERRORS);
		execute(fixture, SetCommand.create(view.getEditingDomain(), invalid, CLASS_FOR_VALIDATION__NOT_EMPTY,
				CORRECTED_VALUE));

		savePartDirectly(view);

		var persisted = (TestContainer) reloadPersistedModel(fixture.file()).getContents().getFirst();
		assertEquals(List.of(CORRECTED_VALUE),
				persisted.getObjectsForValidation().stream().map(ClassForValidation::getNotEmpty).toList());
	}

	private SaveableViewFixture<TreeViewer, TestContainer> openMissingTestContainer() throws CoreException {
		var file = createProject(LibraryFixtures.PROJECT_NAME).getFile("TestContainer.xmi");
		assertFalse(file.exists());
		return openSaveableView(file, VALIDATING_VIEW_ID, ViewsSaveableTreeFormView.class, TreeViewer.class,
				TestContainer.class);
	}

	private ClassForValidation addInvalidObject(SaveableViewFixture<TreeViewer, TestContainer> fixture) {
		var invalid = TestmodelsFactory.eINSTANCE.createClassForValidation();
		execute(fixture, AddCommand.create(fixture.view().getEditingDomain(), fixture.model(),
				TEST_CONTAINER__OBJECTS_FOR_VALIDATION, invalid));
		return invalid;
	}

	private static void execute(SaveableViewFixture<?, ?> fixture, Command command) {
		assertTrue(command.canExecute());
		fixture.stack().execute(command);
	}
}
