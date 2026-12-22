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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelection;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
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
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.jface.action.IContributionManager;
import org.eclipse.jface.action.StatusLineManager;
import org.eclipse.jface.action.SubStatusLineManager;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CLabel;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.IViewSite;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.part.IContributedContentsView;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.eclipse.ui.views.contentoutline.IContentOutlinePage;
import org.eclipse.ui.views.properties.PropertySheet;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.ExternalResource;

/**
 * Exercises the displayed pages and status line of a contributed EMF Tree Editor.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String TREE_EDITOR_ID = "org.eclipse.emf.parsley.editors.treeEditor";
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

	private EmfTreeEditor editor;
	private TreeViewer editorViewer;
	private Resource resource;
	private Library library;
	private Writer writer;

	// The test rule wraps the inherited @After, which closes parts and deletes the project.
	@Rule
	public final ExternalResource restoreWorkbenchState = new ExternalResource() {
		@Override
		protected void after() {
			if (workbenchPage == null) {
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
		}
	};

	private void restoreActivation(IWorkbenchPart part) {
		if (part != null && workbenchPage.getReference(part) != null && workbenchPage.getActivePart() != part) {
			activatePart(part);
		}
	}

	@Before
	public void openLibraryEditor() throws Exception {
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

		var project = importProject(LibraryFixtures.bundle(), LibraryFixtures.PROJECT_DIRECTORY);
		var file = project.getFile(LibraryFixtures.MODEL_FILENAME);
		assertTrue(file + " was not imported", file.isAccessible());
		editor = openEditor(file, TREE_EDITOR_ID, EmfTreeEditor.class);
		editorViewer = editorTreeViewer(editor);
		resource = getLoadedResource(editorViewer, platformResourceURI(file));
		library = (Library) resource.getContents().getFirst();
		writer = library.getWriters().getFirst();
	}

	@Test
	public void displaysLibraryHierarchyInContentOutline() throws Exception {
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
		assertEquals("Outline status before selecting the writer", LIBRARY_STATUS, statusMessageLabel(outline).getText());

		page.setSelection(new StructuredSelection(writer));
		assertPartSelection(outline, page, writer);
		var outlineSelection = ((Tree) page.getControl()).getSelection();
		assertEquals("Number of selected Outline items", 1, outlineSelection.length);
		assertSame("Selected Outline item", outlineWriter, outlineSelection[0]);
		assertEditorSelection(writer, editorWriter);
		assertEquals("Outline status after selecting the writer", WRITER_STATUS, statusMessageLabel(outline).getText());
	}

	@Test
	public void selectingWriterInEditorUpdatesStatusLine() {
		select(editorViewer, library);
		assertPartSelection(editor, editorViewer, library);
		assertEquals("Editor status before selecting the writer", LIBRARY_STATUS, statusMessageLabel(editor).getText());

		select(editorViewer, writer);
		assertPartSelection(editor, editorViewer, writer);
		assertEquals("Editor status after selecting the writer", WRITER_STATUS, statusMessageLabel(editor).getText());
	}

	@Test
	public void displaysEditorAndOutlineSelectionsInProperties() throws Exception {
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
		return openView(IPageLayout.ID_PROP_SHEET, PROPERTIES_SECONDARY_ID, PropertySheet.class);
	}

	private EmfEditorContentOutlinePage displayedOutlinePage(ContentOutline outline, EmfTreeEditor expectedEditor) {
		assertSame("Active editor", expectedEditor, workbenchPage.getActiveEditor());
		var contributor = outline.getAdapter(IContributedContentsView.class);
		assertNotNull("Outline contributing-part adapter", contributor);
		assertSame("Outline contributing editor", expectedEditor, contributor.getContributingPart());
		var page = outline.getCurrentPage();
		assertTrue("Expected a displayed Parsley Outline page but got " + page,
				page instanceof EmfEditorContentOutlinePage);
		assertSame("Displayed Outline and cached editor adapter", page, expectedEditor.getAdapter(IContentOutlinePage.class));
		assertDisplayedTree(outline, page.getControl());
		return (EmfEditorContentOutlinePage) page;
	}

	private ExtendedPropertySheetPage displayedPropertiesPage(PropertySheet sheet) {
		var page = sheet.getCurrentPage();
		assertTrue("Expected a displayed EMF property sheet page but got " + page,
				page instanceof ExtendedPropertySheetPage);
		assertDisplayedTree(sheet, page.getControl());
		return (ExtendedPropertySheetPage) page;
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
		assertSingleSelection("editor site", expected, editor.getSite().getSelectionProvider().getSelection());
		var treeSelection = editorViewer.getTree().getSelection();
		assertEquals("Number of selected editor items", 1, treeSelection.length);
		assertSame("Selected editor item", expectedItem, treeSelection[0]);
	}

	private CLabel statusMessageLabel(IWorkbenchPart activePart) {
		assertSame("Part whose status is displayed", activePart, workbenchPage.getActivePart());
		var site = activePart.getSite();
		var bars = site instanceof IEditorSite editorSite ? editorSite.getActionBars() : ((IViewSite) site).getActionBars();
		IContributionManager manager = bars.getStatusLineManager();
		while (manager instanceof SubStatusLineManager subManager) {
			manager = subManager.getParent();
		}
		assertTrue(activePart.getTitle() + " status line manager: " + manager, manager instanceof StatusLineManager);
		var control = ((StatusLineManager) manager).getControl();
		assertTrue(activePart.getTitle() + " status line control: " + control,
				control instanceof Composite && !control.isDisposed() && control.isVisible()
						&& control.getShell() == getWorkbenchWindow().getShell());
		// JFace exposes the control, while its direct message CLabel is a layout detail.
		var labels = Arrays.stream(((Composite) control).getChildren())
				.filter(CLabel.class::isInstance)
				.map(CLabel.class::cast)
				.filter(CLabel::isVisible)
				.toList();
		assertEquals(activePart.getTitle() + " visible status line labels in " + control, 1, labels.size());
		return labels.getFirst();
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
