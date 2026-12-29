/*******************************************************************************
 * Copyright (c) 2015, 2026 RCP Vision (http://www.rcp-vision.com) and others.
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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.keyboard.KeyboardFactory;
import org.eclipse.swtbot.swt.finder.keyboard.Keystrokes;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * Exercises keyboard cancellation and focus-driven commits in the editable table.
 *
 * @author Lorenzo Bettini
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EmfParsleyEditableTableTests extends EmfParsleySWTBotAbstractTests {

	private static final int ROW = 0;
	private static final int STRING_FEATURE = 5;
	private static final int STRING_DATATYPE_FEATURE = 6;

	private SWTBotTable table;

	@Before
	public void setupProject() {
		createMyTestProject();
		table = tableFromView(TEST_MODEL_EDITABLE_TABLE_VIEW);
	}

	@After
	public void closeView() {
		closeView(TEST_MODEL_EDITABLE_TABLE_VIEW);
	}

	@Test
	public void cancelsWithEscapeAndCommitsOnFocusTransfer() {
		table.click(ROW, STRING_FEATURE);
		var text = bot.text("");
		assertCellEditorHasFocus(text);
		text.setText("discard this edit");
		KeyboardFactory.getAWTKeyboard().pressShortcut(Keystrokes.ESC);
		awaitCellEditorToClose(text);
		assertEquals("", table.cell(ROW, STRING_FEATURE));
		assertSaveableViewIsDirty(false, TEST_MODEL_EDITABLE_TABLE_VIEW);

		table.click(ROW, STRING_FEATURE);
		text = bot.text("");
		assertCellEditorHasFocus(text);
		text.setText("keep this edit");
		assertEquals("", table.cell(ROW, STRING_FEATURE));
		table.click(ROW, STRING_DATATYPE_FEATURE);
		awaitCellEditorToClose(text);
		assertCellEditorHasFocus(bot.text(""));
		assertEquals("keep this edit", table.cell(ROW, STRING_FEATURE));
		assertDirtyThenSaveAndAssertNotDirty(TEST_MODEL_EDITABLE_TABLE_VIEW);
	}

	private void assertCellEditorHasFocus(SWTBotText text) {
		assertTrue("Expected focus in the table cell editor", UIThreadRunnable.syncExec(
				() -> text.widget.getParent() == table.widget && text.widget.isFocusControl()));
	}

	private void awaitCellEditorToClose(SWTBotText text) {
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() {
				return UIThreadRunnable.syncExec(() -> text.widget.isDisposed() || !text.widget.isVisible());
			}

			@Override
			public String getFailureMessage() {
				return "The original cell editor is still visible";
			}
		});
	}
}
