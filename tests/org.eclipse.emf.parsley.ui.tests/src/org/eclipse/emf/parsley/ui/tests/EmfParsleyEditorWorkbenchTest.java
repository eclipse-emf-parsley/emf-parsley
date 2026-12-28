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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelection;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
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

import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.ui.view.ExtendedPropertySheetPage;
import org.eclipse.emf.parsley.editors.EmfEditorContentOutlinePage;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.part.IContributedContentsView;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.eclipse.ui.views.contentoutline.IContentOutlinePage;
import org.eclipse.ui.views.properties.PropertySheet;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;
import org.junit.rules.TestRule;
import org.junit.runners.model.MultipleFailureException;
import org.junit.runners.model.Statement;

/**
 * Exercises the displayed pages and status line of a contributed EMF Tree Editor.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String PROPERTIES_SECONDARY_ID = "ui04b";
	private static final String LIBRARY_LABEL = "Library My Library";
	private static final String WRITER_LABEL = "Writer Lorenzo Bettini";
	private static final String LIBRARY_STATUS = "Selected Object: " + LIBRARY_LABEL;
	private static final String WRITER_STATUS = "Selected Object: " + WRITER_LABEL;

	private IWorkbenchPage workbenchPage;
	private IWorkbenchPart previousActivePart;
	private IEditorPart previousActiveEditor;
	private IViewReference previousOutline;
	private IViewReference previousProperties;
	private IViewReference previousSecondaryProperties;
	private final List<IViewPart> previouslyVisibleViews = new ArrayList<>();
	private boolean workbenchStateCaptured;

	private IViewReference seededPrimary;
	private IViewReference seededSecondary;
	private PropertiesState primaryState;
	private PropertiesState occupiedState;
	private IViewReference ownedSecondary;
	private Control ownedSecondaryControl;

	private EmfTreeEditor editor;
	private TreeViewer editorViewer;
	private Resource resource;
	private Library library;
	private Writer writer;

	// Fixture-seeded views must survive inherited cleanup and are then closed here.
	@Rule
	public final TestRule restoreWorkbenchState = (base, description) -> new Statement() {
		@Override
		public void evaluate() throws Throwable {
			List<Throwable> failures = new ArrayList<>();
			collectFailure(failures, base::evaluate);
			collectFailure(failures, EmfParsleyEditorWorkbenchTest.this::restoreAndCheckWorkbenchState);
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

	private void hideSeededView(IViewReference reference) {
		if (reference != null && workbenchPage.findViewReference(reference.getId(),
				reference.getSecondaryId()) == reference) {
			workbenchPage.hideView(reference);
			assertNotSame("Fixture Properties reference is still open", reference,
					workbenchPage.findViewReference(reference.getId(), reference.getSecondaryId()));
		}
	}

	private void restoreAndCheckWorkbenchState() {
		if (!workbenchStateCaptured) {
			return;
		}
		restoreActivation(previousActiveEditor);
		for (var view : previouslyVisibleViews) {
			if (workbenchPage.getReference(view) != null && !workbenchPage.isPartVisible(view)) {
				workbenchPage.bringToTop(view);
			}
		}
		restoreActivation(previousActivePart);
		assertSame("Outline reference after test cleanup", previousOutline,
				workbenchPage.findViewReference(IPageLayout.ID_OUTLINE));
		assertSame("Primary Properties reference after test cleanup", previousProperties,
				workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET));
		assertSame("Secondary Properties reference after test cleanup", previousSecondaryProperties,
				workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID));
		if (primaryState != null) {
			primaryState.assertPreserved(workbenchPage, previousProperties);
			assertSame("Active part after test cleanup", previousActivePart, workbenchPage.getActivePart());
		}
		if (occupiedState != null) {
			occupiedState.assertPreserved(workbenchPage, previousSecondaryProperties);
		}
		if (ownedSecondary != null) {
			assertNull("Owned secondary Properties instance after test cleanup", ownedSecondary.getView(false));
		}
		if (ownedSecondaryControl != null) {
			assertTrue("Owned secondary Properties tree was not disposed", ownedSecondaryControl.isDisposed());
		}
	}

	private void restoreActivation(IWorkbenchPart part) {
		if (part != null && workbenchPage.getReference(part) != null && workbenchPage.getActivePart() != part) {
			activatePart(part);
		}
	}

	private void captureWorkbenchState() {
		workbenchPage = getActivePage();
		previousActivePart = workbenchPage.getActivePart();
		previousActiveEditor = workbenchPage.getActiveEditor();
		previousOutline = workbenchPage.findViewReference(IPageLayout.ID_OUTLINE);
		previousProperties = workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET);
		previousSecondaryProperties = workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID);
		for (var reference : workbenchPage.getViewReferences()) {
			var view = reference.getView(false);
			if (view != null && workbenchPage.isPartVisible(view)) {
				previouslyVisibleViews.add(view);
			}
		}
		workbenchStateCaptured = true;
	}

	private void openLibraryEditor() throws Exception {
		captureWorkbenchState();
		var file = importLibraryModel();
		editor = openLibraryTreeEditor(file);
		editorViewer = editorTreeViewer(editor);
		resource = loadedLibraryResource(editorViewer, file);
		library = (Library) resource.getContents().getFirst();
		writer = library.getWriters().getFirst();
	}

	@Test
	public void displaysLibraryHierarchyInContentOutline() throws Exception {
		openLibraryEditor();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = displayedOutlinePage(outline, editor);
		var resourceItem = findUniqueItemByData(((Tree) page.getControl()).getItems(), resource);
		assertCellText(resourceItem, 0, "platform:/resource/MyTestProject/My.extlibrary");
		var libraryItem = outlineLibraryItem(resourceItem);
		assertCellText(libraryItem, 0, LIBRARY_LABEL);
		assertCellText(outlineWriterItem(libraryItem), 0, WRITER_LABEL);
	}

	@Test
	public void selectingWriterInOutlineUpdatesEditorAndStatusLine() throws Exception {
		openLibraryEditor();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = displayedOutlinePage(outline, editor);
		var root = findUniqueItemByData(((Tree) page.getControl()).getItems(), resource);
		var outlineWriter = outlineWriterItem(outlineLibraryItem(root));
		editorViewer.expandToLevel(resource, 2);
		var editorRoot = findUniqueItemByData(editorViewer.getTree().getItems(), resource);
		var editorLibrary = findUniqueItemByData(editorRoot.getItems(), library);
		var editorWriter = findUniqueItemByData(editorLibrary.getItems(), writer);

		page.setSelection(new StructuredSelection(library));
		assertPartSelection(outline, page, library);
		assertEditorSelection(library, editorLibrary);
		assertEquals("Outline status before selecting the writer", LIBRARY_STATUS, readStatusLineMessage(outline));

		page.setSelection(new StructuredSelection(writer));
		assertPartSelection(outline, page, writer);
		assertSingleSelectedItem("Outline", (Tree) page.getControl(), outlineWriter);
		assertEditorSelection(writer, editorWriter);
		assertEquals("Outline status after selecting the writer", WRITER_STATUS, readStatusLineMessage(outline));
	}

	@Test
	public void selectingWriterInEditorUpdatesStatusLine() throws Exception {
		openLibraryEditor();
		select(editorViewer, library);
		assertPartSelection(editor, editorViewer, library);
		assertEquals("Editor status before selecting the writer", LIBRARY_STATUS, readStatusLineMessage(editor));

		select(editorViewer, writer);
		assertPartSelection(editor, editorViewer, writer);
		assertEquals("Editor status after selecting the writer", WRITER_STATUS, readStatusLineMessage(editor));
	}

	@Test
	public void displaysEditorAndOutlineSelectionsInProperties() throws Exception {
		openLibraryEditor();
		assertEditorAndOutlineSelectionsInProperties();
	}

	@Test
	public void usesSecondaryPropertiesWithUnpinnedPrimary() throws Exception {
		assertSelectionsWithPreExistingProperties(false);
	}

	@Test
	public void usesSecondaryPropertiesWithPinnedPrimary() throws Exception {
		assertSelectionsWithPreExistingProperties(true);
	}

	@Test
	public void rejectsOccupiedSecondaryProperties() throws Exception {
		seedProperties(true, true);
		captureWorkbenchState();
		var failure = assertThrows(AssertionError.class, this::openProperties);
		assertTrue(failure.getMessage(), failure.getMessage().contains("The secondary Properties instance is already open"));
	}

	private void assertSelectionsWithPreExistingProperties(boolean pinned) throws Exception {
		seedProperties(pinned, false);
		openLibraryEditor();
		assertEditorAndOutlineSelectionsInProperties();
		assertNotNull("The test opened a secondary Properties instance", ownedSecondary);
		assertNotNull("The test observed the secondary Properties tree", ownedSecondaryControl);
	}

	private void seedProperties(boolean pinned, boolean occupySecondary) throws Exception {
		workbenchPage = getActivePage();
		assertNull("Unexpected existing primary Properties", workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET));
		assertNull("Unexpected existing secondary Properties",
				workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID));
		PropertySheet primary;
		try {
			primary = (PropertySheet) workbenchPage.showView(IPageLayout.ID_PROP_SHEET);
		} finally {
			seededPrimary = workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET);
		}
		primary.setPinned(pinned);
		assertEquals("Pin state of the seeded primary Properties view", pinned, primary.isPinned());
		if (occupySecondary) {
			try {
				workbenchPage.showView(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID, IWorkbenchPage.VIEW_ACTIVATE);
			} finally {
				seededSecondary = workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID);
			}
			occupiedState = snapshotProperties(seededSecondary);
		}
		primaryState = snapshotProperties(seededPrimary);
	}

	private PropertiesState snapshotProperties(IViewReference reference) {
		var view = (PropertySheet) reference.getView(false);
		return new PropertiesState(view, view.isPinned(), workbenchPage.isPartVisible(view));
	}

	/**
	 * Records the observable state of a fixture-seeded Properties instance.
	 *
	 * @author Lorenzo Bettini
	 */
	private record PropertiesState(PropertySheet view, boolean pinned, boolean visible) {
		void assertPreserved(IWorkbenchPage page, IViewReference reference) {
			assertSame("Properties instance after test cleanup", view, reference.getView(false));
			assertEquals("Properties pin state after test cleanup", pinned, view.isPinned());
			assertEquals("Properties visibility after test cleanup", visible, page.isPartVisible(view));
		}
	}

	private void assertEditorAndOutlineSelectionsInProperties() throws Exception {
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var outlinePage = displayedOutlinePage(outline, editor);
		var root = findUniqueItemByData(((Tree) outlinePage.getControl()).getItems(), resource);
		outlineWriterItem(outlineLibraryItem(root));
		activatePart(editor);
		select(editorViewer, resource);
		var properties = openProperties();

		activatePart(editor);
		select(editorViewer, library);
		assertPartSelection(editor, editorViewer, library);
		var propertiesPage = displayedPropertiesPage(properties);
		assertPropertiesInput(propertiesPage, library);
		var propertiesTree = (Tree) propertiesPage.getControl();
		if (ownedSecondary != null) {
			ownedSecondaryControl = propertiesTree;
		}
		assertProperty(propertiesTree, "Name", "My Library");
		assertProperty(propertiesTree, "Address", "Library's address");

		activatePart(outline);
		assertSame("Outline page after activation", outlinePage, displayedOutlinePage(outline, editor));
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

	private PropertySheet openProperties() throws Exception {
		if (workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET) == null) {
			return openView(IPageLayout.ID_PROP_SHEET, PropertySheet.class);
		}
		assertNull("The secondary Properties instance is already open",
				workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID));
		var properties = openView(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID, PropertySheet.class);
		ownedSecondary = workbenchPage.findViewReference(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID);
		return properties;
	}

	private EmfEditorContentOutlinePage displayedOutlinePage(ContentOutline outline, EmfTreeEditor expectedEditor) {
		assertSame("Active editor", expectedEditor, workbenchPage.getActiveEditor());
		var contributor = outline.getAdapter(IContributedContentsView.class);
		assertNotNull("Outline contributing-part adapter", contributor);
		assertSame("Outline contributing editor", expectedEditor, contributor.getContributingPart());
		var page = requireCurrentPage(outline, EmfEditorContentOutlinePage.class);
		assertSame("Displayed Outline and cached editor adapter", page, expectedEditor.getAdapter(IContentOutlinePage.class));
		assertDisplayedTree(outline, page.getControl());
		return page;
	}

	private ExtendedPropertySheetPage displayedPropertiesPage(PropertySheet sheet) {
		var page = requireCurrentPage(sheet, ExtendedPropertySheetPage.class);
		assertDisplayedTree(sheet, page.getControl());
		return page;
	}

	private void assertDisplayedTree(IViewPart view, Control control) {
		assertTrue("Expected a live tree for " + view.getTitle() + " but got " + control,
				control instanceof Tree tree && !tree.isDisposed());
		if (!control.isVisible()) {
			var visibility = new ArrayList<String>();
			for (Control ancestor = control; ancestor != null; ancestor = ancestor.getParent()) {
				visibility.add(ancestor.getClass().getSimpleName() + "=" + ancestor.getVisible());
			}
			waitUntil(view.getTitle() + " tree to become visible (initially " + visibility
					+ ", active part " + workbenchPage.getActivePart() + ")", 2000, control::isVisible);
		}
	}

	private TreeItem outlineLibraryItem(TreeItem resourceItem) {
		expandOutlineItem(resourceItem);
		return findUniqueItemByData(resourceItem.getItems(), library);
	}

	private TreeItem outlineWriterItem(TreeItem libraryItem) {
		expandOutlineItem(libraryItem);
		return findUniqueItemByData(libraryItem.getItems(), writer);
	}

	private void expandOutlineItem(TreeItem item) {
		if (!item.getExpanded()) {
			var event = new Event();
			event.item = item;
			// The page hides its viewer. SWT's setter alone does not materialize JFace children.
			item.getParent().notifyListeners(SWT.Expand, event);
			item.setExpanded(true);
		}
		assertTrue("Expanded Outline item " + item.getText(), item.getExpanded());
	}

	private void assertEditorSelection(Object expected, TreeItem expectedItem) {
		assertSingleSelection("editor viewer", expected, editorViewer.getSelection());
		assertPartProviderSelection(editor, expected);
		assertSingleSelectedItem("editor", editorViewer.getTree(), expectedItem);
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
