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
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectComboItem;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.editors.EmfEditorContentOutlinePage;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.junit.Before;
import org.junit.Test;

/**
 * Specifies the selection-driven form view: each object selected in another
 * part replaces the detail form with one bound to that object, a selection
 * without objects keeps the current form, and form edits are commands of the
 * source editor's editing domain.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionFormViewWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private LibraryEditorFixture source;
	private Library library;
	private OnSelectionFormView view;

	@Before
	public void openSourceEditorAndFormView() throws Exception {
		source = openLibraryEditorFixture();
		library = source.library();
		view = openWritableDetailView();
	}

	@Test
	public void createsDetailFormBoundToSelectedObject() {
		var writer = library.getWriters().getFirst();

		publishSelection(source.editor(), source.tree(), writer);

		var form = currentForm();
		assertEquals("writer's address", boundText(form, writer, ADDRESSABLE__ADDRESS).getText());
		assertEquals("Lorenzo", boundText(form, writer, PERSON__FIRST_NAME).getText());
	}

	@Test
	public void replacesDetailFormWhenSelectionChanges() {
		publishSelection(source.editor(), source.tree(), library.getWriters().getFirst());
		var writerForm = currentForm();

		publishSelection(source.editor(), source.tree(), library);

		assertTrue("The previous form is not disposed", writerForm.isDisposed());
		assertEquals("Library's address", boundText(currentForm(), library, ADDRESSABLE__ADDRESS).getText());
	}

	@Test
	public void keepsDetailFormForSelectionWithoutEObject() {
		publishSelection(source.editor(), source.tree(), library);
		var form = currentForm();

		publishSelection(source.editor(), source.tree(), source.resource());

		assertFalse("The form was disposed", form.isDisposed());
		assertSame(form, currentForm());
	}

	@Test
	public void showsDetailOfOutlineSelection() throws Exception {
		publishSelection(source.editor(), source.tree(), library.getWriters().getFirst());
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = assertAndGetCurrentPage(outline, EmfEditorContentOutlinePage.class);
		activatePart(outline);

		page.setSelection(new StructuredSelection(library));

		assertPartSelection(outline, page, library);
		assertEquals("Library's address", boundText(currentForm(), library, ADDRESSABLE__ADDRESS).getText());
	}

	@Test
	public void executesTextEditInSourceEditorDomain() {
		publishSelection(source.editor(), source.tree(), library);
		activatePart(view);
		var name = boundText(currentForm(), library, LIBRARY__NAME);
		var editor = source.editor();

		withDirtyNotifications(editor, notifications -> {
			name.setText("Renamed library");

			assertSame(library, assertAndGetUndoCommand(source.commandStack(), SetCommand.class).getOwner());
			assertEquals("Renamed library", library.getName());
			awaitDirtyNotifications(editor, notifications, List.of(true));
		});
	}

	@Test
	public void executesReferenceClearInSourceEditorDomain() {
		var book = library.getBooks().getFirst();
		var writer = book.getAuthor();
		assertNotNull("Expected an author to clear", writer);
		publishSelection(source.editor(), source.tree(), book);
		var author = assertAndGetBoundControl(currentForm(), Combo.class, book, BOOK__AUTHOR);
		assertFalse(source.commandStack().canUndo());

		var editor = source.editor();
		withDirtyNotifications(editor, notifications -> {
			selectComboItem(author, "");

			assertNull(book.getAuthor());
			awaitDirtyNotifications(editor, notifications, List.of(true));
		});
		source.commandStack().undo();
		assertSame(writer, book.getAuthor());
	}

	private FormDetailComposite currentForm() {
		return detailForm(view, FormDetailComposite.class);
	}

	private static Text boundText(FormDetailComposite form, EObject owner, EStructuralFeature feature) {
		var text = assertAndGetBoundControl(form, Text.class, owner, feature);
		assertTrue("Expected editable " + feature.getName(), text.getEditable() && text.isEnabled());
		return text;
	}
}
