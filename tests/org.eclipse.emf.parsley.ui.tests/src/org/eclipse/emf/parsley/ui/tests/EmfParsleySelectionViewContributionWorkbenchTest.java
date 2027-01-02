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

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LENDABLE__BORROWERS;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.pressButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSameElementsIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertTableRowDataIgnoringOrder;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.displayedElements;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookColumns;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookRows;
import static org.eclipse.emf.parsley.ui.tests.LibraryViewAssertions.assertBookTitle;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.MultipleFeatureControl;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableFormView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryBooksTableView;
import org.eclipse.emf.parsley.tests.views.library.TestOnSelectionLibraryTreeViewWithResourceURI;
import org.eclipse.emf.parsley.views.OnSelectionFormView;
import org.eclipse.swt.widgets.Table;
import org.junit.Test;

/**
 * Exercises the contributed configuration and customizations of
 * selection-driven views: configured table columns, an initial resource
 * loaded through {@code init(URI)}, a contributed table content provider and
 * contributed reference proposals. Each test opens only the parts it needs.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionViewContributionWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private static final String CUSTOM_TABLE_VIEW_ID =
			"org.eclipse.emf.parsley.tests.views.librarybookstableviewcustomcontentprovider";

	@Test
	public void tableBuildsConfiguredEClassColumnsBeforeSelection() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableView.DEFAULT_VIEW_ID,
				TestOnSelectionLibraryBooksTableView.class);

		assertBookColumns(viewTableViewer(view));
	}

	@Test
	public void tableFormMasterBuildsConfiguredEClassColumnsBeforeSelection() throws Exception {
		var view = openView(TestOnSelectionLibraryBooksTableFormView.DEFAULT_VIEW_ID,
				TestOnSelectionLibraryBooksTableFormView.class);

		assertBookColumns(viewTableViewer(view));
	}

	@Test
	public void treeDisplaysResourceLoadedFromUri() throws Exception {
		var view = openView("org.eclipse.emf.parsley.tests.views.libraryview",
				TestOnSelectionLibraryTreeViewWithResourceURI.class);
		var viewer = viewTreeViewer(view);
		var uri = TestOnSelectionLibraryTreeViewWithResourceURI.resourceUri;

		var resource = assertAndGetLoadedResource(viewer, URI.createURI(uri));

		var resourceItem = assertAndGetUniqueItemByData(viewer.getTree().getItems(), resource);
		assertCellText(resourceItem, 0, uri);
		viewer.expandToLevel(resource, 1);
		assertCellText(assertAndGetUniqueItemByData(resourceItem.getItems(), resource.getContents().getFirst()), 0,
				"Library My Library");
	}

	@Test
	public void treeReplacesResourceLoadedFromUriWithSelection() throws Exception {
		var viewer = viewTreeViewer(openView("org.eclipse.emf.parsley.tests.views.libraryview",
				TestOnSelectionLibraryTreeViewWithResourceURI.class));
		viewer.expandAll();
		var source = openLibraryEditorFixture();

		publishSelection(source.editor(), source.tree(), source.library());

		assertSame(source.library(), viewer.getInput());
		assertSameElementsIgnoringOrder(source.library().eContents(), displayedElements(viewer));
	}

	@Test
	public void tableUsesContributedContentProvider() throws Exception {
		var source = openLibraryEditorFixture();
		var table = viewTableViewer(openView(CUSTOM_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class));
		var writer = source.library().getWriters().getFirst();

		publishSelection(source.editor(), source.tree(), writer);

		assertTableRowDataIgnoringOrder(table, writer.getBooks().toArray());
		assertBookTitle(table, writer.getBooks().getFirst(), "Lorenzo's Book");
		assertBookTitle(table, writer.getBooks().getLast(), "Another Book");
		var firstRow = assertAndGetUniqueItemByData(table.getTable().getItems(), writer.getBooks().getFirst());
		assertCellText(firstRow, "author", "Writer Lorenzo Bettini");
	}

	@Test
	public void tableFallsBackToDefaultContentForOtherSelections() throws Exception {
		var source = openLibraryEditorFixture();
		var table = viewTableViewer(openView(CUSTOM_TABLE_VIEW_ID, TestOnSelectionLibraryBooksTableView.class));
		var library = source.library();

		publishSelection(source.editor(), source.tree(), library);
		assertSame(library, table.getInput());
		assertBookRows(table, library);

		publishSelection(source.editor(), source.tree(), source.resource());
		assertSame(source.resource(), table.getInput());
		assertBookRows(table, library);
	}

	@Test
	public void tableFormMasterUsesContributedContentProvider() throws Exception {
		var source = openLibraryEditorFixture();
		var view = openView(TestOnSelectionLibraryBooksTableFormView.CUSTOM_PROVIDER_VIEW_ID,
				TestOnSelectionLibraryBooksTableFormView.class);
		var writer = source.library().getWriters().getFirst();

		publishSelection(source.editor(), source.tree(), writer);

		assertTableRowDataIgnoringOrder(viewTableViewer(view), writer.getBooks().toArray());
	}

	@Test
	public void formOffersContributedReferenceProposals() throws Exception {
		var source = openLibraryEditorFixture();
		var view = openView("org.eclipse.emf.parsley.tests.swtbot.views.librarydetailviewcustom",
				OnSelectionFormView.class);
		var library = source.library();
		var book = (Book) library.getStock().getFirst();
		publishSelection(source.editor(), source.tree(), book);
		var field = assertAndGetBoundControl(detailForm(view, FormDetailComposite.class),
				MultipleFeatureControl.class, book, LENDABLE__BORROWERS);
		var borrower = library.getBorrowers().getFirst();

		runWithExpectedDialog(getWorkbenchWindow().getShell(), 5000, () -> pressButton(field.getButton()),
				"Select -- Book: Lorenzo's Book", shell -> {
					var choices = assertAndGetUniqueDescendant(shell, Table.class,
							table -> Arrays.stream(table.getItems()).anyMatch(item -> item.getData() == borrower),
							"table of available reference choices");
					assertEquals("Borrower: Foo", assertAndGetUniqueItemByData(choices.getItems(), borrower).getText());
					assertTrue("Expected a custom borrower proposal", Arrays.stream(choices.getItems())
							.anyMatch(item -> "Borrower: Fake Borrower".equals(item.getText())));
					pressDialogButton(shell, "Cancel");
				});
	}
}
