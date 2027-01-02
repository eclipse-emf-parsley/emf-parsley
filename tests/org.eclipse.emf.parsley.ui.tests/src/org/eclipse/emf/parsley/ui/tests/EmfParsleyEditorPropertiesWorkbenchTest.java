/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.doubleClick;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.expandTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertProperty;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetPropertyItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitProperty;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitSingleSelection;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.eclipse.core.runtime.IStatus;
import org.eclipse.emf.edit.ui.view.ExtendedPropertySheetPage;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.eclipse.ui.views.properties.PropertySheet;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TestRule;
import org.junit.runners.model.MultipleFailureException;
import org.junit.runners.model.Statement;

/**
 * Exercises selection delivery to Properties and ownership of its view instances.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorPropertiesWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String PROPERTIES_SECONDARY_ID = "editor-selection-test";
	private static final String EDITED_NAME = "Edited name";
	private static final String FIXTURE_NAME = "My Library";

	private IViewReference seededPrimary;
	private IViewReference seededSecondary;
	private PropertySheet primarySheet;
	private PropertySheet occupiedSheet;
	private boolean primaryPinned;
	private boolean occupiedPinned;
	private IViewReference ownedSecondary;

	// Fixture-seeded views must survive inherited cleanup and are then closed here.
	@Rule
	public final TestRule checkAndClosePropertiesFixtures = (base, description) -> new Statement() {
		@Override
		public void evaluate() throws Throwable {
			List<Throwable> failures = new ArrayList<>();
			collectFailure(failures, base::evaluate);
			collectFailure(failures, () -> assertSeededViewPreserved(seededPrimary, primarySheet, primaryPinned));
			collectFailure(failures, () -> assertSeededViewPreserved(seededSecondary, occupiedSheet, occupiedPinned));
			collectFailure(failures, () -> {
				if (ownedSecondary != null) {
					assertNull("Test-owned secondary Properties is still open",
							getActivePage().findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID));
				}
			});
			collectFailure(failures, () -> hideSeededView(seededSecondary));
			collectFailure(failures, () -> hideSeededView(seededPrimary));
			MultipleFailureException.assertEmpty(failures);
		}
	};

	private static void collectFailure(List<Throwable> failures, ThrowingRunnable action) {
		try {
			action.run();
		} catch (Throwable failure) {
			failures.add(failure);
		}
	}

	private void assertSeededViewPreserved(IViewReference reference, PropertySheet sheet, boolean pinned) {
		if (sheet != null) {
			assertSame("Fixture Properties reference after test cleanup", reference,
					getActivePage().findViewReference(reference.getId(), reference.getSecondaryId()));
			assertSame("Fixture Properties instance after test cleanup", sheet, reference.getView(false));
			assertEquals("Fixture Properties pin state after test cleanup", pinned, sheet.isPinned());
		}
	}

	private void hideSeededView(IViewReference reference) {
		if (reference != null && getActivePage().findViewReference(reference.getId(),
				reference.getSecondaryId()) == reference) {
			getActivePage().hideView(reference);
			assertNotSame("Fixture Properties reference is still open", reference,
					getActivePage().findViewReference(reference.getId(), reference.getSecondaryId()));
		}
	}

	@Test
	public void displaysEditorAndOutlineSelectionsInProperties() throws Exception {
		var source = openLibraryEditorFixture();
		var library = source.library();
		var writer = library.getWriters().getFirst();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var outlinePage = assertAndGetDisplayedOutlinePage(outline, source.editor());
		expandTreeItem(outlineLibraryItem(outlinePage, source));
		activatePart(source.editor());
		select(source.tree(), source.resource());
		var properties = openProperties();

		activatePart(source.editor());
		select(source.tree(), library);
		assertPartSelection(source.editor(), source.tree(), library);
		showPropertiesIfHidden(properties);
		var propertiesPage = assertAndGetDisplayedPropertiesPage(properties);
		assertPropertiesInput(propertiesPage, library);
		var propertiesTree = (Tree) propertiesPage.getControl();
		assertProperty(propertiesTree, "Name", "My Library");
		assertProperty(propertiesTree, "Address", "Library's address");

		activatePart(outline);
		assertSame("Outline page after activation", outlinePage, assertAndGetDisplayedOutlinePage(outline, source.editor()));
		outlinePage.setSelection(new StructuredSelection(writer));
		assertPartSelection(outline, outlinePage, writer);
		if (!propertiesTree.isVisible()) {
			// Eclipse defers updates for a hidden Properties view until it is shown.
			activatePart(properties);
		}
		assertSame("The editor and Outline contribute to the same Properties page",
				propertiesPage, assertAndGetDisplayedPropertiesPage(properties));
		assertPropertiesInput(propertiesPage, writer);
		assertProperty(propertiesTree, "First Name", "Lorenzo");
		assertProperty(propertiesTree, "Last Name", "Bettini");
		assertProperty(propertiesTree, "Address", "writer's address");
	}

	@Test
	public void opensPropertiesOnDoubleClickInEditor() throws Exception {
		var source = openLibraryEditorFixture();
		select(source.tree(), source.library());

		assertDoubleClickOpensProperties(source.tree().getTree());
	}

	@Test
	public void opensPropertiesOnDoubleClickInOutline() throws Exception {
		var source = openLibraryEditorFixture();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var outlinePage = assertAndGetDisplayedOutlinePage(outline, source.editor());
		selectTreeItem(outlineLibraryItem(outlinePage, source));

		assertDoubleClickOpensProperties((Tree) outlinePage.getControl());
	}

	@Test
	public void usesSecondaryPropertiesWithUnpinnedPrimary() throws Exception {
		assertSecondaryReceivesSelections(false);
	}

	@Test
	public void usesSecondaryPropertiesWithPinnedPrimary() throws Exception {
		assertSecondaryReceivesSelections(true);
	}

	@Test
	public void refreshesPropertiesAfterEditorCommand() throws Exception {
		var source = openLibraryEditorFixture();
		var properties = openProperties();
		publishSelection(source.editor(), source.tree(), source.library());
		showPropertiesIfHidden(properties);
		var page = assertAndGetDisplayedPropertiesPage(properties);
		assertPropertiesInput(page, source.library());
		// with Properties active, reselecting the edited object in the editor cannot refresh it
		activatePart(properties);
		assertProperty((Tree) page.getControl(), "Name", FIXTURE_NAME);

		editLibraryName(source, EDITED_NAME);

		awaitProperty((Tree) page.getControl(), "Name", EDITED_NAME);
	}

	@Test
	public void keepsHandlingEditorCommandsAfterPropertiesIsClosed() throws Exception {
		var source = openLibraryEditorFixture();
		closePropertiesShowingLibrary(source);
		var errors = new ConcurrentLinkedQueue<IStatus>();

		withLogListener((status, plugin) -> {
			if (status.matches(IStatus.ERROR)) {
				errors.add(status);
			}
		}, () -> withDirtyNotifications(source.editor(), notifications -> {
			editLibraryName(source, EDITED_NAME);

			// the editor refreshes its Properties pages in the same queued callback, after this notification
			awaitDirtyNotifications(source.editor(), notifications, List.of(true));
		}));

		assertTrue("Errors handling the command: " + errors, errors.isEmpty());
	}

	@Test
	public void refreshesReopenedPropertiesAfterEditorCommand() throws Exception {
		var source = openLibraryEditorFixture();
		var closedPage = closePropertiesShowingLibrary(source);
		var properties = openView(IPageLayout.ID_PROP_SHEET, PropertySheet.class);
		publishSelection(source.editor(), source.tree(), source.library());
		showPropertiesIfHidden(properties);
		var page = assertAndGetDisplayedPropertiesPage(properties);
		assertNotSame("Reopened Properties shows a new page", closedPage, page);
		assertPropertiesInput(page, source.library());
		activatePart(properties);
		assertProperty((Tree) page.getControl(), "Name", FIXTURE_NAME);

		editLibraryName(source, EDITED_NAME);

		awaitProperty((Tree) page.getControl(), "Name", EDITED_NAME);
	}

	@Test
	public void locatesReferencedValueInEditor() throws Exception {
		var source = openLibraryEditorFixture();
		var book = (Book) source.library().getStock().getFirst();
		var properties = openProperties();
		publishSelection(source.editor(), source.tree(), book);
		showPropertiesIfHidden(properties);
		var page = assertAndGetDisplayedPropertiesPage(properties);
		assertPropertiesInput(page, book);
		activatePart(properties);
		selectTreeItem(assertAndGetPropertyItem((Tree) page.getControl(), "Author"));

		runViewToolBarAction(properties, "Locate Value");

		awaitSingleSelection(source.tree(), book.getAuthor());
	}

	@Test
	public void rejectsOccupiedSecondaryProperties() throws Exception {
		seedProperties(true, true);
		var failure = assertThrows(AssertionError.class, this::openProperties);
		assertTrue(failure.getMessage(), failure.getMessage().contains("The secondary Properties instance is already open"));
	}

	private void assertDoubleClickOpensProperties(Tree tree) {
		assertNull("Unexpected existing primary Properties",
				getActivePage().findViewReference(IPageLayout.ID_PROP_SHEET));
		try {
			doubleClick(tree);

			assertTrue("Properties is the active part", getActivePage().getActivePart() instanceof PropertySheet);
		} finally {
			closeView(IPageLayout.ID_PROP_SHEET);
		}
	}

	private void assertSecondaryReceivesSelections(boolean pinned) throws Exception {
		seedProperties(pinned, false);
		var source = openLibraryEditorFixture();
		var writer = source.library().getWriters().getFirst();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var outlinePage = assertAndGetDisplayedOutlinePage(outline, source.editor());
		expandTreeItem(outlineLibraryItem(outlinePage, source));
		activatePart(source.editor());
		select(source.tree(), source.resource());
		var properties = openProperties();
		assertNotNull("The test opened a secondary Properties instance", ownedSecondary);
		assertSame("Selection target is the owned Properties instance", properties, ownedSecondary.getView(false));

		activatePart(source.editor());
		select(source.tree(), source.library());
		assertPartSelection(source.editor(), source.tree(), source.library());
		showPropertiesIfHidden(properties);
		var propertiesPage = assertAndGetDisplayedPropertiesPage(properties);
		assertPropertiesInput(propertiesPage, source.library());

		activatePart(outline);
		outlinePage.setSelection(new StructuredSelection(writer));
		assertPartSelection(outline, outlinePage, writer);
		if (!propertiesPage.getControl().isVisible()) {
			activatePart(properties);
		}
		assertPropertiesInput(assertAndGetDisplayedPropertiesPage(properties), writer);
	}

	private void seedProperties(boolean pinned, boolean occupySecondary) throws Exception {
		var page = getActivePage();
		assertNull("Unexpected existing primary Properties", page.findViewReference(IPageLayout.ID_PROP_SHEET));
		assertNull("Unexpected existing secondary Properties",
				page.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID));
		try {
			primarySheet = (PropertySheet) page.showView(IPageLayout.ID_PROP_SHEET);
		} finally {
			seededPrimary = page.findViewReference(IPageLayout.ID_PROP_SHEET);
		}
		primaryPinned = pinned;
		primarySheet.setPinned(pinned);
		assertEquals("Pin state of the seeded primary Properties view", pinned, primarySheet.isPinned());
		if (occupySecondary) {
			try {
				occupiedSheet = (PropertySheet) page.showView(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID,
						IWorkbenchPage.VIEW_ACTIVATE);
				occupiedPinned = occupiedSheet.isPinned();
			} finally {
				seededSecondary = page.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID);
			}
		}
	}

	/**
	 * Opens the primary Properties view, which must not exist yet, shows the
	 * Library in it and closes it, which disposes the page the editor created
	 * for that view.
	 */
	private ExtendedPropertySheetPage closePropertiesShowingLibrary(LibraryEditorFixture source) throws Exception {
		assertNull("Unexpected existing primary Properties",
				getActivePage().findViewReference(IPageLayout.ID_PROP_SHEET));
		var properties = openView(IPageLayout.ID_PROP_SHEET, PropertySheet.class);
		publishSelection(source.editor(), source.tree(), source.library());
		showPropertiesIfHidden(properties);
		var page = assertAndGetDisplayedPropertiesPage(properties);
		assertPropertiesInput(page, source.library());
		closeView(IPageLayout.ID_PROP_SHEET);
		assertNull("Closing Properties disposes the editor's page", page.getControl());
		return page;
	}

	private PropertySheet openProperties() throws Exception {
		assertNull("The secondary Properties instance is already open",
				getActivePage().findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID));
		try {
			return openProperties(PROPERTIES_SECONDARY_ID);
		} finally {
			ownedSecondary = getActivePage().findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID);
		}
	}


}
