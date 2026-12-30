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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.junit.Assert.assertEquals;

import org.junit.Test;

/**
 * Exercises rendering and selection status in the contributed tree editor.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorWorkbenchTest extends AbstractLibraryWorkbenchTest {

	@Test
	public void rendersResourceHierarchyInEditorTree() throws Exception {
		var source = openLibraryEditorFixture();
		var writer = source.library().getWriters().getFirst();

		source.tree().expandToLevel(source.resource(), 2);

		var resourceItem = findUniqueItemByData(source.tree().getTree().getItems(), source.resource());
		var libraryItem = findUniqueItemByData(resourceItem.getItems(), source.library());
		var writerItem = findUniqueItemByData(libraryItem.getItems(), writer);
		assertCellText(resourceItem, 0, "platform:/resource/MyTestProject/My.extlibrary");
		assertCellText(libraryItem, 0, "Library My Library");
		assertCellText(writerItem, 0, "Writer Lorenzo Bettini");
	}

	@Test
	public void selectingWriterInEditorUpdatesStatusLine() throws Exception {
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
}
