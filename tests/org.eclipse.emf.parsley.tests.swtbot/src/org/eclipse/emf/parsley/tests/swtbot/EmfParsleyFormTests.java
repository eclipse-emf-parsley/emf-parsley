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

import static org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable.syncExec;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.widgetOfType;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.log4j.Level;
import org.apache.log4j.Logger;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swtbot.eclipse.finder.exceptions.QuickFixNotFoundException;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.forms.finder.SWTFormsBot;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.matchers.AbstractMatcher;
import org.eclipse.swtbot.swt.finder.results.Result;
import org.eclipse.swtbot.swt.finder.results.VoidResult;
import org.eclipse.swtbot.swt.finder.results.WidgetResult;
import org.eclipse.swtbot.swt.finder.utils.MessageFormat;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.waits.WaitForObjectCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTable;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotText;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.hamcrest.Description;
import org.hamcrest.Matcher;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lorenzo Bettini
 * 
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EmfParsleyFormTests extends EmfParsleySWTBotAbstractTests {

	protected final Logger log = Logger.getLogger(getClass());

//	@Rule
//	public Flaky.Rule testRule = new Flaky.Rule();

	private Level origLevel;

	@Before
	public void setLogLevel() {
		origLevel = log.getLevel();
		log.setLevel(Level.DEBUG);
	}

	@After
	public void resetLogLevel() {
		log.setLevel(origLevel);
	}

	@Test
	public void testContentAssistInFormAndSelect() throws Exception {
		SWTFormsBot formbot = setupFormForContentAssistTest();
		SWTBotText text = formbot.textWithLabel(STRING_FEATURE_LABEL);
		// select the content assist proposal
		selectContentAssistProposal(text, "Second Proposal");
		// and check that the text has changed
		formbot.text("Second Proposal");
		getEditor(EMF_TREE_EDITOR).saveAndClose();
	}

	private SWTFormsBot setupFormForContentAssistTest() throws CoreException,
			InvocationTargetException, InterruptedException, IOException {
		SWTBotView detailView = openTestView(CUSTOM_PROPOSALS_FORM_VIEW);
		// select on the editor's tree
		SWTBotTreeItem rootOfEditorTree = openEditorAndGetTreeRoot(EMF_TREE_EDITOR,
				TEST_CONTAINER, TEST_CONTAINER_PLATFORM_URI);
		getClassForControlsNode(rootOfEditorTree).select();
		SWTFormsBot formbot = formBotFromView(detailView);
		return formbot;
	}

	public void selectContentAssistProposal(SWTBotText text, String proposalText) {
		WaitForObjectCondition<SWTBotTable> autoCompleteTable = autoCompleteAppears(text, tableWithRows());
		waitUntil(autoCompleteTable);
		selectProposal(autoCompleteTable.get(0), proposalText);
	}

	private WaitForObjectCondition<SWTBotTable> autoCompleteAppears(final SWTBotText text, Matcher<SWTBotTable> tableMatcher) {
		return new WaitForObjectCondition<SWTBotTable>(tableMatcher) {
			@Override
			protected List<SWTBotTable> findMatches() {
				try {
					pressContentAssistShortcut(text);
					SWTBotTable autoCompleteTable = getProposalTable(text);
					if (matcher.matches(autoCompleteTable)) {
						log.debug("matched table, returning");
						return Arrays.asList(autoCompleteTable);
					}
				} catch (Throwable e) {
					makeProposalsDisappear(text);
				}
				return null;
			}
			
			@Override
			public String getFailureMessage() {
				return "Could not find auto complete proposal using matcher " + matcher;
			}
			
		};
	}

	private void pressContentAssistShortcut(final SWTBotText text) {
		// SWTBot's pressShortcut uses AWT Robot, so macOS can intercept Ctrl+Space
		// as its global input-source shortcut before the SWT control receives it.
		// Send the equivalent SWT.KeyDown event directly to the text widget.
		// This still exercises the real ContentProposalAdapter, popup, proposals,
		// and selection behavior, without involving global OS shortcuts.
		UIThreadRunnable.syncExec(() -> {
			Event event = new Event();
			event.widget = text.widget;
			event.stateMask = SWT.CTRL;
			event.keyCode = ' ';
			event.character = ' ';
			event.doit = true;
			text.widget.notifyListeners(SWT.KeyDown, event);
		});
	}

	private SWTBotTable getProposalTable(SWTBotText text) {
		log.debug("Finding table containing proposals.");
		try {
			Table table = bot.widget(widgetOfType(Table.class), activatePopupShell(text).widget);
			SWTBotTable swtBotTable = new SWTBotTable(table);
			log.debug(MessageFormat.format("Found table containing proposals -- {0}", getRows(swtBotTable)));
			return swtBotTable;
		} catch (Exception e) {
			throw new QuickFixNotFoundException("Quickfix options not found. Giving up.", e); //$NON-NLS-1$
		}
	}

	private Matcher<SWTBotTable> tableWithRows() {
		return new AbstractMatcher<SWTBotTable>() {

			@Override
			protected boolean doMatch(Object item) {
				List<String> rows = getRows((SWTBotTable) item);
				return !rows.isEmpty();
			}

			@Override
			public void describeTo(Description description) {
				description.appendText("table with rows");
			}
		};
	}

	private SWTBotShell activatePopupShell(final SWTBotText text) {
		log.debug("Activating quickfix shell."); //$NON-NLS-1$
		try {
			Shell mainWindow = syncExec(new WidgetResult<Shell>() {
				@Override
				public Shell run() {
					return text.widget.getShell();
				}
			});

			final List<Shell> shells = bot.shells("", mainWindow);
			log.debug(MessageFormat.format("Obtained shells: {0}", 
					syncExec(new Result<String>() {
						@Override
						public String run() {
							return shells.toString();
						}
					}))); //$NON-NLS-1$
			Shell widgetShell = syncExec(new WidgetResult<Shell>() {
				@Override
				public Shell run() {
					for(int j=0; j<shells.size(); j++) {
						Shell s = shells.get(j);
						Control[] children = s.getChildren();
						for (int i = 0; i < children.length; i++) {
							//Select shell which has content assist table
							log.debug(MessageFormat.format("Examining shell: {0}", 
									children[i].getClass().getName()));
							if(children[i] instanceof Composite) {
								log.debug("Found Composite");
								return s;
							}
						}
					}
					return shells.get(0);
				}
			});
			SWTBotShell shell = new SWTBotShell(widgetShell);
			shell.activate();
			log.debug("Activated quickfix shell."); //$NON-NLS-1$
			return shell;
		} catch (Exception e) {
			throw new QuickFixNotFoundException("Quickfix popup not found. Giving up.", e); //$NON-NLS-1$
		}
	}

	private List<String> getRows(SWTBotTable table) {
		int rowCount = table.rowCount();
		List<String> result = new ArrayList<String>();
		for (int i = 0; i < rowCount; i++)
			result.add(table.cell(i, 0));
		return result;
	}

	private void selectProposal(SWTBotTable proposalTable, String proposalText) {
		log.debug(MessageFormat.format("Trying to select proposal {0}", proposalText)); //$NON-NLS-1$
		if (proposalTable.containsItem(proposalText)) {
			selectProposal(proposalTable, proposalTable.indexOf(proposalText));
			return;
		}
		throw new QuickFixNotFoundException("Quickfix options not found. Giving up."); //$NON-NLS-1$
	}
	
	private void selectProposal(final SWTBotTable proposalTable, final int proposalIndex) {
		log.debug(MessageFormat.format("Trying to select proposal with index {0}", proposalIndex)); //$NON-NLS-1$
		UIThreadRunnable.syncExec(new VoidResult() {
			@Override
			public void run() {
				Table table = proposalTable.widget;
				log.debug(MessageFormat.format("Selecting row [{0}] {1} in {2}", proposalIndex, table.getItem(proposalIndex).getText(), //$NON-NLS-1$
						table));
				table.setSelection(proposalIndex);
				Event event = new Event();
				event.type = SWT.Selection;
				event.widget = table;
				event.item = table.getItem(proposalIndex);
				table.notifyListeners(SWT.Selection, event);
				table.notifyListeners(SWT.DefaultSelection, event);
			}
		});
	}
	
	private void makeProposalsDisappear(SWTBotText text) {
		// clear away all content assists for next retry.
		log.debug("Making proposals disappear.");
		text.setFocus();
	}

	private void waitUntil(WaitForObjectCondition<SWTBotTable> table) {
		bot.waitUntil(table, SWTBotPreferences.TIMEOUT);
	}
}
