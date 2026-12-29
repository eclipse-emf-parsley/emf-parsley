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

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lorenzo Bettini
 * 
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EmfParsleySaveableViewTests extends EmfParsleySWTBotAbstractTests {

	boolean treeFormViewOpened = false;

	boolean tableFormViewOpened = false;

	boolean treeViewOpened = false;

	@Before
	public void runBefore() {
		treeFormViewOpened = false;
		treeViewOpened = false;
		tableFormViewOpened = false;
	}

	@Override
	@After
	public void runAfterEveryTest() throws Exception {
		if (treeFormViewOpened)
			closeView(TEST_SAVEABLE_TREE_FORM_VIEW);
		if (tableFormViewOpened)
			closeView(TEST_SAVEABLE_TABLE_FORM_VIEW);
		if (treeViewOpened)
			closeView(TEST_SAVEABLE_TREE_VIEW);
		super.runAfterEveryTest();
	}

	@Test
	public void doubleClickOpensDialogOnSaveableTreeFormView() throws Exception {
		SWTBotTreeItem libraryNode = prepareSaveableTreeFormViewAndGetLibraryNode();
		checkDoubleClickDialog(libraryNode, TEST_SAVEABLE_TREE_FORM_VIEW);
	}

	@Test
	public void doubleClickOpensDialogOnSaveableTableFormView() throws Exception {
		SWTBotTable table = prepareSaveableTableFormView();
		checkDoubleClickDialog(table, TEST_SAVEABLE_TABLE_FORM_VIEW);
	}

	@Test
	public void undoRedoDeleteActionUpdatesDirtyStateCorrectly() throws Exception {
		// https://bugs.eclipse.org/bugs/show_bug.cgi?id=479700
		SWTBotTreeItem libraryNode = prepareSaveableTreeViewAndGetLibraryNode();
		clickOnContextMenu(getWriterNode(libraryNode), ACTION_DELETE);
		assertSaveableViewIsDirty(true, TEST_SAVEABLE_TREE_VIEW);
		undo(ACTION_DELETE);
		// make sure the writer is back
		getWriterNode(libraryNode);
		// undo must have reset the dirty state to false
		assertSaveableViewIsDirty(false, TEST_SAVEABLE_TREE_VIEW);
		redo(ACTION_DELETE);
		// redo must have set the dirty state to true
		assertSaveableViewIsDirty(true, TEST_SAVEABLE_TREE_VIEW);
		saveViewAndAssertNotDirty(TEST_SAVEABLE_TREE_VIEW);
	}

	protected void checkDoubleClickDialog(SWTBotTreeItem libraryNode, String viewName) {
		libraryNode.doubleClick();
		bot.shell(LIBRARY_LABEL);
		assertDialogControlsOfCustomLibraryNode(true);
		modifyText(LIBRARY_NAME);
		bot.button("OK").click();
		assertDirtyThenSaveAndAssertNotDirty(viewName);
	}

	protected void checkDoubleClickDialog(SWTBotTable table, String viewName) {
		table.doubleClick(0, 0);
		bot.shell(BOOK_LABEL_CUSTOM);
		modifyText(BOOK_TITLE);
		bot.button("OK").click();
		assertDirtyThenSaveAndAssertNotDirty(viewName);
	}

	protected SWTBotTreeItem prepareSaveableTreeFormViewAndGetLibraryNode()
			throws CoreException, InvocationTargetException, InterruptedException, IOException {
		createProjectAndTestFiles();
		openTestView(TEST_SAVEABLE_TREE_FORM_VIEW);
		treeFormViewOpened = true;
		SWTBotTreeItem libraryNode = getRootOfTreeFromView(TEST_SAVEABLE_TREE_FORM_VIEW).getTreeItem(LIBRARY_LABEL);
		return libraryNode;
	}

	protected SWTBotTable prepareSaveableTableFormView()
			throws CoreException, InvocationTargetException, InterruptedException, IOException {
		createProjectAndTestFiles();
		SWTBotTable table = tableFromView(TEST_SAVEABLE_TABLE_FORM_VIEW);
		tableFormViewOpened = true;
		return table;
	}

	protected SWTBotTreeItem prepareSaveableTreeViewAndGetLibraryNode()
			throws CoreException, InvocationTargetException, InterruptedException, IOException {
		createProjectAndTestFiles();
		openTestView(TEST_SAVEABLE_TREE_VIEW);
		treeViewOpened = true;
		SWTBotTreeItem libraryNode = getRootOfTreeFromView(TEST_SAVEABLE_TREE_VIEW).getTreeItem(LIBRARY_LABEL);
		return libraryNode;
	}
}
