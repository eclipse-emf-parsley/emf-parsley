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

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__NAME;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.PERSON__FIRST_NAME;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementText;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.util.List;

import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.tests.views.library.TestSaveableResourceTreeFormView;
import org.eclipse.emf.parsley.views.AbstractSaveableTreeFormView;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Specifies the saveable tree-form view: the detail form follows the master
 * tree, its edits are commands of the view's editing domain that refresh the
 * master and are undone through the active view, and the resource contents
 * can be reapplied to the master.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeFormViewWorkbenchTest extends AbstractSaveableViewerViewContractTest<TreeViewer> {

	private static final String ORIGINAL_NAME = "My Library";
	private static final String EDITED_NAME = "Edited name";

	public EmfParsleySaveableTreeFormViewWorkbenchTest() {
		super(TREE_FORM_ID, TestSaveableResourceTreeFormView.class, TreeViewer.class);
	}

	@Test
	public void bindsContributedDetailFormToMasterSelection() {
		var writer = library.getWriters().getFirst();

		select(viewer, writer);

		var detail = detailForm(view, FormDetailComposite.class);
		assertAndGetUniqueDescendant(detail, Label.class, label -> "Last name".equals(label.getText()),
				"contributed lastName caption");
		assertEquals("Lorenzo", assertAndGetBoundControl(detail, Text.class, writer, PERSON__FIRST_NAME).getText());
	}

	@Test
	public void executesDetailEditAsCommandOfTheView() {
		select(viewer, library);
		var name = nameControl();

		withDirtyNotifications(view, notifications -> {
			name.setText(EDITED_NAME);

			var edit = assertAndGetUndoCommand(stack, SetCommand.class);
			assertSame(library, edit.getOwner());
			assertEquals(EDITED_NAME, library.getName());
			awaitDirtyNotifications(view, notifications, List.of(true));
		});
	}

	@Test
	public void refreshesMasterLabelAfterDetailEdit() {
		select(viewer, library);

		nameControl().setText(EDITED_NAME);

		awaitElementText(viewer, library, "Library " + EDITED_NAME);
	}

	@Test
	public void routedUndoRestoresDetailAndMaster() {
		select(viewer, library);
		var name = nameControl();
		name.setText(EDITED_NAME);
		var edit = assertAndGetUndoCommand(stack, SetCommand.class);
		awaitElementText(viewer, library, "Library " + EDITED_NAME);

		undo();

		assertSame(edit, stack.getRedoCommand());
		assertEquals(ORIGINAL_NAME, library.getName());
		assertEquals(ORIGINAL_NAME, name.getText());
		awaitElementText(viewer, library, "Library " + ORIGINAL_NAME);
	}

	@Test
	public void forceReloadResourceRestoresMasterContents() {
		var resource = library.eResource();
		viewer.setInput(null);
		assertEquals(0, viewer.getTree().getItemCount());

		((AbstractSaveableTreeFormView) view).forceReloadResource();

		assertSame(resource, viewer.getInput());
		assertEquals("Library " + ORIGINAL_NAME, assertAndGetUniqueItemByData(viewer.getTree().getItems(), library).getText());
	}

	private Text nameControl() {
		return assertAndGetBoundControl(detailForm(view, FormDetailComposite.class), Text.class, library, LIBRARY__NAME);
	}
}
