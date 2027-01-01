/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.BOOK__AUTHOR;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.PERSON__FIRST_NAME;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogAllowingProgress;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogs;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.emf.common.command.CompoundCommand;
import org.eclipse.emf.common.ui.URIEditorInput;
import org.eclipse.emf.common.ui.editor.ProblemEditorPart;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.resource.impl.URIHandlerImpl;
import org.eclipse.emf.edit.command.RemoveCommand;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.EmfParsleyActivator;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.junit4.util.LogAppenderTestRule;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.RuleChain;
import org.junit.runners.model.MultipleFailureException;
import org.junit.runners.model.Statement;

/**
 * Exercises how the contributed tree editor loads, reports and saves its
 * resources.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorPersistenceWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private final LogAppenderTestRule parsleyLog = new LogAppenderTestRule(EmfParsleyActivator.class);

	// captured messages no longer reach the console, so report them with any other failure
	@Rule
	public final RuleChain failOnParsleyLogMessages = RuleChain.outerRule(parsleyLog)
			.around((base, description) -> new Statement() {
				@Override
				public void evaluate() throws Throwable {
					List<Throwable> failures = new ArrayList<>();
					try {
						base.evaluate();
					} catch (Throwable failure) {
						failures.add(failure);
					}
					try {
						parsleyLog.assertEmpty();
					} catch (AssertionError unexpectedMessages) {
						failures.add(unexpectedMessages);
					}
					MultipleFailureException.assertEmpty(failures);
				}
			});

	private static final int TIMEOUT_MILLIS = 5000;
	private static final String EDITED_NAME = "Edited name";
	private static final String FIXTURE_NAME = "My Library";
	private static final String SAVE_AS_TITLE = "Resource";
	private static final String SAVE_ON_CLOSE_TITLE = "Save Resource";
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

	private static final String REFERENCING_LIBRARY_WITH_UNKNOWN_FEATURE = REFERENCING_LIBRARY
			.replace("name=\"Referencing\"", "name=\"Referencing\" unknownFeature=\"value\"");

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
	public void showsProblemsPageWhenResourceCannotBeWritten() throws CoreException {
		var source = openLibraryEditorFixture();
		editLibraryName(source, EDITED_NAME);

		var refusedWrites = failWritesDuring(source.resource(), () -> source.editor().doSave(new NullProgressMonitor()));

		assertEquals(List.of(source.resource().getURI()), refusedWrites);
		var problem = onlyProblem(awaitProblemsPage(source.editor(), TIMEOUT_MILLIS));
		assertEquals(Diagnostic.ERROR, problem.getSeverity());
		assertEquals("Problems encountered in file \"" + source.resource().getURI() + "\"", problem.getMessage());
		assertEquals(WRITE_FAILURE, problem.getException().getMessage());
		assertEquals(EDITED_NAME, source.library().getName());
		assertEquals(FIXTURE_NAME, persistedLibrary(source.file()).getName());
	}

	@Test
	public void savesRemainingResourcesAfterWriteFailure() throws CoreException {
		var source = openEditorOfTwoResources();
		editBothResources(source);

		var refusedWrites = failWritesDuring(source.root().eResource(),
				() -> source.editor().doSave(new NullProgressMonitor()));

		assertEquals(List.of(platformResourceURI(source.referencing())), refusedWrites);
		awaitProblemsOf(awaitProblemsPage(source.editor(), TIMEOUT_MILLIS), source.referencing());
		assertEquals("Referencing", persistedLibrary(source.referencing()).getName());
		assertEquals(EDITED_NAME, persistedWriterName(source));
	}

	@Test
	public void keepsUnsavedChangesWhenResourceCannotBeWritten() throws CoreException {
		var source = openEditorOfTwoResources();
		var editor = source.editor();

		withDirtyNotifications(editor, notifications -> {
			editBothResources(source);
			awaitDirtyNotifications(editor, notifications, List.of(true));
			var monitor = new NullProgressMonitor();

			var refusedWrites = failWritesDuring(source.author().eResource(), () -> editor.doSave(monitor));

			assertEquals(List.of(platformResourceURI(source.writers())), refusedWrites);
			assertPartiallySaved(source);
			assertTrue("The save was not cancelled", monitor.isCanceled());
			assertEquals(List.of(true), notifications);
		});
	}

	@Test
	public void keepsUnsavedChangesWhenActivatedAfterPartialSave() throws CoreException {
		var source = openEditorOfTwoResources();
		awaitLaterTimeStamp(source.root().eResource());
		editBothResources(source);
		var unrelated = openLibraryTreeEditor(source.referencing().getProject().getFile(LibraryFixtures.MODEL_FILENAME));
		failWritesDuring(source.author().eResource(), () -> source.editor().doSave(new NullProgressMonitor()));
		awaitQueuedWorkspaceHandling();
		assertSame("The saved editor is inactive", unrelated, getActivePage().getActiveEditor());

		// no question about a conflict with the editor's own partial save
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> activatePart(source.editor()));

		assertPartiallySaved(source);
	}

	@Test
	public void keepsUnsavedChangesWhenSaveWithoutMonitorFails() throws CoreException {
		var source = openEditorOfTwoResources();
		editBothResources(source);

		failWritesDuring(source.author().eResource(), () -> source.editor().doSave(null));

		assertPartiallySaved(source);
	}

	@Test
	public void savesUnsavedChangesAfterWriteFailureIsResolved() throws CoreException {
		var source = openEditorOfTwoResources();
		var editor = source.editor();
		var stack = editor.getEditingDomain().getCommandStack();

		withDirtyNotifications(editor, notifications -> {
			editBothResources(source);
			awaitDirtyNotifications(editor, notifications, List.of(true));
			failWritesDuring(source.author().eResource(), this::saveActivePart);
			assertPartiallySaved(source);
			var problems = awaitProblemsPage(editor, TIMEOUT_MILLIS);

			// checks that the editor is clean and the monitor is not cancelled
			savePartDirectly(editor);

			assertEquals(EDITED_NAME, persistedWriterName(source));
			assertEquals(List.of(true, false), notifications);
			assertEquals(Diagnostic.OK, problems.getDiagnostic().getSeverity());
			stack.undo();
			assertTrue("Undo leaves the new save point", editor.isDirty());
			stack.redo();
			assertFalse("Redo returns to the new save point", editor.isDirty());
		});
	}

	@Test
	public void closesWithSaveOnlyWhenSaveSucceeds() throws CoreException {
		var source = openEditorOfTwoResources();
		editBothResources(source);

		failWritesDuring(source.author().eResource(),
				() -> assertFalse("The editor was closed", closeSavingChanges(source.editor())));

		assertSame(source.editor(), findEditor(source.referencing(), TREE_EDITOR_ID));
		assertPartiallySaved(source);

		assertTrue("The editor was not closed", closeSavingChanges(source.editor()));

		assertNull(findEditor(source.referencing(), TREE_EDITOR_ID));
		assertEquals(EDITED_NAME, persistedWriterName(source));
	}

	@Test
	public void keepsUnsavedChangesWhenSaveOperationFails() throws CoreException {
		var source = openEditorOfTwoResources();
		editBothResources(source);
		var monitor = new NullProgressMonitor();

		failSaveOperationDuring(source, new IllegalStateException("Fixture save operation failed"),
				() -> source.editor().doSave(monitor));

		assertPartiallySaved(source);
		assertTrue("The save was not cancelled", monitor.isCanceled());
	}

	@Test
	public void keepsUnsavedChangesWhenSaveOperationIsInterrupted() throws CoreException {
		var source = openEditorOfTwoResources();
		editBothResources(source);
		var monitor = new NullProgressMonitor();
		boolean interrupted;

		try {
			// the progress dialog reports a cancelled operation as an interruption
			failSaveOperationDuring(source, new OperationCanceledException(), () -> source.editor().doSave(monitor));
		} finally {
			// the following events and tests need a UI thread that is not interrupted
			interrupted = Thread.interrupted();
		}

		assertTrue("The interrupted state was not restored", interrupted);
		assertPartiallySaved(source);
		assertTrue("The save was not cancelled", monitor.isCanceled());
	}

	@Test
	public void skipsEmptyResourceOfMissingFileWithoutLoggingErrors() throws CoreException {
		var project = importLibraryModel().getProject();
		var editor = openLibraryTreeEditor(createFile(project, "Referencing.extlibrary", REFERENCING_LIBRARY));
		var domain = editor.getEditingDomain();
		var root = (Library) domain.getResourceSet().getResources().getFirst().getContents().getFirst();
		// resolving the reference to the missing file leaves an empty resource in the resource set
		assertTrue(((Book) root.getStock().getFirst()).getAuthor().eIsProxy());
		var missing = domain.getResourceSet().getResources().get(1);
		assertTrue(missing.getContents().isEmpty());
		domain.getCommandStack().execute(SetCommand.create(domain, root, LIBRARY__NAME, EDITED_NAME));

		savePartDirectly(editor);

		assertFalse(project.getFile("Writers.extlibrary").exists());
		parsleyLog.assertEmpty();
	}

	@Test
	public void savesReferencedResourceWhoseContentsWereDeleted() throws CoreException {
		var project = importLibraryModel().getProject();
		var writers = createFile(project, "Writers.extlibrary", WRITERS_LIBRARY);
		var editor = openLibraryTreeEditor(createFile(project, "Referencing.extlibrary", REFERENCING_LIBRARY));
		var domain = editor.getEditingDomain();
		var root = (Library) domain.getResourceSet().getResources().getFirst().getContents().getFirst();
		var book = (Book) root.getStock().getFirst();
		var writersRoot = book.getAuthor().eContainer();
		var writersResource = writersRoot.eResource();
		var removal = new CompoundCommand(List.of(SetCommand.create(domain, book, BOOK__AUTHOR, null),
				new RemoveCommand(domain, writersResource.getContents(), writersRoot)));
		assertTrue(removal.canExecute());
		domain.getCommandStack().execute(removal);
		assertTrue(writersResource.getContents().isEmpty());

		savePartDirectly(editor);

		assertTrue(new ResourceSetImpl().getResource(platformResourceURI(writers), true).getContents().isEmpty());
	}

	@Test
	public void showsProblemsPageForFileWithLoadErrors() throws CoreException {
		var file = createFile(importLibraryModel().getProject(), "Unknown.extlibrary", LIBRARY_WITH_UNKNOWN_FEATURE);

		var editor = openLibraryTreeEditor(file);

		var diagnostic = awaitProblemsPage(editor, TIMEOUT_MILLIS).getDiagnostic();
		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertEquals("Problems encountered in file \"" + platformResourceURI(file) + "\"",
				diagnostic.getChildren().getFirst().getMessage());
		// the page labels come from the resources of the EMF Ecore editor
		var tabs = (CTabFolder) editorTreeViewer(editor).getTree().getParent();
		assertEquals(List.of("Ecore", "Problems"), Arrays.stream(tabs.getItems()).map(CTabItem::getText).toList());
	}

	@Test
	public void forgetsProblemsOfResourceRemovedFromResourceSet() throws CoreException {
		var project = importLibraryModel().getProject();
		var writersFile = createFile(project, "Writers.extlibrary", LIBRARY_WITH_UNKNOWN_FEATURE);
		var file = createFile(project, "Referencing.extlibrary", REFERENCING_LIBRARY_WITH_UNKNOWN_FEATURE);
		var editor = openLibraryTreeEditor(file);
		var problems = awaitProblemsPage(editor, TIMEOUT_MILLIS);
		var resourceSet = editor.getEditingDomain().getResourceSet();
		var root = (Library) resourceSet.getResources().getFirst().getContents().getFirst();
		// resolving the reference demand-loads the second resource into the editor's resource set
		assertTrue(((Book) root.getStock().getFirst()).getAuthor().eIsProxy());
		awaitProblemsOf(problems, file, writersFile);

		resourceSet.getResources().remove(resourceSet.getResource(platformResourceURI(writersFile), false));

		awaitProblemsOf(problems, file);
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
	public void reloadsExternalChangeAfterSaveAsNewFile() throws CoreException {
		var source = openLibraryEditorFixture();
		var resource = source.resource();
		var copy = source.file().getProject().getFile("Copy.extlibrary");
		awaitLaterTimeStamp(resource);
		runWithExpectedDialogAllowingProgress(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS,
				source.editor()::doSaveAs, SAVE_AS_TITLE, chooseResource(copy, "OK"));
		assertEquals(FIXTURE_NAME, persistedLibrary(copy).getName());
		awaitLaterTimeStamp(resource);

		replaceFileContents(copy, WRITERS_LIBRARY);

		waitUntil("reload of the changed copy", TIMEOUT_MILLIS, () -> !resource.getContents().isEmpty()
				&& "Writers".equals(((Library) resource.getContents().getFirst()).getName()));
		assertFalse(source.editor().isDirty());
	}

	@Test
	public void keepsResourceAndChangesWhenSaveAsIsCancelled() throws CoreException {
		var source = openLibraryEditorFixture();
		editLibraryName(source, EDITED_NAME);
		var input = source.editor().getEditorInput();
		var copy = source.file().getProject().getFile("Copy.extlibrary");

		runWithExpectedDialog(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, source.editor()::doSaveAs,
				SAVE_AS_TITLE, chooseResource(copy, "Cancel"));

		assertEquals(platformResourceURI(source.file()), source.resource().getURI());
		assertSame(input, source.editor().getEditorInput());
		assertEquals(source.file().getName(), source.editor().getPartName());
		assertSame(source.library(), source.resource().getContents().getFirst());
		assertEquals(EDITED_NAME, source.library().getName());
		assertTrue(source.editor().isDirty());
		assertFalse(copy.exists());
		assertEquals(FIXTURE_NAME, persistedLibrary(source.file()).getName());
	}

	private void awaitProblemsOf(ProblemEditorPart problems, IFile... files) {
		var expected = Arrays.stream(files)
				.map(file -> "Problems encountered in file \"" + platformResourceURI(file) + "\"").toList();
		waitUntil("only the problems of " + Arrays.toString(files), TIMEOUT_MILLIS, () -> expected
				.equals(problems.getDiagnostic().getChildren().stream().map(Diagnostic::getMessage).toList()));
	}

	/**
	 * An editor of a file whose resource set also holds a second, independently
	 * persisted resource.
	 */
	private record TwoResourcesFixture(EmfTreeEditor editor, IFile referencing, IFile writers, Library root,
			Writer author) {
	}

	private TwoResourcesFixture openEditorOfTwoResources() throws CoreException {
		var project = importLibraryModel().getProject();
		var writers = createFile(project, "Writers.extlibrary", WRITERS_LIBRARY);
		var referencing = createFile(project, "Referencing.extlibrary", REFERENCING_LIBRARY);
		var editor = openLibraryTreeEditor(referencing);
		var resources = editor.getEditingDomain().getResourceSet().getResources();
		var root = (Library) resources.getFirst().getContents().getFirst();
		// resolving the reference demand-loads the second resource into the editor's resource set
		var author = ((Book) root.getStock().getFirst()).getAuthor();
		assertEquals(List.of(root.eResource(), author.eResource()), resources);
		return new TwoResourcesFixture(editor, referencing, writers, root, author);
	}

	private static void editBothResources(TwoResourcesFixture source) {
		var domain = source.editor().getEditingDomain();
		var command = new CompoundCommand(
				List.of(SetCommand.create(domain, source.root(), LIBRARY__NAME, EDITED_NAME),
						SetCommand.create(domain, source.author(), PERSON__FIRST_NAME, EDITED_NAME)));
		assertTrue(command.canExecute());
		domain.getCommandStack().execute(command);
		assertTrue(source.editor().isDirty());
	}

	/**
	 * Checks that the first resource was saved, the second was not, and the
	 * editor still holds the unsaved change.
	 */
	private void assertPartiallySaved(TwoResourcesFixture source) {
		assertEquals(EDITED_NAME, persistedLibrary(source.referencing()).getName());
		assertEquals("Referenced", persistedWriterName(source));
		assertEquals(EDITED_NAME, source.author().getFirstName());
		assertTrue("The editor lost track of its unsaved changes", source.editor().isDirty());
	}

	private String persistedWriterName(TwoResourcesFixture source) {
		return persistedLibrary(source.writers()).getWriters().getFirst().getFirstName();
	}

	/**
	 * Requests the close from the workbench and confirms Save in its prompt.
	 *
	 * @return whether the workbench closed the editor
	 */
	private boolean closeSavingChanges(EmfTreeEditor editor) {
		var closed = new boolean[1];
		runWithExpectedDialogAllowingProgress(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS,
				() -> closed[0] = getActivePage().closeEditor(editor, true), SAVE_ON_CLOSE_TITLE,
				dialog -> pressDialogButton(dialog, "Save"));
		return closed[0];
	}

	/**
	 * Makes the check whether the second resource is read-only fail, which ends
	 * the whole save after the first resource was saved.
	 */
	private static void failSaveOperationDuring(TwoResourcesFixture source, RuntimeException failure,
			Runnable operation) {
		var domain = source.editor().getEditingDomain();
		var uri = source.author().eResource().getURI();
		var handlers = domain.getResourceSet().getURIConverter().getURIHandlers();
		var failingHandler = new URIHandlerImpl() {
			@Override
			public boolean canHandle(URI candidate) {
				return uri.equals(candidate);
			}

			@Override
			public Map<String, ?> getAttributes(URI candidate, Map<?, ?> options) {
				throw failure;
			}
		};
		// as on activation, so that the save checks the resource again
		domain.getResourceToReadOnlyMap().clear();
		handlers.add(0, failingHandler);
		try {
			operation.run();
		} finally {
			handlers.remove(failingHandler);
		}
	}

	private static Diagnostic onlyProblem(ProblemEditorPart problems) {
		var children = problems.getDiagnostic().getChildren();
		assertEquals(1, children.size());
		return children.getFirst();
	}

	private static Consumer<Shell> chooseResource(IFile file, String button) {
		return dialog -> {
			assertAndGetUniqueDescendant(dialog, Text.class, Text::isVisible, "resource URI field")
					.setText(platformResourceURI(file).toString());
			pressDialogButton(dialog, button);
		};
	}

	private Library persistedLibrary(IFile file) {
		return (Library) reloadPersistedModel(file).getContents().getFirst();
	}
}
