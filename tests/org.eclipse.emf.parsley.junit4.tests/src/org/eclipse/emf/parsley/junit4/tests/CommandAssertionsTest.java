/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetRedoCommand;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetSingleCommandResult;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;

import java.util.Collection;
import java.util.List;

import org.eclipse.emf.common.command.AbstractCommand;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.CompoundCommand;
import org.junit.Test;

/**
 * Checks command assertions with an EMF command stack.
 *
 * @author Lorenzo Bettini
 */
public class CommandAssertionsTest {

	@Test
	public void requiresTheCurrentUndoEntryToHaveTheExpectedType() {
		var stack = new BasicCommandStack();
		assertThrows(AssertionError.class, () -> assertAndGetUndoCommand(stack, ResultCommand.class));
		var command = new ResultCommand(List.of());
		stack.execute(command);
		assertSame(command, assertAndGetUndoCommand(stack, ResultCommand.class));
		assertThrows(AssertionError.class, () -> assertAndGetUndoCommand(stack, CompoundCommand.class));
	}

	@Test
	public void requiresTheCurrentRedoEntryToHaveTheExpectedType() {
		var stack = new BasicCommandStack();
		var command = new ResultCommand(List.of());
		stack.execute(command);
		assertThrows(AssertionError.class, () -> assertAndGetRedoCommand(stack, ResultCommand.class));
		stack.undo();
		assertSame(command, assertAndGetRedoCommand(stack, ResultCommand.class));
		assertThrows(AssertionError.class, () -> assertAndGetRedoCommand(stack, CompoundCommand.class));
	}

	@Test
	public void requiresExactlyOneResultOfTheExpectedType() {
		var expected = new StringBuilder("result");
		var command = new ResultCommand(List.of("other result", expected));
		new BasicCommandStack().execute(command);
		assertSame(expected, assertAndGetSingleCommandResult(command, StringBuilder.class));
		assertThrows(AssertionError.class, () -> assertAndGetSingleCommandResult(command, Integer.class));
		assertThrows(AssertionError.class, () -> assertAndGetSingleCommandResult(command, CharSequence.class));
	}

	private static final class ResultCommand extends AbstractCommand {
		private final Collection<?> result;

		ResultCommand(Collection<?> result) {
			this.result = result;
		}

		@Override
		protected boolean prepare() {
			return true;
		}

		@Override
		public void execute() {
			// The stack records this fixture command without modifying a model.
		}

		@Override
		public void undo() {
			// The stack moves the command to the redo entry without any model changes to revert.
		}

		@Override
		public void redo() {
			// The stack can replay the command without any model changes to reapply.
		}

		@Override
		public Collection<?> getResult() {
			return result;
		}
	}
}
