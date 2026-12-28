/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.swtbot;

import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.widgetOfType;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.withText;
import static org.eclipse.swtbot.swt.finder.waits.Conditions.shellCloses;
import static org.eclipse.swtbot.swt.finder.waits.Conditions.waitForShell;
import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.util.Set;
import java.util.function.BooleanSupplier;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestConfirmingLibraryView;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.swt.finder.SWTBot;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCTabItem;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.PlatformUI;
import org.junit.After;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Exercises the view tab's close button on the contributed Library view.
 *
 * @author Lorenzo Bettini
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EmfParsleySaveableViewCloseTabTest {

	private static final String VIEW_ID = "org.eclipse.emf.parsley.tests.views.confirmingLibrary";
	private static final String ORIGINAL_NAME = "My Library";
	private static final String EDITED_NAME = "Library edited before tab close";
	private static final int MODAL_STYLES = SWT.PRIMARY_MODAL | SWT.APPLICATION_MODAL | SWT.SYSTEM_MODAL | SWT.SHEET;
	private static final int TIMEOUT_MILLIS = 5000;

	private final SWTWorkbenchBot bot = new SWTWorkbenchBot();
	private final IWorkbench workbench = PlatformUI.getWorkbench();
	private final Display display = workbench.getDisplay();
	private IProject project;
	private IWorkbenchPage page;
	private IViewReference reference;
	private Shell owner;
	private Set<Shell> shellsBeforeClose;
	private TestConfirmingLibraryView view;
	private Control viewer;
	private Resource liveResource;
	private Command edit;
	private boolean dirtyNotification;
	private int closeEvents;
	private final IPropertyListener dirtyListener = (source, property) -> {
		if (source == view && property == ISaveablePart.PROP_DIRTY && view.isDirty()) {
			dirtyNotification = true;
		}
	};
	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partClosed(IWorkbenchPartReference part) {
			if (part == reference) {
				closeEvents++;
			}
		}
	};

	@Test
	public void savesDirtyLibraryFromTabClose() throws Exception {
		display.syncExec(this::preparePage);
		var model = createLibraryModel();
		var original = read(model);
		var uri = URI.createPlatformResourceURI(model.getFullPath().toString(), true);
		openOwnedView();

		var part = bot.viewById(VIEW_ID);
		assertSame(reference, part.getViewReference());
		var title = display.syncCall(reference::getPartName);
		var tab = new SWTBot(owner).cTabItem(title);
		display.syncExec(() -> editLibrary(tab, uri));
		await("dirty property event from the contributed view", () -> dirtyNotification);
		assertEquals(ORIGINAL_NAME, persistedName(uri));
		assertArrayEquals(original, read(model));

		saveFromTabClose(tab, title);

		await("close event for the contributed view", () -> closeEvents != 0);
		display.syncExec(() -> {
			assertEquals("One close event for the owned reference", 1, closeEvents);
			assertNull("The page must remove the view reference", page.findViewReference(VIEW_ID));
			assertTrue("The viewer must be disposed", viewer.isDisposed());
		});
		assertEquals(EDITED_NAME, persistedName(uri));
	}

	private IFile createLibraryModel() throws Exception {
		var root = ResourcesPlugin.getWorkspace().getRoot();
		var candidate = root.getProject(LibraryFixtures.PROJECT_NAME);
		assertFalse("The test requires its own project", candidate.exists());
		assertTrue("The fixture project path must be unused",
				Files.notExists(root.getLocation().append(candidate.getName()).toFile().toPath(),
						LinkOption.NOFOLLOW_LINKS));
		candidate.create(null);
		project = candidate;
		project.open(null);
		var model = project.getFile(LibraryFixtures.MODEL_FILENAME);
		try (var input = LibraryFixtures.bundle().getEntry(LibraryFixtures.MODEL_ENTRY).openStream()) {
			model.create(input, false, null);
		}
		return model;
	}

	private void preparePage() {
		var intro = workbench.getIntroManager().getIntro();
		if (intro != null) {
			assertTrue(workbench.getIntroManager().closeIntro(intro));
		}
		var window = workbench.getActiveWorkbenchWindow();
		owner = window.getShell();
		page = window.getActivePage();
		assertNull("The test requires its own view", page.findViewReference(VIEW_ID));
	}

	private void openOwnedView() throws Exception {
		display.syncCall(() -> {
			assertNull("The test requires its own view", page.findViewReference(VIEW_ID));
			try {
				view = (TestConfirmingLibraryView) page.showView(VIEW_ID);
			} finally {
				reference = page.findViewReference(VIEW_ID);
			}
			page.addPartListener(partListener);
			view.addPropertyListener(dirtyListener);
			return null;
		});
	}

	private void editLibrary(SWTBotCTabItem tab, URI uri) {
		assertSame(view, reference.getView(false));
		assertSame(view, page.getActivePart());
		viewer = view.getViewer().getControl();
		assertTrue("The test requires a visible Library viewer", viewer.isVisible());
		assertSame(tab.widget, tab.widget.getParent().getSelection());
		var tabControl = tab.widget.getControl();
		Control child = viewer;
		while (child != null && child != tabControl) {
			child = child.getParent();
		}
		assertTrue("The selected tab must contain the test-owned viewer", child != null);

		var domain = view.getEditingDomain();
		liveResource = (Resource) view.getViewer().getInput();
		assertEquals(uri, liveResource.getURI());
		assertSame(domain.getResourceSet(), liveResource.getResourceSet());
		var library = (Library) liveResource.getContents().getFirst();
		assertEquals(ORIGINAL_NAME, library.getName());
		var stack = (BasicCommandStack) domain.getCommandStack();
		assertFalse(stack.isSaveNeeded());
		edit = SetCommand.create(domain, library, EXTLibraryPackage.Literals.LIBRARY__NAME, EDITED_NAME);
		assertTrue(edit.canExecute());
		stack.execute(edit);
		assertEquals(EDITED_NAME, library.getName());
		assertTrue(view.isDirty());
		assertTrue(stack.isSaveNeeded());
	}

	private void saveFromTabClose(SWTBotCTabItem tab, String partName) {
		shellsBeforeClose = display.syncCall(() -> Set.of(owner.getShells()));
		tab.close();
		var confirmation = waitForShell(withText("Save Resource"), owner);
		bot.waitUntil(confirmation, TIMEOUT_MILLIS);
		assertEquals("One Save Resource prompt", 1, confirmation.getAllMatches().size());
		var shell = confirmation.get(0);
		assertFalse("The confirmation must be new", shellsBeforeClose.contains(shell));
		var prompt = new SWTBotShell(shell);
		var dialog = prompt.bot();
		var labels = dialog.getFinder().findControls(widgetOfType(Label.class));
		assertTrue("The confirmation must name the owned view", display.syncCall(() -> labels.stream()
				.anyMatch(label -> label.getText().contains(partName))));
		dialog.button("Save").click();
		bot.waitUntil(shellCloses(prompt), TIMEOUT_MILLIS);
		shellsBeforeClose = null;
	}

	private void await(String description, BooleanSupplier condition) {
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() {
				return display.syncCall(condition::getAsBoolean);
			}

			@Override
			public String getFailureMessage() {
				return "No " + description;
			}
		}, TIMEOUT_MILLIS);
	}

	@After
	public void cleanUpOwnedFixture() throws Exception {
		if (page != null) {
			display.syncExec(() -> {
				if (shellsBeforeClose != null) {
					for (var shell : owner.getShells()) {
						if (!shellsBeforeClose.contains(shell) && (shell.getStyle() & MODAL_STYLES) != 0) {
							shell.close();
						}
					}
				}
				page.removePartListener(partListener);
				if (view != null) {
					view.removePropertyListener(dirtyListener);
				}
				if (reference != null && page.findViewReference(VIEW_ID) == reference) {
					if (view != null && view.isDirty()) {
						var stack = view.getEditingDomain().getCommandStack();
						assertSame("Cleanup may undo only the test's edit", edit, stack.getUndoCommand());
						stack.undo();
						assertFalse("Undo should leave the owned view clean", view.isDirty());
					}
					page.hideView(reference);
					assertNotSame("Retaining the project because the owned view is open",
							reference, page.findViewReference(VIEW_ID));
				}
			});
		}
		if (project != null) {
			project.delete(true, true, null);
		}
	}

	private String persistedName(URI uri) {
		var resource = new ResourceSetImpl().getResource(uri, true);
		assertNotSame(liveResource, resource);
		assertTrue(resource.getErrors().toString(), resource.getErrors().isEmpty());
		assertEquals(1, resource.getContents().size());
		return ((Library) resource.getContents().getFirst()).getName();
	}

	private static byte[] read(IFile modelFile) throws Exception {
		try (var input = modelFile.getContents()) {
			return input.readAllBytes();
		}
	}
}
