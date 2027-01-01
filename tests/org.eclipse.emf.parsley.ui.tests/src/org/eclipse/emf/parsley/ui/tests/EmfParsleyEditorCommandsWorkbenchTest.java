/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitElementNotDisplayed;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitSingleSelection;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.edit.command.CreateChildCommand;
import org.eclipse.emf.edit.command.DeleteCommand;
import org.eclipse.emf.parsley.examples.library.BookOnTape;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises the popup of the contributed tree editor and the routing of its
 * commands through the editor's own editing domain.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleyEditorCommandsWorkbenchTest extends AbstractLibraryWorkbenchTest {

	private LibraryEditorFixture source;

	@Before
	public void openContributedEditor() throws CoreException {
		source = openLibraryEditorFixture();
	}

	@Test
	public void offersStandardEditingActionsInPopup() {
		select(source.tree(), source.library());

		assertStandardEditingPopupActions(source.tree().getControl());
	}

	@Test
	public void createsChildThroughPopupAndSelectsIt() {
		select(source.tree(), source.library());

		runContextMenuAction(source.tree(), "New Child", "Book On Tape");

		var tape = assertAndGetSingleCommandResult(assertAndGetUndoCommand(source.commandStack(), CreateChildCommand.class),
				BookOnTape.class);
		assertSame(source.library(), tape.eContainer());
		assertTrue(source.editor().isDirty());
		awaitSingleSelection(source.tree(), tape);
		assertPartSelection(source.editor(), source.tree(), tape);
	}

	@Test
	public void deletesOnlyCurrentSelectionThroughPopup() {
		var writer = source.library().getWriters().getFirst();
		var borrower = source.library().getBorrowers().getFirst();
		select(source.tree(), writer);
		select(source.tree(), borrower);

		runContextMenuAction(source.tree(), "Delete");

		assertAndGetUndoCommand(source.commandStack(), DeleteCommand.class);
		assertEquals(List.of(), source.library().getBorrowers());
		assertEquals(List.of(writer), source.library().getWriters());
		awaitElementNotDisplayed(source.tree(), borrower);
	}

	@Test
	public void undoesPopupCommandThroughWorkbenchUndo() {
		select(source.tree(), source.library());
		runContextMenuAction(source.tree(), "New Child", "Book On Tape");
		var tape = assertAndGetSingleCommandResult(source.commandStack().getUndoCommand(), BookOnTape.class);

		undo();

		assertFalse(source.library().getStock().contains(tape));
		assertFalse(source.editor().isDirty());
	}
}
