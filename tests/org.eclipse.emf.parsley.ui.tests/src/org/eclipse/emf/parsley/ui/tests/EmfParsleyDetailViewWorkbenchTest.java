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
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LENDABLE__BORROWERS;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.PERSON__FIRST_NAME;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.pressButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.FormDetailReadOnlyComposite;
import org.eclipse.emf.parsley.composite.MultipleFeatureControl;
import org.eclipse.emf.parsley.editors.EmfEditorContentOutlinePage;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.emf.parsley.views.OnSelectionReadOnlyFormView;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises contributed detail view construction, binding and selection updates.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyDetailViewWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String READ_ONLY_VIEW_ID = "org.eclipse.emf.parsley.readonlyformview";
	private static final String CUSTOM_VIEW_ID = "org.eclipse.emf.parsley.tests.swtbot.views.librarydetailviewcustom";

	private LibraryEditorFixture source;

	@Before
	public void openSourceEditor() throws Exception {
		source = openLibraryEditorFixture();
	}

	@Test
	public void createsReadOnlyDetailForSelectedObject() throws Exception {
		var view = openView(READ_ONLY_VIEW_ID, OnSelectionReadOnlyFormView.class);
		var library = source.library();
		activatePart(source.editor());
		select(source.tree(), library);
		assertPartSelection(source.editor(), source.tree(), library);

		var form = detailForm(view, FormDetailReadOnlyComposite.class);
		var address = requireBoundControl(form, Text.class, library, ADDRESSABLE__ADDRESS);
		assertEquals("Library's address", address.getText());
	}

	@Test
	public void offersContributedReferenceProposals() throws Exception {
		var view = openView(CUSTOM_VIEW_ID, OnSelectionFormView.class);
		var library = source.library();
		var book = (Book) library.getStock().getFirst();
		activatePart(source.editor());
		select(source.tree(), book);
		assertPartSelection(source.editor(), source.tree(), book);

		var field = requireBoundControl(detailForm(view, FormDetailComposite.class),
				MultipleFeatureControl.class, book, LENDABLE__BORROWERS);
		var borrower = library.getBorrowers().getFirst();

		runWithExpectedDialog(getWorkbenchWindow().getShell(), 5000, () -> pressButton(field.getButton()),
				"Select -- Book: Lorenzo's Book", shell -> {
					var choices = requireUniqueDescendant(shell, Table.class,
							table -> Arrays.stream(table.getItems()).anyMatch(item -> item.getData() == borrower),
							"table of available reference choices");
					assertEquals("Borrower: Foo", findUniqueItemByData(choices.getItems(), borrower).getText());
					assertTrue("Expected a custom borrower proposal", Arrays.stream(choices.getItems())
							.anyMatch(item -> "Borrower: Fake Borrower".equals(item.getText())));
					pressDialogButton(shell, "Cancel");
				});
	}

	@Test
	public void rebuildsDetailFormForEditorSelection() throws Exception {
		var view = openWritableDetailView();
		var library = source.library();
		activatePart(source.editor());
		var writer = library.getWriters().getFirst();
		select(source.tree(), writer);
		assertPartSelection(source.editor(), source.tree(), writer);
		var writerForm = detailForm(view, FormDetailComposite.class);
		assertEquals("writer's address", boundText(writerForm, writer, ADDRESSABLE__ADDRESS).getText());

		select(source.tree(), library);
		assertPartSelection(source.editor(), source.tree(), library);
		var libraryForm = detailForm(view, FormDetailComposite.class);
		assertTrue("Previous Writer form should be disposed", writerForm.isDisposed());
		assertEquals("Library's address", boundText(libraryForm, library, ADDRESSABLE__ADDRESS).getText());

		select(source.tree(), writer);
		assertPartSelection(source.editor(), source.tree(), writer);
		var reopenedWriterForm = detailForm(view, FormDetailComposite.class);
		assertTrue("Previous Library form should be disposed", libraryForm.isDisposed());
		assertEquals("writer's address", boundText(reopenedWriterForm, writer, ADDRESSABLE__ADDRESS).getText());
		assertEquals("Lorenzo", boundText(reopenedWriterForm, writer, PERSON__FIRST_NAME).getText());
	}

	@Test
	public void writesTextEditsToBoundModel() throws Exception {
		var view = openWritableDetailView();
		var library = source.library();
		activatePart(source.editor());
		select(source.tree(), library);
		assertPartSelection(source.editor(), source.tree(), library);
		var form = detailForm(view, FormDetailComposite.class);
		var name = boundText(form, library, LIBRARY__NAME);
		assertEquals("My Library", name.getText());

		name.setText("My Library MODIFIED");

		assertEquals("My Library MODIFIED", library.getName());
	}

	@Test
	public void receivesOutlineSelectionInDetailView() throws Exception {
		var detailView = openWritableDetailView();
		var library = source.library();
		activatePart(source.editor());
		select(source.tree(), library.getWriters().getFirst());
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = requireCurrentPage(outline, EmfEditorContentOutlinePage.class);
		activatePart(outline);

		page.setSelection(new StructuredSelection(library));

		assertPartSelection(outline, page, library);
		var address = requireBoundControl(detailForm(detailView, FormDetailComposite.class),
				Text.class, library, ADDRESSABLE__ADDRESS);
		assertEquals("Library's address", address.getText());
	}

	private static Text boundText(FormDetailComposite form, EObject owner, EStructuralFeature feature) {
		var text = requireBoundControl(form, Text.class, owner, feature);
		assertTrue("Expected editable " + feature.getName(), text.getEditable() && text.isEnabled());
		return text;
	}
}
