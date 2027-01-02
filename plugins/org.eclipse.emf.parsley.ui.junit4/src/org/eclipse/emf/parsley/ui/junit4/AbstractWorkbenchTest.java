/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4;

import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelection;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.eclipse.core.commands.Command;
import org.eclipse.core.commands.common.CommandException;
import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.ILogListener;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.parsley.junit4.ui.util.SwtEventWait;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IContributionManager;
import org.eclipse.jface.action.LegacyActionTools;
import org.eclipse.jface.action.StatusLineManager;
import org.eclipse.jface.action.SubContributionItem;
import org.eclipse.jface.action.SubStatusLineManager;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.IActionBars;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorReference;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchCommandConstants;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.intro.IIntroManager;
import org.eclipse.ui.intro.IIntroPart;
import org.eclipse.ui.part.FileEditorInput;
import org.eclipse.ui.part.IPage;
import org.eclipse.ui.part.PageBookView;
import org.eclipse.ui.views.properties.PropertySheet;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.rules.TestRule;
import org.junit.runners.model.MultipleFailureException;
import org.junit.runners.model.Statement;
import org.osgi.framework.Bundle;

/**
 * Base for JUnit 4 plug-in tests running on the workbench UI thread in a
 * dedicated test workspace. The display realm is active during setup, test
 * execution and teardown. Subclasses can use their own {@code @Before} and
 * {@code @After} methods for additional fixtures. Call the protected helpers
 * on the workbench UI thread after setup.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public abstract class AbstractWorkbenchTest {

	private static final int MAX_PENDING_DISPATCHES = 100;

	private static final int COMMAND_TIMEOUT_MILLIS = 5000;

	private static final int EDITOR_MATCH = IWorkbenchPage.MATCH_INPUT | IWorkbenchPage.MATCH_ID;

	private final List<IProject> ownedProjects = new ArrayList<>();
	private final List<IEditorReference> openedEditors = new ArrayList<>();
	private final List<IViewReference> openedViews = new ArrayList<>();
	private IWorkbench workbench;
	private Display display;
	private IWorkbenchWindow window;
	private IWorkbenchPage page;

	/**
	 * Scopes the workbench display realm over the entire per-test lifecycle.
	 */
	@Rule(order = Integer.MIN_VALUE)
	public final TestRule displayRealm = (base, description) -> new Statement() {
		@Override
		public void evaluate() throws Throwable {
			assertTrue("Launch this test with the PDE UI harness", PlatformUI.isWorkbenchRunning());
			var workbenchDisplay = PlatformUI.getWorkbench().getDisplay();
			assertSame("Run this test on the workbench UI thread", workbenchDisplay, Display.getCurrent());
			var failure = new Throwable[1];
			Realm.runWithDefault(DisplayRealm.getRealm(workbenchDisplay), () -> {
				try {
					base.evaluate();
				} catch (Throwable thrown) {
					failure[0] = thrown;
				}
			});
			if (failure[0] != null) {
				throw failure[0];
			}
		}
	};

	/**
	 * Runs the harness setup before subclass fixture setup, on the running
	 * workbench's UI thread. If Welcome closes, dispatches one bounded batch of
	 * pending events to let the presentation update before capturing the active
	 * window and page. The dispatch can leave events queued.
	 *
	 * @throws AssertionError if the workbench or its active window or page is
	 *         unavailable, the caller is off the UI thread, or Welcome cannot close
	 */
	@Before
	public final void setUpWorkbench() {
		assertTrue("Launch this test with the PDE UI harness", PlatformUI.isWorkbenchRunning());
		workbench = PlatformUI.getWorkbench();
		display = workbench.getDisplay();
		getDisplay();
		if (closeWelcomeIfOpen()) {
			processPendingEvents();
			getDisplay();
		}
		window = workbench.getActiveWorkbenchWindow();
		assertNotNull("The workbench has no active window", window);
		page = window.getActivePage();
		assertNotNull("The workbench window has no active page", page);
	}

	/**
	 * Closes owned editors without saving, then owned views, then deletes
	 * owned projects. Each group is cleaned up in reverse acquisition order.
	 * A saveable view must be clean and allow closing without a save.
	 * If a part remains open, projects are retained and reported.
	 * JUnit runs this after subclass teardown, including when setup fails.
	 *
	 * @throws Exception if a close fails or JUnit aggregates several failures
	 */
	@After
	public final void tearDownWorkbench() throws Exception {
		List<Throwable> failures = new ArrayList<>();
		for (IEditorReference reference : openedEditors.reversed()) {
			try {
				closeEditor(reference);
			} catch (Throwable failure) {
				failures.add(failure);
			}
		}
		for (IViewReference reference : openedViews.reversed()) {
			try {
				closeView(reference);
			} catch (Throwable failure) {
				failures.add(failure);
			}
		}
		if (!ownedProjects.isEmpty() && hasOpenOwnedParts()) {
			failures.add(new AssertionError("Retained projects because test-owned parts are still open: " + ownedProjects));
		} else {
			for (IProject project : ownedProjects.reversed()) {
				try {
					project.delete(true, true, null);
				} catch (Throwable failure) {
					failures.add(failure);
				}
			}
		}
		ownedProjects.clear();
		openedEditors.clear();
		openedViews.clear();
		MultipleFailureException.assertEmpty(failures);
	}

	private boolean hasOpenOwnedParts() {
		return openedEditors.stream().anyMatch(this::isOpen)
				|| openedViews.stream().anyMatch(this::isOpen);
	}

	/**
	 * @return the running Eclipse workbench used by this test
	 */
	protected final IWorkbench getWorkbench() {
		getDisplay();
		return workbench;
	}

	/**
	 * Returns the existing workbench display. The workbench owns its lifecycle.
	 *
	 * @return the live workbench display
	 * @throws AssertionError if setup has not obtained a live display or the
	 *         caller is off its UI thread
	 */
	protected final Display getDisplay() {
		assertTrue("Run this test on the workbench UI thread with useUIThread=true",
				display != null && !display.isDisposed() && Display.getCurrent() == display);
		return display;
	}

	/**
	 * @return the workbench window that was active during setup
	 */
	protected final IWorkbenchWindow getWorkbenchWindow() {
		getDisplay();
		return window;
	}

	/**
	 * Resolves the command in the test window on the workbench UI thread.
	 * The returned command exposes the current handler and enablement state.
	 *
	 * @param commandId the Eclipse command identifier
	 * @return the command from the window's command service
	 * @throws AssertionError if the caller is off the UI thread or the service is unavailable
	 */
	protected final Command workbenchCommand(String commandId) {
		getDisplay();
		var service = getWorkbenchWindow().getService(ICommandService.class);
		assertNotNull("No workbench command service for " + commandId, service);
		return service.getCommand(commandId);
	}

	/**
	 * Checks the supplied action and the corresponding workbench command's
	 * current enablement without dispatching events. Call on the workbench UI
	 * thread with the part contributing the action active.
	 *
	 * @param factory the factory identifying the routed command
	 * @param action the part's registered action
	 * @param enabled the expected enablement of both action and command
	 * @throws AssertionError if the command is undefined or unhandled, or
	 *         either enablement differs
	 */
	protected final void assertRoutedActionState(ActionFactory factory, IAction action, boolean enabled) {
		String id = factory.getCommandId();
		var command = workbenchCommand(id);
		assertTrue("Workbench command definition unavailable: " + id, command.isDefined());
		assertTrue("Active part has no workbench handler for " + id, command.isHandled());
		assertEquals("Registered action enabled state for " + id, enabled, action.isEnabled());
		assertEquals("Workbench handler enabled state for " + id, enabled, command.isEnabled());
	}

	/**
	 * Executes a command once through the test window's handler service. Call
	 * on the workbench UI thread with the intended part active and the command
	 * ready to execute.
	 *
	 * @param commandId the Eclipse command identifier
	 * @throws AssertionError if the caller is off the UI thread, the service is
	 *         unavailable or the routed command fails
	 */
	protected final void executeWorkbenchCommand(String commandId) {
		getDisplay();
		var service = getWorkbenchWindow().getService(IHandlerService.class);
		assertNotNull("No workbench handler service for " + commandId, service);
		try {
			service.executeCommand(commandId, null);
		} catch (CommandException e) {
			throw new AssertionError("Could not execute workbench command " + commandId, e);
		}
	}

	/**
	 * Runs once the enabled action with the given label in the visible tool
	 * bar of an open view, including actions contributed by its current page.
	 * Call on the workbench UI thread after establishing the state the action
	 * depends on; the action runs directly, without tool bar widget events.
	 *
	 * @param view the open view whose tool bar contains the action
	 * @param label the action text without mnemonic markers
	 * @throws AssertionError if called off the workbench UI thread, no unique
	 *         visible action has the label, or the action is disabled
	 */
	protected final void runViewToolBarAction(IViewPart view, String label) {
		getDisplay();
		var actions = Arrays.stream(view.getViewSite().getActionBars().getToolBarManager().getItems())
				.filter(IContributionItem::isVisible)
				.map(item -> item instanceof SubContributionItem sub ? sub.getInnerItem() : item)
				.filter(ActionContributionItem.class::isInstance)
				.map(item -> ((ActionContributionItem) item).getAction())
				.filter(action -> label.equals(LegacyActionTools.removeMnemonics(action.getText())))
				.toList();
		assertEquals("Expected one tool bar action '" + label + "' in " + view.getTitle(), 1, actions.size());
		var action = actions.getFirst();
		assertTrue("Expected enabled tool bar action " + label, action.isEnabled());
		action.run();
	}

	/**
	 * Waits for the active part's routed Undo command to enable and runs it once.
	 * Call on the workbench UI thread with the intended part active.
	 *
	 * @throws AssertionError if the command does not become enabled or execution fails
	 */
	protected final void undo() {
		executeWhenEnabled(ActionFactory.UNDO.getCommandId());
	}

	/**
	 * Waits for the active part's routed Redo command to enable and runs it once.
	 * Call on the workbench UI thread with the intended part active.
	 *
	 * @throws AssertionError if the command does not become enabled or execution fails
	 */
	protected final void redo() {
		executeWhenEnabled(ActionFactory.REDO.getCommandId());
	}

	/**
	 * Executes Workbench Save once. Call on the workbench UI thread with the
	 * intended part active and Save ready to execute.
	 *
	 * @throws AssertionError if the routed command cannot execute
	 */
	protected final void saveActivePart() {
		executeWorkbenchCommand(IWorkbenchCommandConstants.FILE_SAVE);
	}

	/**
	 * Saves the part once by calling {@link ISaveablePart#doSave} directly with
	 * a new progress monitor, without activation, Save enablement or command
	 * routing. Use {@link #saveActivePart()} to exercise Workbench Save. Call on
	 * the workbench UI thread while the part is open.
	 *
	 * @param <P> the saveable workbench part type
	 * @param part the live part to save
	 * @throws AssertionError if called off the workbench UI thread, the part
	 *         cancels the monitor to refuse the save, or it is still dirty
	 */
	protected final <P extends IWorkbenchPart & ISaveablePart> void savePartDirectly(P part) {
		getDisplay();
		var monitor = new NullProgressMonitor();
		part.doSave(monitor);
		assertFalse("Saving " + part.getTitle() + " was cancelled", monitor.isCanceled());
		assertFalse(part.getTitle() + " is still dirty after saving", part.isDirty());
	}

	/**
	 * Registers a fresh platform log listener while the operation runs on the
	 * workbench UI thread. The listener receives platform-wide notifications,
	 * including unrelated entries and entries from other threads. To observe
	 * queued work, wait for it within the operation. The listener is removed
	 * when the operation returns or throws.
	 *
	 * @param listener the listener to register, which must handle concurrent delivery
	 * @param operation the operation to run once; its failures propagate to the caller
	 * @throws AssertionError if called off the workbench UI thread
	 */
	protected final void withLogListener(ILogListener listener, Runnable operation) {
		getDisplay();
		Platform.addLogListener(listener);
		try {
			operation.run();
		} finally {
			Platform.removeLogListener(listener);
		}
	}

	/**
	 * Observes the supplied part's dirty property notifications in delivery order
	 * while the callback runs on the workbench UI thread. It records the value
	 * of {@code isDirty()} at each notification, not the initial state.
	 * The listener is removed even if the callback fails.
	 *
	 * @param <P> the saveable workbench part type
	 * @param part the live part to observe; it must remain open during the callback
	 * @param observation the callback receiving a read-only live list of dirty values;
	 *        it can assert immediately or wait for a specific queued notification
	 * @throws AssertionError if called off the workbench UI thread
	 */
	protected final <P extends IWorkbenchPart & ISaveablePart> void withDirtyNotifications(
			P part, Consumer<List<Boolean>> observation) {
		getDisplay();
		var notifications = new ArrayList<Boolean>();
		IPropertyListener listener = (source, property) -> {
			if (source == part && property == ISaveablePart.PROP_DIRTY) {
				notifications.add(part.isDirty());
			}
		};
		part.addPropertyListener(listener);
		try {
			observation.accept(Collections.unmodifiableList(notifications));
		} finally {
			part.removePropertyListener(listener);
		}
	}

	/**
	 * Waits up to five seconds until the list observed by
	 * {@link #withDirtyNotifications(IWorkbenchPart, Consumer)} holds as many
	 * notifications as expected, then checks their exact order and that the
	 * part's current dirty state equals the last expected value. Call on the
	 * workbench UI thread from within the observation callback.
	 *
	 * @param <P> the saveable workbench part type
	 * @param part the observed live part
	 * @param notifications the live list supplied to the observation callback
	 * @param expected the complete non-empty sequence of expected dirty values
	 * @throws AssertionError if the notifications do not arrive before the
	 *         deadline, differ from the expected sequence, or the part's
	 *         current dirty state differs from the last expected value
	 */
	protected final <P extends IWorkbenchPart & ISaveablePart> void awaitDirtyNotifications(P part,
			List<Boolean> notifications, List<Boolean> expected) {
		waitUntil("dirty notifications " + expected + " from " + part.getTitle(), COMMAND_TIMEOUT_MILLIS,
				() -> notifications.size() >= expected.size());
		assertEquals("Dirty notifications from " + part.getTitle(), expected, notifications);
		assertEquals("Current dirty state of " + part.getTitle(), expected.getLast(), part.isDirty());
	}

	private void executeWhenEnabled(String commandId) {
		var command = workbenchCommand(commandId);
		waitUntil("workbench command " + commandId + " to enable", COMMAND_TIMEOUT_MILLIS, command::isEnabled);
		executeWorkbenchCommand(commandId);
	}

	/**
	 * @return the workbench page that was active during setup
	 */
	protected final IWorkbenchPage getActivePage() {
		getDisplay();
		return page;
	}

	/**
	 * Closes Welcome if it is open. Setup calls this automatically.
	 *
	 * @throws AssertionError if the workbench refuses to close Welcome
	 */
	protected final void closeWelcomePage() {
		closeWelcomeIfOpen();
	}

	private boolean closeWelcomeIfOpen() {
		IIntroManager manager = getWorkbench().getIntroManager();
		IIntroPart intro = manager.getIntro();
		if (intro == null) {
			return false;
		}
		assertTrue("The workbench refused to close Welcome", manager.closeIntro(intro));
		return true;
	}

	/**
	 * Opens and activates a primary view on the page captured during setup.
	 * Teardown closes it if this call created the view. A pre-existing view
	 * remains open unless the test explicitly closes it.
	 *
	 * @param id the primary view ID declared by the workbench contribution
	 * @return the opened or reused view instance
	 * @throws PartInitException if the workbench cannot initialize the view
	 */
	protected final IViewPart openView(String id) throws PartInitException {
		return openView(id, (String) null);
	}

	/**
	 * Opens and activates a view on the test page and tracks a new reference
	 * for teardown, including a reference left behind by a failed open.
	 *
	 * @param id the contributed view ID
	 * @param secondaryId the secondary instance ID, or null for the primary view
	 * @return the opened or reused view
	 * @throws PartInitException if the view cannot be initialized
	 */
	protected final IViewPart openView(String id, String secondaryId) throws PartInitException {
		IWorkbenchPage activePage = getActivePage();
		IViewReference existing = activePage.findViewReference(id, secondaryId);
		try {
			return activePage.showView(id, secondaryId, IWorkbenchPage.VIEW_ACTIVATE);
		} finally {
			IViewReference opened = activePage.findViewReference(id, secondaryId);
			if (opened != null && opened != existing) {
				openedViews.add(opened);
			}
		}
	}

	/**
	 * Opens and activates a primary view on the test page and checks its type.
	 *
	 * @param <T> the expected view type
	 * @param id the contributed view ID
	 * @param type the expected view class
	 * @return the actual view instance
	 * @throws PartInitException if the view cannot be initialized
	 * @throws AssertionError if the opened view has another type
	 */
	protected final <T extends IViewPart> T openView(String id, Class<T> type) throws PartInitException {
		return openView(id, null, type);
	}

	/**
	 * Opens and activates a view instance on the test page and checks its type.
	 * An unexpected type still leaves a newly opened view owned by the test.
	 *
	 * @param <T> the expected view type
	 * @param id the contributed view ID
	 * @param secondaryId the secondary instance ID, or null for the primary view
	 * @param type the expected view class
	 * @return the actual view instance
	 * @throws PartInitException if the view cannot be initialized
	 * @throws AssertionError if the opened view has another type
	 */
	protected final <T extends IViewPart> T openView(String id, String secondaryId, Class<T> type)
			throws PartInitException {
		return requireType(openView(id, secondaryId), type, "View " + viewId(id, secondaryId));
	}

	private static String viewId(String id, String secondaryId) {
		return secondaryId == null ? id : id + ":" + secondaryId;
	}

	/**
	 * Looks up a primary view on the test page without restoring it.
	 *
	 * @param id the primary view ID
	 * @return the instantiated view, or {@code null} if absent or uninstantiated
	 */
	protected final IViewPart findView(String id) {
		return findView(id, null);
	}

	/**
	 * Looks up a view without restoring it.
	 *
	 * @param id the contributed view ID
	 * @param secondaryId the secondary instance ID, or null for the primary view
	 * @return the instantiated view, or null if absent or uninstantiated
	 */
	protected final IViewPart findView(String id, String secondaryId) {
		IViewReference reference = getActivePage().findViewReference(id, secondaryId);
		return reference == null ? null : reference.getView(false);
	}

	/**
	 * Closes a primary view on the test page, including a pre-existing view.
	 * If the view is absent, this method returns without taking action.
	 *
	 * @param id the primary view ID
	 * @throws AssertionError if the view is dirty, requires a save, or the workbench
	 *         does not close it
	 */
	protected final void closeView(String id) {
		closeView(id, null);
	}

	/**
	 * Closes the indicated view, including a pre-existing view. An absent
	 * view is ignored.
	 *
	 * @param id the contributed view ID
	 * @param secondaryId the secondary instance ID, or null for the primary view
	 * @throws AssertionError if the view is dirty, requires a save, or refuses to close
	 */
	protected final void closeView(String id, String secondaryId) {
		IViewReference reference = getActivePage().findViewReference(id, secondaryId);
		if (reference != null) {
			closeView(reference);
			openedViews.remove(reference);
		}
	}

	private void closeView(IViewReference reference) {
		IWorkbenchPage activePage = getActivePage();
		String id = viewId(reference.getId(), reference.getSecondaryId());
		if (!isOpen(reference)) {
			return;
		}
		IViewPart view = reference.getView(false);
		ISaveablePart saveable = Adapters.adapt(view, ISaveablePart.class);
		assertTrue("View requires a save before closing: " + id,
				saveable == null || (!saveable.isDirty() && !saveable.isSaveOnCloseNeeded()));
		activePage.hideView(reference);
		assertTrue("The workbench did not close view " + id,
				!isOpen(reference));
	}

	private boolean isOpen(IViewReference reference) {
		return page.findViewReference(reference.getId(), reference.getSecondaryId()) == reference;
	}

	private boolean isOpen(IEditorReference reference) {
		return Arrays.stream(page.getEditorReferences()).anyMatch(candidate -> candidate == reference);
	}

	/**
	 * Opens and activates an internal editor for an accessible workspace file.
	 * A matching editor is reused. A new editor is closed at teardown.
	 *
	 * @param file the accessible workspace file
	 * @param editorId the registered internal editor ID
	 * @return the opened or reused editor
	 * @throws PartInitException if the file or editor is unavailable or opening fails
	 */
	protected final IEditorPart openEditor(IFile file, String editorId) throws PartInitException {
		IWorkbenchPage activePage = getActivePage();
		var descriptor = getWorkbench().getEditorRegistry().findEditor(editorId);
		if (!file.isAccessible() || descriptor == null || !descriptor.isInternal()) {
			throw new PartInitException("Cannot open internal editor " + editorId + " for " + file.getFullPath());
		}
		var input = new FileEditorInput(file);
		IEditorReference[] before = activePage.getEditorReferences();
		try {
			IEditorPart editor = activePage.openEditor(input, editorId, true, EDITOR_MATCH);
			assertNotNull("No editor returned for " + editorId + " on " + file.getFullPath(), editor);
			trackEditor((IEditorReference) activePage.getReference(editor), before);
			return editor;
		} catch (PartInitException | RuntimeException | Error failure) {
			try {
				for (IEditorReference reference : activePage.findEditors(input, editorId, EDITOR_MATCH)) {
					trackEditor(reference, before);
				}
			} catch (RuntimeException | Error trackingFailure) {
				failure.addSuppressed(trackingFailure);
			}
			throw failure;
		}
	}

	private void trackEditor(IEditorReference reference, IEditorReference[] before) {
		if (reference != null && Arrays.stream(before).noneMatch(existing -> existing == reference)
				&& !openedEditors.contains(reference)) {
			openedEditors.add(reference);
		}
	}

	/**
	 * Opens and activates an internal editor and checks its type after tracking
	 * any newly opened editor for teardown.
	 *
	 * @param <T> the expected editor type
	 * @param file the accessible workspace file
	 * @param editorId the registered internal editor ID
	 * @param type the expected editor class
	 * @return the actual editor instance
	 * @throws PartInitException if the file or editor is unavailable or opening fails
	 * @throws AssertionError if the opened editor has another type
	 */
	protected final <T extends IEditorPart> T openEditor(IFile file, String editorId, Class<T> type)
			throws PartInitException {
		return requireType(openEditor(file, editorId), type, "Editor " + editorId + " on " + file.getFullPath());
	}

	private static <T> T requireType(Object value, Class<T> type, String description) {
		assertTrue(description + " expected " + type.getName() + " but was "
				+ (value == null ? "null" : value.getClass().getName()), type.isInstance(value));
		return type.cast(value);
	}

	/**
	 * Finds an instantiated editor for this input and ID without restoring it.
	 *
	 * @param file the workspace file used as editor input
	 * @param editorId the editor contribution ID
	 * @return the first instantiated match in workbench order, or null
	 */
	protected final IEditorPart findEditor(IFile file, String editorId) {
		for (IEditorReference reference : getActivePage().findEditors(new FileEditorInput(file), editorId, EDITOR_MATCH)) {
			IEditorPart editor = reference.getEditor(false);
			if (editor != null) {
				return editor;
			}
		}
		return null;
	}

	/**
	 * Closes an editor on the test page, including a pre-existing editor.
	 * An editor absent from this page is ignored. Unsaved changes are discarded.
	 * Call the workbench save API first when the test requires persistence.
	 *
	 * @param editor the editor instance to close
	 * @throws AssertionError if the workbench refuses to close it
	 */
	protected final void closeEditor(IEditorPart editor) {
		if (getActivePage().getReference(editor) instanceof IEditorReference reference) {
			closeEditor(reference);
			openedEditors.remove(reference);
		}
	}

	private void closeEditor(IEditorReference reference) {
		if (isOpen(reference)) {
			assertTrue("The workbench did not close editor " + reference.getId() + " (" + reference.getName() + ")",
					getActivePage().closeEditors(new IEditorReference[] { reference }, false) && !isOpen(reference));
		}
	}

	/**
	 * Activates an open part on the captured page.
	 *
	 * @param part the open editor or view instance
	 * @throws AssertionError if the part does not belong to the page or
	 *         does not become active
	 */
	protected final void activatePart(IWorkbenchPart part) {
		IWorkbenchPage activePage = getActivePage();
		assertNotNull("Part is not open on the test page", activePage.getReference(part));
		activePage.activate(part);
		assertTrue("The workbench did not activate " + part.getTitle(), activePage.getActivePart() == part);
	}

	/**
	 * Checks a viewer's type and that its control is live on the workbench UI thread.
	 *
	 * @param <V> the expected viewer type
	 * @param viewer the actual viewer, which may be missing
	 * @param type the expected viewer class
	 * @param owner the viewer's owner or other diagnostic context
	 * @return the same viewer cast to the requested type
	 * @throws AssertionError if the caller is off the workbench UI thread,
	 *         the viewer is missing or of a different type, or its control is
	 *         missing or disposed
	 */
	protected final <V extends Viewer> V requireLiveViewer(Viewer viewer, Class<V> type, Object owner) {
		getDisplay();
		assertTrue(owner + " expected viewer " + type.getName() + " but was "
				+ (viewer == null ? "null" : viewer.getClass().getName()), type.isInstance(viewer));
		Control control = viewer.getControl();
		assertTrue("The viewer control of " + owner + " is missing or disposed",
				control != null && !control.isDisposed());
		return type.cast(viewer);
	}

	/**
	 * Checks and casts an actual viewer on the workbench UI thread.
	 *
	 * @param viewer the viewer to check
	 * @return the same viewer as a live tree viewer
	 * @throws AssertionError if the viewer fails the checks of
	 *         {@link #requireLiveViewer(Viewer, Class, Object)}
	 */
	protected final TreeViewer requireTreeViewer(Viewer viewer) {
		return requireLiveViewer(viewer, TreeViewer.class, viewer);
	}

	/**
	 * Checks and casts an actual viewer on the workbench UI thread.
	 *
	 * @param viewer the viewer to check
	 * @return the same viewer as a live table viewer
	 * @throws AssertionError if the viewer fails the checks of
	 *         {@link #requireLiveViewer(Viewer, Class, Object)}
	 */
	protected final TableViewer requireTableViewer(Viewer viewer) {
		return requireLiveViewer(viewer, TableViewer.class, viewer);
	}

	/**
	 * Requests selection and reveal of a single element in a live viewer on the
	 * workbench UI thread.
	 *
	 * @param viewer the live viewer
	 * @param element the non-null element to select
	 * @throws AssertionError if the caller is off the workbench UI thread or
	 *         the viewer or its control is unavailable
	 */
	protected final void select(StructuredViewer viewer, Object element) {
		requireLiveViewer(viewer, StructuredViewer.class, viewer)
				.setSelection(new StructuredSelection(element), true);
	}

	/**
	 * Requests selection and reveal of an element, then runs a JFace context
	 * menu action on the workbench UI thread.
	 *
	 * @param viewer the live viewer whose control has a JFace context menu
	 * @param element the non-null element to select
	 * @param path submenu labels followed by the action label, without mnemonics
	 * @throws AssertionError if the viewer or control is unavailable, the caller
	 *         is off the workbench UI thread, or the path does not identify a unique enabled action
	 */
	protected final void selectAndRunContextMenuAction(StructuredViewer viewer, Object element, String... path) {
		select(viewer, element);
		runContextMenuAction(viewer, path);
	}

	/**
	 * Clears the selection of a live viewer on the workbench UI thread.
	 *
	 * @param viewer the live viewer
	 * @throws AssertionError if the caller is off the workbench UI thread or
	 *         the viewer or its control is unavailable
	 */
	protected final void clearSelection(StructuredViewer viewer) {
		requireLiveViewer(viewer, StructuredViewer.class, viewer).setSelection(StructuredSelection.EMPTY);
	}

	/**
	 * Checks the current selection of an already active editor or view on the
	 * workbench UI thread. The source, the site's registered provider and the
	 * window selection service must each report exactly one element of the
	 * expected identity. This assertion observes their current state immediately.
	 *
	 * @param part the active part in the test window
	 * @param source the actual selection source, usually the part's live viewer
	 * @param expected the expected selected object
	 * @throws AssertionError if the part is inactive, either provider is missing,
	 *         the selection differs at any source, or the caller is off the
	 *         workbench UI thread
	 */
	protected final void assertPartSelection(IWorkbenchPart part, ISelectionProvider source, Object expected) {
		var testWindow = getWorkbenchWindow();
		assertNotNull("Expected an active workbench part", part);
		assertSame("Expected the active part in the test window", part, testWindow.getPartService().getActivePart());
		assertNotNull("The part has no supplied selection source", source);
		assertSingleSelection("part selection source", expected, source.getSelection());
		ISelectionProvider provider = part.getSite().getSelectionProvider();
		assertNotNull("The part has no registered selection provider", provider);
		assertSingleSelection("registered selection provider", expected, provider.getSelection());
		assertSingleSelection("workbench selection service", expected, testWindow.getSelectionService().getSelection());
	}

	/**
	 * Publishes a single selection from an open part on the workbench UI
	 * thread: activates the part, requests selection and reveal of the element
	 * in the part's live viewer and checks with
	 * {@link #assertPartSelection(IWorkbenchPart, ISelectionProvider, Object)}
	 * that the viewer, the part's registered selection provider and the window
	 * selection service report it. This operation does not check how other
	 * parts react to the selection; observe receiving parts separately, with a
	 * bounded wait where their processing is asynchronous.
	 *
	 * @param part the open part whose site provides the viewer's selection
	 * @param viewer the part's live viewer registered as its selection provider
	 * @param element the non-null element to select
	 * @throws AssertionError if the caller is off the workbench UI thread, the
	 *         part cannot be activated, the viewer or its control is
	 *         unavailable, or any source reports a different selection
	 */
	protected final void publishSelection(IWorkbenchPart part, StructuredViewer viewer, Object element) {
		activatePart(part);
		select(viewer, element);
		assertPartSelection(part, viewer, element);
	}

	/**
	 * Reads the current page and checks its type and control immediately on the
	 * workbench UI thread. The control may be hidden.
	 *
	 * @param <P> expected page type
	 * @param view the open page-book view
	 * @param type expected page class
	 * @return the actual current page
	 * @throws AssertionError if the caller is off the workbench UI thread, the
	 *         page has the wrong type or its control is missing or disposed
	 */
	protected final <P extends IPage> P assertAndGetCurrentPage(PageBookView view, Class<P> type) {
		var uiDisplay = getDisplay();
		var page = requireType(view.getCurrentPage(), type, view.getTitle() + " current page");
		var control = page.getControl();
		assertTrue(view.getTitle() + " current page control is missing or disposed",
				control != null && !control.isDisposed());
		assertSame(view.getTitle() + " current page control display", uiDisplay, control.getDisplay());
		return page;
	}

	/**
	 * Reads the active editor or view's displayed status text on the workbench
	 * UI thread. Supports the JFace status manager whose visible composite
	 * contains one visible direct message label in the test window's shell.
	 *
	 * @param part the active editor or view in the test window
	 * @return the exact displayed text
	 * @throws AssertionError if the caller is off the workbench UI thread, the
	 *         part is inactive or its status manager or control is unsupported
	 */
	protected final String readStatusLineMessage(IWorkbenchPart part) {
		var testWindow = getWorkbenchWindow();
		assertNotNull("Expected a part whose status line is displayed", part);
		var title = part.getTitle();
		assertSame(title + " must be the active part to read its status line",
				part, testWindow.getPartService().getActivePart());
		var site = part.getSite();
		IActionBars bars = null;
		if (site instanceof IEditorSite editorSite) {
			bars = editorSite.getActionBars();
		} else if (site instanceof IViewSite viewSite) {
			bars = viewSite.getActionBars();
		}
		assertNotNull(title + " has no editor or view action bars", bars);
		IContributionManager manager = bars.getStatusLineManager();
		while (manager instanceof SubStatusLineManager subManager) {
			manager = subManager.getParent();
		}
		assertTrue(title + " unsupported status line manager: " + manager, manager instanceof StatusLineManager);
		var control = ((StatusLineManager) manager).getControl();
		assertTrue(title + " expected a live visible status line in the test window: " + control,
				control instanceof Composite && !control.isDisposed() && control.isVisible()
						&& control.getShell() == testWindow.getShell());
		var labels = Arrays.stream(((Composite) control).getChildren())
				.filter(CLabel.class::isInstance)
				.map(CLabel.class::cast)
				.filter(CLabel::isVisible)
				.toList();
		assertEquals(title + " visible status line labels in " + control, 1, labels.size());
		return labels.getFirst().getText();
	}

	/**
	 * Checks the registered provider of an open part on the workbench UI thread.
	 * Reads immediately and leaves activation and window selection untouched.
	 *
	 * @param part the open part whose provider to inspect
	 * @param expected the expected single selected object, compared by identity
	 * @throws AssertionError if the thread is wrong, the site or provider is
	 *         missing, or the registered selection differs
	 */
	protected final void assertPartProviderSelection(IWorkbenchPart part, Object expected) {
		getDisplay();
		assertNotNull("Expected an open workbench part", part);
		var title = part.getTitle();
		var site = part.getSite();
		assertNotNull(title + " has no part site", site);
		var provider = site.getSelectionProvider();
		assertNotNull(title + " has no registered selection provider", provider);
		assertSingleSelection(title + " registered selection provider", expected, provider.getSelection());
	}

	/**
	 * Creates a fresh workspace project owned by this test.
	 *
	 * @param name the new project name
	 * @return the open project
	 * @throws CoreException if the project cannot be created or already exists
	 * @see WorkspaceTestUtils#createProject(String)
	 */
	protected final IProject createProject(String name) throws CoreException {
		getDisplay();
		return ownProject(WorkspaceTestUtils.createProject(name));
	}

	/**
	 * Creates a new UTF-8 file in a project owned by this test.
	 *
	 * @param project the open test-owned project
	 * @param relativePath the project-relative path
	 * @param contents the text to encode as UTF-8
	 * @return the new file
	 * @throws CoreException if the path conflicts or creation fails
	 * @throws AssertionError if the project is not owned by this test
	 * @see WorkspaceTestUtils#createFile(IProject, String, String)
	 */
	protected final IFile createFile(IProject project, String relativePath, String contents) throws CoreException {
		requireOwnedProject(project);
		return WorkspaceTestUtils.createFile(project, relativePath, contents);
	}

	/**
	 * Copies a bundle file into a fresh path in a project owned by this test.
	 *
	 * @param project the open test-owned project
	 * @param relativePath the destination path relative to the project
	 * @param bundle the bundle containing the entry
	 * @param bundlePath the file path relative to the bundle root
	 * @return the new file containing the original bytes
	 * @throws CoreException if the entry cannot be copied or the destination conflicts
	 * @throws AssertionError if the project is not owned by this test
	 * @see WorkspaceTestUtils#createFileFromBundle(IProject, String, Bundle, String)
	 */
	protected final IFile createFileFromBundle(IProject project, String relativePath, Bundle bundle, String bundlePath)
			throws CoreException {
		requireOwnedProject(project);
		return WorkspaceTestUtils.createFileFromBundle(project, relativePath, bundle, bundlePath);
	}

	/**
	 * Replaces the contents of an existing file in a project owned by this
	 * test, as an edit outside the workbench parts would. Call on the workbench
	 * UI thread: the workspace delivers the resource change to its listeners
	 * before this method returns, but work they queue on the display is still
	 * pending; observe its outcome with a bounded wait.
	 *
	 * @param file the existing file of a test-owned project
	 * @param contents the text to encode as UTF-8
	 * @throws CoreException if the file does not exist or cannot be written
	 * @throws AssertionError if called off the workbench UI thread or the
	 *         project is not owned by this test
	 * @see WorkspaceTestUtils#replaceFileContents(IFile, String)
	 */
	protected final void replaceFileContents(IFile file, String contents) throws CoreException {
		requireOwnedProject(file.getProject());
		WorkspaceTestUtils.replaceFileContents(file, contents);
	}

	/**
	 * Imports a fresh copy of the fixture and owns the resulting project.
	 *
	 * @param fixtureDirectory the absolute path to the project fixture
	 * @return the new open project
	 * @throws CoreException if the fixture cannot be imported or the destination conflicts
	 * @see WorkspaceTestUtils#importProject(Path)
	 */
	protected final IProject importProject(Path fixtureDirectory) throws CoreException {
		getDisplay();
		return ownProject(WorkspaceTestUtils.importProject(fixtureDirectory));
	}

	/**
	 * Imports a bundled fixture and owns the resulting project.
	 *
	 * @param bundle the bundle containing the project fixture
	 * @param bundleDirectory the fixture directory relative to the bundle root
	 * @return the new open project
	 * @throws CoreException if the fixture cannot be imported or the destination conflicts
	 * @see WorkspaceTestUtils#importProject(Bundle, String)
	 */
	protected final IProject importProject(Bundle bundle, String bundleDirectory) throws CoreException {
		getDisplay();
		return ownProject(WorkspaceTestUtils.importProject(bundle, bundleDirectory));
	}

	private IProject ownProject(IProject project) {
		ownedProjects.add(project);
		return project;
	}

	private void requireOwnedProject(IProject project) {
		getDisplay();
		assertTrue("Project is not owned by this test: " + project.getFullPath(), ownedProjects.contains(project));
	}

	/**
	 * Dispatches pending events until SWT reports idle or the dispatch limit is
	 * reached. This does not guarantee that the entire queue has been exhausted.
	 * Use {@link #waitUntil(String, int, BooleanSupplier)} to observe a specific asynchronous outcome.
	 */
	protected final void processPendingEvents() {
		Display uiDisplay = getDisplay();
		for (int i = 0; i < MAX_PENDING_DISPATCHES; i++) {
			if (!uiDisplay.readAndDispatch()) {
				return;
			}
		}
	}

	/**
	 * Evaluates the condition immediately, then rechecks it while dispatching
	 * UI events until it is true or the deadline expires. Exceptions and
	 * assertion failures from the condition propagate immediately. A blocking
	 * condition or dispatched callback can overrun the deadline.
	 *
	 * @param description the expected outcome, used in the timeout message
	 * @param timeoutMillis the positive wait limit in milliseconds
	 * @param condition a read-only check that returns true when the outcome is observed
	 * @throws NullPointerException if the description or condition is null
	 * @throws IllegalArgumentException if the timeout is not positive
	 * @throws AssertionError if the deadline expires before the condition is observed
	 */
	protected final void waitUntil(String description, int timeoutMillis, BooleanSupplier condition) {
		SwtEventWait.waitUntil(getDisplay(), description, timeoutMillis, condition);
	}

	/**
	 * Verifies a live tree and waits up to two seconds for its displayed visibility.
	 * Call on the workbench UI thread with an open view.
	 * @param view the containing view
	 * @param control the expected tree control
	 * @return the verified tree
	 * @throws AssertionError if the control is not a live, visible tree
	 */
	protected final Tree assertAndGetDisplayedTree(IViewPart view, Control control) {
		assertTrue("Expected a live tree for " + view.getTitle() + " but got " + control,
				control instanceof Tree tree && !tree.isDisposed());
		if (!control.isVisible()) {
			var visibility = new ArrayList<String>();
			for (Control ancestor = control; ancestor != null; ancestor = ancestor.getParent()) {
				visibility.add(ancestor.getClass().getSimpleName() + "=" + ancestor.getVisible());
			}
			waitUntil(view.getTitle() + " tree to become visible (initially " + visibility
					+ ", active part " + getActivePage().getActivePart() + ")", 2000, control::isVisible);
		}
		return (Tree) control;
	}

	/**
	 * Reveals an open Properties view if hidden, on the workbench UI thread.
	 * @param sheet the live Properties view
	 */
	protected final void showPropertiesIfHidden(PropertySheet sheet) {
		if (!getActivePage().isPartVisible(sheet)) {
			activatePart(sheet);
		}
	}

	/**
	 * Opens an owned Properties view using the existing view-opening lifecycle.
	 * Uses a secondary instance when a primary already exists. Call on the UI thread.
	 * @param secondaryId the secondary ID, which must be unoccupied
	 * @return the opened Properties view
	 * @throws PartInitException if workbench creation fails
	 * @throws AssertionError if the secondary is occupied or opening fails validation
	 */
	protected final PropertySheet openProperties(String secondaryId) throws PartInitException {
		var page = getActivePage();
		if (page.findViewReference(IPageLayout.ID_PROP_SHEET) == null) {
			return openView(IPageLayout.ID_PROP_SHEET, PropertySheet.class);
		}
		assertNull("The secondary Properties instance is already open",
				page.findViewReference(IPageLayout.ID_PROP_SHEET, secondaryId));
		var sheet = openView(IPageLayout.ID_PROP_SHEET, secondaryId, PropertySheet.class);
		assertNotSame("Properties must use a separate instance",
				page.findViewReference(IPageLayout.ID_PROP_SHEET).getView(false), sheet);
		return sheet;
	}

}
