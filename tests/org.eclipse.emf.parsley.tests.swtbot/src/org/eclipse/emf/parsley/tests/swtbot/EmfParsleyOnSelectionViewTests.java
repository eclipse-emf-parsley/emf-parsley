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
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lorenzo Bettini
 * 
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EmfParsleyOnSelectionViewTests extends EmfParsleySWTBotAbstractTests {

	@Test
	public void testOnSelectionLibraryTreeView() throws Exception {
		SWTBotView selectionView = openTestView(LIBRARY_ON_SELECTION_TREE_VIEW_WITH_RESOURCE_URI);
		// Expand the bundled model before the editor selection replaces it.
		getWriterNode(getLibraryNode(selectionView.bot().tree().getTreeItem(HARDCODED_LIBRARY_PLATFORM_URI)));
		// select on the editor's tree
		SWTBotTreeItem rootOfEditorTree = openEditorAndGetTreeRoot();
		// we select the library in the editor...
		getLibraryNode(rootOfEditorTree).select();
		// and the selection view should show its children (so we must find the
		// writer)
		createNewSiblingAndSelectCreatedInTree(LIBRARY_ON_SELECTION_TREE_VIEW_WITH_RESOURCE_URI, WRITER_LABEL,
				BOOK_ON_TAPE);
		assertOriginalEditorIsNotified();
		selectionView.close();
	}

	@Test
	public void testOnSelectionLibraryTreeViewOnXtextFile() throws Exception {
		SWTBotView selectionView = openTestView(LIBRARY_ON_SELECTION_TREE_VIEW_WITH_RESOURCE_URI);
		// select on the editor's tree
		SWTBotTreeItem rootOfEditorTree = openEditorAndGetTreeRoot(EMF_TREE_EDITOR_XTEXT, MY_PARSLEY,
				MY_PARSLEY_PLATFORM_URI);
		var modelNode = getParsleyModelNode(rootOfEditorTree);
		getParsleyModuleNode(modelNode);
		modelNode.select();

		// and the selection view should show its children (the Xtext Parsley
		// module)
		getRootOfTreeFromView(LIBRARY_ON_SELECTION_TREE_VIEW_WITH_RESOURCE_URI).getTreeItem(PARSLEY_MODULE_LABEL);
		selectionView.close();
	}

	protected SWTBotTreeItem openEditorAndGetTreeRoot()
			throws CoreException, InvocationTargetException, InterruptedException, IOException {
		return openEditorAndGetTreeRoot(EMF_TREE_EDITOR, MY_EXTLIBRARY,
				MY_EXT_LIBRARY_PLATFORM_URI);
	}

	protected void assertOriginalEditorIsNotified() {
		// the original editor is dirty because it's notified through the
		// editing domain of the on selection view's context menu
		assertEditorDirtySaveEditorAndAssertNotDirty(EMF_TREE_EDITOR);
	}
}
