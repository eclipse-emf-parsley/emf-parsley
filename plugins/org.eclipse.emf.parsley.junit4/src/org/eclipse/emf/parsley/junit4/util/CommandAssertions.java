/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.util;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStack;

/**
 * Assertions about EMF command history and results.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class CommandAssertions {

	private CommandAssertions() {
	}

	/**
	 * Checks the undo entry on the thread that owns the command stack.
	 *
	 * @param <C> the expected command type
	 * @param stack the command stack to inspect
	 * @param type the expected command class
	 * @return the current undo command
	 * @throws AssertionError if the undo command is absent or has another type
	 */
	public static <C extends Command> C assertAndGetUndoCommand(CommandStack stack, Class<C> type) {
		return assertAndGetCommand(stack.getUndoCommand(), type, "undo");
	}

	/**
	 * Checks the redo entry on the thread that owns the command stack.
	 *
	 * @param <C> the expected command type
	 * @param stack the command stack to inspect
	 * @param type the expected command class
	 * @return the current redo command
	 * @throws AssertionError if the redo command is absent or has another type
	 */
	public static <C extends Command> C assertAndGetRedoCommand(CommandStack stack, Class<C> type) {
		return assertAndGetCommand(stack.getRedoCommand(), type, "redo");
	}

	private static <C extends Command> C assertAndGetCommand(Command command, Class<C> type, String direction) {
		assertTrue("Expected " + direction + " command of type " + type.getSimpleName() + " but was " + command,
				type.isInstance(command));
		return type.cast(command);
	}

	/**
	 * Checks the result of an executed command on the thread that owns it.
	 *
	 * @param <T> the expected result type
	 * @param command the executed command
	 * @param type the expected result class
	 * @return the sole result assignable to the expected type
	 * @throws AssertionError if zero or multiple results match
	 */
	public static <T> T assertAndGetSingleCommandResult(Command command, Class<T> type) {
		var matching = command.getResult().stream().filter(type::isInstance).map(type::cast).toList();
		assertEquals("Expected one " + type.getSimpleName() + " result from " + command, 1, matching.size());
		return matching.getFirst();
	}
}
