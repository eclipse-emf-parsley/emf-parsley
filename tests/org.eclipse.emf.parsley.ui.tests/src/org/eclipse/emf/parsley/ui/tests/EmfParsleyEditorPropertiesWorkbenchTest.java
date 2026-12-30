/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.edit.ui.view.ExtendedPropertySheetPage;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.eclipse.ui.views.properties.PropertySheet;
import org.junit.BeforeClass;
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

	@BeforeClass
	public static void reportWelcomeAtStartup() {
		var manager = PlatformUI.getWorkbench().getIntroManager();
		var intro = manager.getIntro();
		System.out.println("Editor workbench startup: Welcome present=" + (intro != null)
				+ ", full=" + (intro != null && !manager.isIntroStandby(intro)));
	}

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
		var outlinePage = displayedOutlinePage(outline, source.editor());
		expandOutlineItem(outlineLibraryItem(outlinePage, source));
		activatePart(source.editor());
		select(source.tree(), source.resource());
		var properties = openProperties();

		activatePart(source.editor());
		select(source.tree(), library);
		assertPartSelection(source.editor(), source.tree(), library);
		showPropertiesIfHidden(properties);
		var propertiesPage = displayedPropertiesPage(properties);
		assertPropertiesInput(propertiesPage, library);
		var propertiesTree = (Tree) propertiesPage.getControl();
		assertProperty(propertiesTree, "Name", "My Library");
		assertProperty(propertiesTree, "Address", "Library's address");

		activatePart(outline);
		assertSame("Outline page after activation", outlinePage, displayedOutlinePage(outline, source.editor()));
		outlinePage.setSelection(new StructuredSelection(writer));
		assertPartSelection(outline, outlinePage, writer);
		if (!propertiesTree.isVisible()) {
			// Eclipse defers updates for a hidden Properties view until it is shown.
			activatePart(properties);
		}
		assertSame("The editor and Outline contribute to the same Properties page",
				propertiesPage, displayedPropertiesPage(properties));
		assertPropertiesInput(propertiesPage, writer);
		assertProperty(propertiesTree, "First Name", "Lorenzo");
		assertProperty(propertiesTree, "Last Name", "Bettini");
		assertProperty(propertiesTree, "Address", "writer's address");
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
	public void rejectsOccupiedSecondaryProperties() throws Exception {
		seedProperties(true, true);
		var failure = assertThrows(AssertionError.class, this::openProperties);
		assertTrue(failure.getMessage(), failure.getMessage().contains("The secondary Properties instance is already open"));
	}

	private void assertSecondaryReceivesSelections(boolean pinned) throws Exception {
		seedProperties(pinned, false);
		var source = openLibraryEditorFixture();
		var writer = source.library().getWriters().getFirst();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var outlinePage = displayedOutlinePage(outline, source.editor());
		expandOutlineItem(outlineLibraryItem(outlinePage, source));
		activatePart(source.editor());
		select(source.tree(), source.resource());
		var properties = openProperties();
		assertNotNull("The test opened a secondary Properties instance", ownedSecondary);
		assertSame("Selection target is the owned Properties instance", properties, ownedSecondary.getView(false));

		activatePart(source.editor());
		select(source.tree(), source.library());
		assertPartSelection(source.editor(), source.tree(), source.library());
		showPropertiesIfHidden(properties);
		var propertiesPage = displayedPropertiesPage(properties);
		assertPropertiesInput(propertiesPage, source.library());

		activatePart(outline);
		outlinePage.setSelection(new StructuredSelection(writer));
		assertPartSelection(outline, outlinePage, writer);
		if (!propertiesPage.getControl().isVisible()) {
			activatePart(properties);
		}
		assertPropertiesInput(displayedPropertiesPage(properties), writer);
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

	private PropertySheet openProperties() throws Exception {
		var page = getActivePage();
		if (page.findViewReference(IPageLayout.ID_PROP_SHEET) == null) {
			return openView(IPageLayout.ID_PROP_SHEET, PropertySheet.class);
		}
		assertNull("The secondary Properties instance is already open",
				page.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID));
		try {
			var properties = openView(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID, PropertySheet.class);
			assertNotSame("Properties must use a separate instance",
					page.findViewReference(IPageLayout.ID_PROP_SHEET).getView(false), properties);
			return properties;
		} finally {
			ownedSecondary = page.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID);
		}
	}

	private void showPropertiesIfHidden(PropertySheet sheet) {
		if (!getActivePage().isPartVisible(sheet)) {
			activatePart(sheet);
		}
	}

	private ExtendedPropertySheetPage displayedPropertiesPage(PropertySheet sheet) {
		var page = requireCurrentPage(sheet, ExtendedPropertySheetPage.class);
		assertDisplayedTree(sheet, page.getControl());
		return page;
	}

	private void assertPropertiesInput(ExtendedPropertySheetPage page, Object expected) {
		var input = page.getInput();
		assertNotNull("Displayed Properties input", input);
		assertEquals("Number of objects in displayed Properties", 1, input.size());
		assertSame("Object in displayed Properties", expected, input.getFirst());
	}

	private void assertProperty(Tree tree, String name, String value) {
		var matches = Arrays.stream(tree.getItems()).filter(item -> name.equals(item.getText(0))).toList();
		assertEquals("Expected one property named " + name + " in "
				+ Arrays.stream(tree.getItems()).map(TreeItem::getText).toList(), 1, matches.size());
		assertCellText(matches.getFirst(), 1, value);
	}
}
