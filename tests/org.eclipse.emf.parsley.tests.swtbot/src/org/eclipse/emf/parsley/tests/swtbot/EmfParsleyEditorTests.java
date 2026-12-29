/*******************************************************************************
 * Copyright (c) 2013, 2026 RCP Vision (http://www.rcp-vision.com) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 * 
 * Contributors:
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.swtbot;

import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotEditor;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lorenzo Bettini
 * 
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EmfParsleyEditorTests extends EmfParsleySWTBotAbstractTests {

	@Test
	public void canAccessContextMenuOfLibrary() throws Exception {
		SWTBotTreeItem libraryNode = getLibraryNode(openEditorAndGetTreeRoot(
				EMF_TREE_EDITOR, MY_EXTLIBRARY, MY_EXT_LIBRARY_PLATFORM_URI));
		canAccessStandardEditingActions(libraryNode);
		clickOnContextMenu(libraryNode, NEW_CHILD, BOOK_ON_TAPE);
		// check that the new item was created
		libraryNode.expand().getNode(BOOK_ON_TAPE);
		SWTBotEditor editor = assertEditorDirty(EMF_TREE_EDITOR);
		undo("New " + BOOK_ON_TAPE);
		assertEditorNotDirty(EMF_TREE_EDITOR);
		editor.save();
	}

	@Test
	public void canAccessCustomContextMenuOfLibrary() throws Exception {
		SWTBotTreeItem libraryNode = getLibraryNode(openEditorAndGetTreeRoot(
				EMF_CUSTOM_MENU_LIBRARY_EDITOR, MY_EXTLIBRARY, MY_EXT_LIBRARY_PLATFORM_URI));
		SWTBotTreeItem writerNode = getWriterNode(libraryNode);
		clickOnContextMenu(writerNode, CUSTOM_NEW_BOOK);
		// check that the new item was created
		libraryNode.expand().getNode(CUSTOM_NEW_BOOK_TITLE);
		SWTBotEditor editor = assertEditorDirty(EMF_CUSTOM_MENU_LIBRARY_EDITOR);
		undo("Do Command");
		assertEditorNotDirty(EMF_CUSTOM_MENU_LIBRARY_EDITOR);
		editor.save();
	}

	@Test
	public void changingSelectionUpdatesContextMenu() throws Exception {
		SWTBotTreeItem libraryNode = getLibraryNode(openEditorAndGetTreeRoot(
				EMF_TREE_EDITOR, MY_EXTLIBRARY, MY_EXT_LIBRARY_PLATFORM_URI));
		clickOnContextMenu(libraryNode, NEW_CHILD, BOOK_ON_TAPE);
		// check that the new item was created
		libraryNode.expand().getNode(BOOK_ON_TAPE);
		// change the selection to the writer node
		libraryNode.expand().getNode(WRITER_LABEL).select();
		// change the selection back to the created book node
		SWTBotTreeItem bookOnTapeNode = libraryNode.expand().getNode(BOOK_ON_TAPE).select();
		clickOnContextMenu(bookOnTapeNode, ACTION_DELETE);
		// check that we did not remove the writer node
		libraryNode.expand().getNode(WRITER_LABEL).select();
		SWTBotEditor editor = assertEditorDirty(EMF_TREE_EDITOR);
		editor.save();
	}

	@Test
	public void canOpenPropertyViewWithDoubleClick() throws Exception {
		// double click on Library node on the tree of the editor and outline
		// view should open the property view
		getLibraryNode(
				openEditorAndGetTreeRoot(EMF_TREE_EDITOR, MY_EXTLIBRARY,
						MY_EXT_LIBRARY_PLATFORM_URI)).doubleClick();
		assertPropertyViewIsOpenedAndCloseIt();
		getLibraryNode(getRootOfOutlineViewTree()).doubleClick();
		assertPropertyViewIsOpenedAndCloseIt();
	}

}
