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
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.pressButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.function.Function;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.FormDetailReadOnlyComposite;
import org.eclipse.emf.parsley.composite.MultipleFeatureControl;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.emf.parsley.views.OnSelectionReadOnlyFormView;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Exercises the configuration of contributed detail views.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyDetailViewWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String READ_ONLY_VIEW_ID = "org.eclipse.emf.parsley.readonlyformview";
	private static final String CUSTOM_VIEW_ID = "org.eclipse.emf.parsley.tests.swtbot.views.librarydetailviewcustom";

	@Test
	public void createsReadOnlyDetailForSelectedObject() throws Exception {
		var view = openView(READ_ONLY_VIEW_ID, OnSelectionReadOnlyFormView.class);
		var library = openEditorAndSelect(model -> model);

		var form = detailForm(view, FormDetailReadOnlyComposite.class);
		var address = requireBoundControl(form, Text.class, library, ADDRESSABLE__ADDRESS);
		assertEquals("Library's address", address.getText());
	}

	@Test
	public void offersContributedReferenceProposals() throws Exception {
		var view = openView(CUSTOM_VIEW_ID, OnSelectionFormView.class);
		var library = openEditorAndSelect(model -> model.getStock().getFirst());
		var book = (Book) library.getStock().getFirst();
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

	private Library openEditorAndSelect(Function<Library, EObject> selectedObject) throws Exception {
		var file = importLibraryModel();
		var editor = openLibraryTreeEditor(file);
		var tree = editorTreeViewer(editor);
		var resource = loadedLibraryResource(tree, file);
		var library = (Library) resource.getContents().getFirst();
		var selected = selectedObject.apply(library);
		activatePart(editor);
		select(tree, selected);
		assertPartSelection(editor, tree, selected);
		return library;
	}
}
