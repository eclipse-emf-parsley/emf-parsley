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
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.PERSON__FIRST_NAME;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.PartInitException;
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
		inFormRealm(() -> {
			try {
				view = openView(FORM_VIEW_ID, OnSelectionFormView.class);
			} catch (PartInitException failure) {
				throw new AssertionError("Could not open " + FORM_VIEW_ID, failure);
			}
			activatePart(editor);
		});
	}

	@After
	public void closeContributedParts() {
		if (view == null && editor == null) {
			return;
		}
		inFormRealm(this::closeOwnedFormAndEditor);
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
	public void rebuildsDetailFormForEditorSelection() {
		inFormRealm(() -> {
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
		});
	}

	@Test
	public void bindsLibraryNameFromContributedForm() {
		inFormRealm(() -> {
			var form = selectAndFindForm(library);
			var name = boundText(form, library, LIBRARY__NAME);
			assertEquals("My Library", name.getText());
			assertEquals("My Library", library.getName());
			name.setText("My Library MODIFIED");
			assertEquals("My Library MODIFIED", name.getText());
			assertEquals("My Library MODIFIED", library.getName());
		});
	}

	private void inFormRealm(Runnable action) {
		Realm.runWithDefault(DisplayRealm.getRealm(getDisplay()), action);
	}

	private FormDetailComposite selectAndFindForm(EObject element) {
		select(editorViewer, element);
		assertPartSelection(editor, editorViewer, element);
		var siteContext = view.getSite().getService(IEclipseContext.class);
		assertNotNull(FORM_VIEW_ID + " has no part context", siteContext);
		// The compatibility workbench stores the part parent in its local context.
		var root = siteContext.getLocal(Composite.class);
		assertTrue(FORM_VIEW_ID + " has no live part composite", root != null && !root.isDisposed());
		return requireUniqueDescendant(root, FormDetailComposite.class, form -> true,
				FORM_VIEW_ID + " detail form for " + element);
	}

	private Text boundText(FormDetailComposite form, EObject owner, EStructuralFeature feature) {
		var text = requireBoundControl(form, Text.class, owner, feature);
		assertTrue("Expected editable " + feature.getName(), text.getEditable() && text.isEnabled());
		return text;
	}
}
