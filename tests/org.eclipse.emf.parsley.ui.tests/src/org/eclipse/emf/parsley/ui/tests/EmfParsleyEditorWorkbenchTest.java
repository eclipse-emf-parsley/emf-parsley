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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitSingleSelection;
import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EValidator;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.ui.ide.IDE;
import org.junit.Test;

/**
 * Exercises rendering, selection status and marker navigation in the
 * contributed tree editor.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorWorkbenchTest extends AbstractLibraryWorkbenchTest {

	@Test
	public void rendersResourceHierarchyInEditorTree() throws Exception {
		var source = openLibraryEditorFixture();
		var writer = source.library().getWriters().getFirst();

		source.tree().expandToLevel(source.resource(), 2);

		var resourceItem = assertAndGetUniqueItemByData(source.tree().getTree().getItems(), source.resource());
		var libraryItem = assertAndGetUniqueItemByData(resourceItem.getItems(), source.library());
		var writerItem = assertAndGetUniqueItemByData(libraryItem.getItems(), writer);
		assertCellText(resourceItem, 0, "platform:/resource/MyTestProject/My.extlibrary");
		assertCellText(libraryItem, 0, "Library My Library");
		assertCellText(writerItem, 0, "Writer Lorenzo Bettini");
	}

	@Test
	public void updatesStatusLineForEditorSelection() throws Exception {
		var source = openLibraryEditorFixture();
		var library = source.library();
		var writer = library.getWriters().getFirst();
		activatePart(source.editor());

		select(source.tree(), library);
		assertPartSelection(source.editor(), source.tree(), library);
		assertEquals("Editor status before selecting the writer",
				"Selected Object: Library My Library", readStatusLineMessage(source.editor()));

		select(source.tree(), writer);
		assertPartSelection(source.editor(), source.tree(), writer);
		assertEquals("Editor status after selecting the writer",
				"Selected Object: Writer Lorenzo Bettini", readStatusLineMessage(source.editor()));
	}

	@Test
	public void updatesStatusLineForMultipleSelection() throws Exception {
		var source = openLibraryEditorFixture();
		var writer = source.library().getWriters().getFirst();

		source.tree().setSelection(new StructuredSelection(List.of(source.library(), writer)), true);

		assertEquals(List.of(source.library(), writer), ((IStructuredSelection) source.editor().getSelection()).toList());
		assertEquals("Selected 2 Objects", readStatusLineMessage(source.editor()));
	}

	@Test
	public void revealsObjectOfEmfProblemMarker() throws Exception {
		var source = openLibraryEditorFixture();
		var writer = source.library().getWriters().getFirst();
		var marker = source.file().createMarker(EValidator.MARKER,
				Map.of(EValidator.URI_ATTRIBUTE, EcoreUtil.getURI(writer).toString()));

		IDE.gotoMarker(source.editor(), marker);

		awaitSingleSelection(source.tree(), writer);
		assertPartProviderSelection(source.editor(), writer);
	}
}
