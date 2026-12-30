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

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.ADDRESSABLE__ADDRESS;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.BOOK__AUTHOR;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.PERSON__FIRST_NAME;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectComboItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.editors.EmfEditorContentOutlinePage;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.emf.parsley.views.OnSelectionReadOnlyFormView;
import org.eclipse.emf.parsley.views.OnSelectionTreeFormView;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPropertyListener;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises live form controls driven by selection in the contributed editor.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyFormWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String FORM_VIEW_ID = "org.eclipse.emf.parsley.formview";
	private static final String READ_ONLY_VIEW_ID = "org.eclipse.emf.parsley.readonlyformview";
	private static final String TREE_FORM_VIEW_ID = "org.eclipse.emf.parsley.treeformview";

	private OnSelectionFormView view;
	private EmfTreeEditor editor;
	private TreeViewer editorViewer;
	private Library library;

	@Before
	public void openContributedParts() throws Exception {
		assertNull("The test requires its own form view", getActivePage().findViewReference(FORM_VIEW_ID));
		var file = importLibraryModel();
		editor = openLibraryTreeEditor(file);
		editorViewer = editorTreeViewer(editor);
		library = (Library) loadedLibraryResource(editorViewer, file).getContents().getFirst();
		activatePart(editor);
	}

	@After
	public void closeContributedParts() {
		if (view == null && editor == null) {
			return;
		}
		closeOwnedFormAndEditor();
	}

	private void closeOwnedFormAndEditor() {
		try {
			if (view != null) {
				assertSame("Only close the test-owned form view", view, findView(FORM_VIEW_ID));
				closeView(FORM_VIEW_ID);
			}
		} finally {
			if (editor != null) {
				closeEditor(editor);
			}
		}
	}

	@Test
	public void rebuildsDetailFormForEditorSelection() throws Exception {
		view = openView(FORM_VIEW_ID, OnSelectionFormView.class);
		activatePart(editor);
		var writer = library.getWriters().getFirst();
		var writerForm = selectAndFindForm(writer);
		assertEquals("writer's address", boundText(writerForm, writer, ADDRESSABLE__ADDRESS).getText());
		var libraryForm = selectAndFindForm(library);
		assertTrue("Previous Writer form should be disposed", writerForm.isDisposed());
		assertEquals("Library's address", boundText(libraryForm, library, ADDRESSABLE__ADDRESS).getText());
		var reopenedWriterForm = selectAndFindForm(writer);
		assertTrue("Previous Library form should be disposed", libraryForm.isDisposed());
		assertEquals("writer's address", boundText(reopenedWriterForm, writer, ADDRESSABLE__ADDRESS).getText());
		assertEquals("Lorenzo", boundText(reopenedWriterForm, writer, PERSON__FIRST_NAME).getText());
	}

	@Test
	public void bindsLibraryNameFromContributedForm() throws Exception {
		view = openView(FORM_VIEW_ID, OnSelectionFormView.class);
		activatePart(editor);
		var form = selectAndFindForm(library);
		var name = boundText(form, library, LIBRARY__NAME);
		assertEquals("My Library", name.getText());
		assertEquals("My Library", library.getName());
		name.setText("My Library MODIFIED");
		assertEquals("My Library MODIFIED", name.getText());
		assertEquals("My Library MODIFIED", library.getName());
	}

	@Test
	public void receivesOutlineSelectionInDetailView() throws Exception {
		var detailView = openView(FORM_VIEW_ID, OnSelectionFormView.class);
		assertReceivesOutlineSelection(detailView);
	}

	@Test
	public void receivesOutlineSelectionInReadOnlyDetailView() throws Exception {
		var detailView = openView(READ_ONLY_VIEW_ID, OnSelectionReadOnlyFormView.class);
		assertReceivesOutlineSelection(detailView);
	}

	@Test
	public void deliversEditorSelectionToTreeFormMaster() throws Exception {
		var treeForm = openView(TREE_FORM_VIEW_ID, OnSelectionTreeFormView.class);
		var master = viewTreeViewer(treeForm);
		activatePart(editor);

		select(editorViewer, library);

		assertPartSelection(editor, editorViewer, library);
		assertSame(library, master.getInput());
		var writer = library.getWriters().getFirst();
		assertEquals("Writer Lorenzo Bettini", findUniqueItemByData(master.getTree().getItems(), writer).getText());
	}

	@Test
	public void notifiesEditorWhenBoundTextChanges() throws Exception {
		view = openView(FORM_VIEW_ID, OnSelectionFormView.class);
		activatePart(editor);
		var name = boundText(selectAndFindForm(library), library, LIBRARY__NAME);
		assertEditorNotifiedBy(() -> name.setText("Renamed model"));
	}

	@Test
	public void notifiesEditorWhenBoundReferenceIsCleared() throws Exception {
		view = openView(FORM_VIEW_ID, OnSelectionFormView.class);
		activatePart(editor);
		var book = (Book) library.getStock().getFirst();
		var author = requireBoundControl(selectAndFindForm(book), Combo.class, book, BOOK__AUTHOR);
		assertEditorNotifiedBy(() -> selectComboItem(author, ""));
	}

	private void assertReceivesOutlineSelection(OnSelectionFormView detailView) throws Exception {
		activatePart(editor);
		select(editorViewer, library.getWriters().getFirst());
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = requireCurrentPage(outline, EmfEditorContentOutlinePage.class);
		activatePart(outline);

		page.setSelection(new StructuredSelection(library));

		assertPartSelection(outline, page, library);
		var address = requireBoundControl(detailForm(detailView, FormDetailComposite.class),
				Text.class, library, ADDRESSABLE__ADDRESS);
		assertEquals("Library's address", address.getText());
	}

	private void assertEditorNotifiedBy(Runnable edit) {
		assertFalse(editor.isDirty());
		var notifications = new ArrayList<Boolean>();
		IPropertyListener listener = (source, property) -> {
			if (source == editor && property == IEditorPart.PROP_DIRTY) {
				notifications.add(editor.isDirty());
			}
		};
		editor.addPropertyListener(listener);
		try {
			edit.run();
			waitUntil("source editor dirty notification", 5000, () -> !notifications.isEmpty());
			assertEquals(List.of(true), notifications);
		} finally {
			editor.removePropertyListener(listener);
		}
	}

	private FormDetailComposite selectAndFindForm(EObject element) {
		select(editorViewer, element);
		assertPartSelection(editor, editorViewer, element);
		return detailForm(view, FormDetailComposite.class);
	}

	private Text boundText(FormDetailComposite form, EObject owner, EStructuralFeature feature) {
		var text = requireBoundControl(form, Text.class, owner, feature);
		assertTrue("Expected editable " + feature.getName(), text.getEditable() && text.isEnabled());
		return text;
	}
}
