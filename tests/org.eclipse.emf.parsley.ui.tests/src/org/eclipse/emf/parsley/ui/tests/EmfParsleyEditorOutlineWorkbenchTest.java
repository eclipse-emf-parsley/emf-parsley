/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.expandTreeItem;

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertSingleSelectedItem;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.junit.Assert.assertEquals;

import java.util.List;

import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Tree;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.views.contentoutline.ContentOutline;
import org.junit.Test;

/**
 * Exercises the editor's displayed Outline and the effects of Outline selection.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorOutlineWorkbenchTest extends AbstractLibraryWorkbenchTest {

	@Test
	public void displaysResourceHierarchyInContentOutline() throws Exception {
		var source = openLibraryEditorFixture();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = assertAndGetDisplayedOutlinePage(outline, source.editor());

		var libraryItem = outlineLibraryItem(page, source);
		expandTreeItem(libraryItem);
		var writerItem = assertAndGetUniqueItemByData(libraryItem.getItems(), source.library().getWriters().getFirst());
		assertCellText(libraryItem.getParentItem(), 0, "platform:/resource/MyTestProject/My.extlibrary");
		assertCellText(libraryItem, 0, "Library My Library");
		assertCellText(writerItem, 0, "Writer Lorenzo Bettini");
	}

	@Test
	public void synchronizesEditorSelectionFromOutline() throws Exception {
		var source = openLibraryEditorFixture();
		var library = source.library();
		var writer = library.getWriters().getFirst();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = assertAndGetDisplayedOutlinePage(outline, source.editor());
		var outlineTree = (Tree) page.getControl();
		var outlineLibrary = outlineLibraryItem(page, source);
		expandTreeItem(outlineLibrary);
		var outlineWriter = assertAndGetUniqueItemByData(outlineLibrary.getItems(), writer);
		source.tree().expandToLevel(source.resource(), 2);
		var editorRoot = assertAndGetUniqueItemByData(source.tree().getTree().getItems(), source.resource());
		var editorLibrary = assertAndGetUniqueItemByData(editorRoot.getItems(), library);
		var editorWriter = assertAndGetUniqueItemByData(editorLibrary.getItems(), writer);

		activatePart(outline);
		page.setSelection(new StructuredSelection(library));
		assertPartSelection(outline, page, library);
		assertSingleSelectedItem("Outline", outlineTree, outlineLibrary);
		assertEditorSelection(source.editor(), library, editorLibrary);

		page.setSelection(new StructuredSelection(writer));
		assertPartSelection(outline, page, writer);
		assertSingleSelectedItem("Outline", outlineTree, outlineWriter);
		assertEditorSelection(source.editor(), writer, editorWriter);
	}

	@Test
	public void synchronizesMultipleOutlineSelection() throws Exception {
		var source = openLibraryEditorFixture();
		var library = source.library();
		var writer = library.getWriters().getFirst();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = assertAndGetDisplayedOutlinePage(outline, source.editor());
		expandTreeItem(outlineLibraryItem(page, source));
		source.tree().expandToLevel(source.resource(), 2);

		activatePart(outline);
		page.setSelection(new StructuredSelection(List.of(library, writer)));

		assertEquals(List.of(library, writer), source.tree().getStructuredSelection().toList());
		assertEquals(List.of(library, writer), ((IStructuredSelection) source.editor().getSelection()).toList());
	}

	@Test
	public void updatesStatusLineForOutlineSelection() throws Exception {
		var source = openLibraryEditorFixture();
		var library = source.library();
		var writer = library.getWriters().getFirst();
		var outline = openView(IPageLayout.ID_OUTLINE, ContentOutline.class);
		var page = assertAndGetDisplayedOutlinePage(outline, source.editor());
		expandTreeItem(outlineLibraryItem(page, source));

		activatePart(outline);
		page.setSelection(new StructuredSelection(library));
		assertEquals("Outline status before selecting the writer",
				"Selected Object: Library My Library", readStatusLineMessage(outline));

		page.setSelection(new StructuredSelection(writer));
		assertEquals("Outline status after selecting the writer",
				"Selected Object: Writer Lorenzo Bettini", readStatusLineMessage(outline));
	}

}
