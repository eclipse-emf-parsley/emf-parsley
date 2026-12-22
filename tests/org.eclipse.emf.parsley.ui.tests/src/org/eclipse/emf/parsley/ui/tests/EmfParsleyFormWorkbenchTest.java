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

import static org.eclipse.emf.parsley.composite.AbstractControlFactory.EOBJECT_KEY;
import static org.eclipse.emf.parsley.composite.AbstractControlFactory.ESTRUCTURALFEATURE_KEY;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.ADDRESSABLE__ADDRESS;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.PERSON__FIRST_NAME;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.e4.core.contexts.IEclipseContext;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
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
public class EmfParsleyFormWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	private static final String FORM_VIEW_ID = "org.eclipse.emf.parsley.formview";
	private static final String TREE_EDITOR_ID = "org.eclipse.emf.parsley.editors.treeEditor";

	private OnSelectionFormView view;
	private EmfTreeEditor editor;
	private TreeViewer editorViewer;
	private Library library;
	private boolean formEditAttempted;

	@Before
	public void openContributedParts() throws Exception {
		assertNull("The test requires its own form view", getActivePage().findViewReference(FORM_VIEW_ID));
		var project = importProject(LibraryFixtures.bundle(), LibraryFixtures.PROJECT_DIRECTORY);
		var file = project.getFile(LibraryFixtures.MODEL_FILENAME);
		assertTrue(file + " was not imported", file.isAccessible());
		editor = openEditor(file, TREE_EDITOR_ID, EmfTreeEditor.class);
		editorViewer = editorTreeViewer(editor);
		library = (Library) getLoadedResource(editorViewer, platformResourceURI(file)).getContents().getFirst();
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
		inFormRealm(() -> {
			try {
				if (formEditAttempted) {
					finishQueuedEditorUpdate();
				}
			} finally {
				closeOwnedFormAndEditor();
			}
		});
	}

	private void finishQueuedEditorUpdate() {
		// The command-stack notification queues editor selection in a second
		// callback. Let both run before closing the parts, even after a failed test.
		var display = getDisplay();
		var delivered = new boolean[1];
		display.asyncExec(() -> display.asyncExec(() -> delivered[0] = true));
		waitUntil("queued form-edit callbacks before closing the editor", 5000, () -> delivered[0]);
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
			formEditAttempted = true;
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
		var root = siteContext.getLocal(Composite.class);
		assertTrue(FORM_VIEW_ID + " has no live part composite", root != null && !root.isDisposed());
		return findUniqueControl(root, FormDetailComposite.class, form -> true, "detail form for " + element);
	}

	private Text boundText(FormDetailComposite form, EObject owner, EStructuralFeature feature) {
		var text = findUniqueControl(form, Text.class, control ->
				control.getData(EOBJECT_KEY) == owner && control.getData(ESTRUCTURALFEATURE_KEY) == feature,
				"bound Text for " + owner.eClass().getName() + "." + feature.getName());
		assertTrue("Expected editable " + feature.getName(), text.getEditable() && text.isEnabled());
		return text;
	}

	private <T extends Control> T findUniqueControl(Composite root, Class<T> type,
			Predicate<T> matches, String description) {
		var controls = new ArrayList<T>();
		collectControls(root, type, matches, controls);
		assertEquals(FORM_VIEW_ID + " expected one " + description, 1, controls.size());
		return controls.getFirst();
	}

	private static <T extends Control> void collectControls(Composite parent, Class<T> type,
			Predicate<T> matches, List<T> controls) {
		for (var child : parent.getChildren()) {
			if (type.isInstance(child) && matches.test(type.cast(child))) {
				controls.add(type.cast(child));
			}
			if (child instanceof Composite composite) {
				collectControls(composite, type, matches, controls);
			}
		}
	}
}
