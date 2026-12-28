/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.swtbot;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.tests.views.library.TestConfirmingLibraryView;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CTabFolder;
import org.eclipse.swt.custom.CTabItem;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Listener;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotCTabItem;
import org.eclipse.ui.IPartListener2;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPartReference;
import org.eclipse.ui.PartInitException;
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
	private static final int TIMEOUT_SECONDS = 5;

	private IProject project;
	private IWorkbenchPage page;
	private IViewReference reference;
	private TestConfirmingLibraryView view;
	private Control viewer;
	private CTabItem tab;
	private BasicCommandStack stack;
	private boolean ownedProject;
	private final CountDownLatch dirtyNotification = new CountDownLatch(1);
	private final CountDownLatch closeEvent = new CountDownLatch(1);
	private final IPartListener2 partListener = new IPartListener2() {
		@Override
		public void partClosed(IWorkbenchPartReference part) {
			if (part == reference) {
				closeEvent.countDown();
			}
		}
	};

	@Test
	public void savesDirtyLibraryFromTabClose() throws Exception {
		var workbench = PlatformUI.getWorkbench();
		var display = workbench.getDisplay();
		project = ResourcesPlugin.getWorkspace().getRoot().getProject(LibraryFixtures.PROJECT_NAME);
		assertFalse("The test requires its own project", project.exists());
		project.create(new NullProgressMonitor());
		ownedProject = true;
		project.open(new NullProgressMonitor());
		var model = project.getFile(LibraryFixtures.MODEL_FILENAME);
		try (var input = LibraryFixtures.bundle().getEntry(LibraryFixtures.MODEL_ENTRY).openStream()) {
			model.create(input, false, new NullProgressMonitor());
		}
		byte[] original = read(model);
		var uri = URI.createPlatformResourceURI(model.getFullPath().toString(), true);
		display.syncCall(() -> {
			openAndEdit(uri);
			return null;
		});
		assertTrue("No dirty property event from the contributed view",
				dirtyNotification.await(TIMEOUT_SECONDS, TimeUnit.SECONDS));
		assertEquals(ORIGINAL_NAME, persistedName(uri));
		assertArrayEquals(original, read(model));

		var prompt = new AtomicBoolean();
		var saved = new AtomicBoolean();
		var existing = new ArrayList<Shell>();
		Listener onShow = event -> {
			if (!(event.widget instanceof Shell shell) || existing.contains(shell)
					|| shell.getParent() != page.getWorkbenchWindow().getShell()
					|| !"Save Resource".equals(shell.getText())) {
				return;
			}
			var contents = descendants(shell);
			if (contents.stream().filter(Label.class::isInstance).map(Label.class::cast)
					.noneMatch(label -> label.getText().contains(view.getPartName()))) {
				return;
			}
			prompt.set(true);
			var save = contents.stream().filter(Button.class::isInstance).map(Button.class::cast)
					.filter(button -> "Save".equals(button.getText().replace("&", ""))).findFirst();
			display.asyncExec(() -> {
				if (!shell.isDisposed()) {
					if (save.isPresent()) {
						saved.set(true);
						save.get().notifyListeners(SWT.Selection, new Event());
					} else {
						shell.close();
					}
				}
			});
		};
		display.syncExec(() -> {
			existing.addAll(List.of(display.getShells()));
			display.addFilter(SWT.Show, onShow);
		});
		try {
			new SWTBotCTabItem(tab).close();
			boolean closed = closeEvent.await(TIMEOUT_SECONDS, TimeUnit.SECONDS);
			String persisted = persistedName(uri);
			boolean disposed = display.syncCall(viewer::isDisposed);
			boolean referenceGone = display.syncCall(() -> page.findViewReference(VIEW_ID) == null);
			System.out.printf("Tab close: prompted=%s, closed=%s, disposed=%s, referenceGone=%s, disk=%s%n",
					prompt.get(), closed, disposed, referenceGone, persisted);
			assertTrue("Dirty tab closed without prompting; persisted Library name: " + persisted, prompt.get());
			assertTrue("The fixture prompt did not offer Save", saved.get());
			assertTrue("The workbench did not report close", closed);
			assertTrue("The viewer must be disposed", disposed);
			assertTrue("The page must remove the view reference", referenceGone);
			assertEquals(EDITED_NAME, persisted);
		} finally {
			display.syncExec(() -> display.removeFilter(SWT.Show, onShow));
		}
	}

	@After
	public void cleanUpOwnedFixture() throws Exception {
		if (page != null) {
			PlatformUI.getWorkbench().getDisplay().syncCall(() -> {
				page.removePartListener(partListener);
				if (reference != null && page.findViewReference(VIEW_ID) == reference) {
					if (stack != null && stack.isSaveNeeded()) {
						stack.undo();
					}
					assertFalse("Undo should leave the owned view clean", view.isDirty());
					page.hideView(reference);
					assertNull("Retaining the project because the owned view is open", page.findViewReference(VIEW_ID));
				}
				return null;
			});
		}
		if (ownedProject) {
			project.delete(true, true, new NullProgressMonitor());
		}
	}

	private void openAndEdit(URI uri) {
		var workbench = PlatformUI.getWorkbench();
		var intro = workbench.getIntroManager().getIntro();
		if (intro != null) {
			assertTrue(workbench.getIntroManager().closeIntro(intro));
		}
		page = workbench.getActiveWorkbenchWindow().getActivePage();
		assertNull("The test requires its own view", page.findViewReference(VIEW_ID));
		try {
			view = (TestConfirmingLibraryView) page.showView(VIEW_ID);
		} catch (PartInitException e) {
			throw new AssertionError("Could not open contributed Library view", e);
		}
		page.activate(view);
		reference = page.findViewReference(VIEW_ID);
		assertEquals(view, page.getActivePart());
		assertSame(view, reference.getView(false));
		page.addPartListener(partListener);
		viewer = view.getViewer().getControl();
		assertTrue("The test requires a visible Library viewer", viewer.isVisible());
		tab = tabForViewer();
		var domain = view.getEditingDomain();
		var resource = (Resource) view.getViewer().getInput();
		assertEquals(uri, resource.getURI());
		assertSame(domain.getResourceSet(), resource.getResourceSet());
		var library = (Library) resource.getContents().getFirst();
		assertEquals(ORIGINAL_NAME, library.getName());
		stack = (BasicCommandStack) domain.getCommandStack();
		assertFalse(stack.isSaveNeeded());
		view.addPropertyListener((source, property) -> {
			if (source == view && property == ISaveablePart.PROP_DIRTY && view.isDirty()) {
				dirtyNotification.countDown();
			}
		});
		var command = SetCommand.create(domain, library, EXTLibraryPackage.Literals.LIBRARY__NAME, EDITED_NAME);
		assertTrue(command.canExecute());
		stack.execute(command);
		assertEquals(EDITED_NAME, library.getName());
		assertTrue(view.isDirty());
		assertTrue(stack.isSaveNeeded());
	}

	private CTabItem tabForViewer() {
		Control child = viewer;
		for (var parent = child.getParent(); parent != null; parent = child.getParent()) {
			if (parent instanceof CTabFolder folder) {
				var selection = folder.getSelection();
				assertNotNull("The workbench tab must be selected", selection);
				assertSame("The tab must contain the test-owned viewer", child, selection.getControl());
				return selection;
			}
			child = parent;
		}
		throw new AssertionError("No workbench tab contains the Library viewer");
	}

	private static List<Control> descendants(Composite parent) {
		var result = new ArrayList<Control>();
		for (var child : parent.getChildren()) {
			result.add(child);
			if (child instanceof Composite composite) {
				result.addAll(descendants(composite));
			}
		}
		return result;
	}

	private static String persistedName(URI uri) {
		var resource = new ResourceSetImpl().getResource(uri, true);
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
