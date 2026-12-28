/*******************************************************************************
 * Copyright (c) 2016, 2026 RCP Vision (http://www.rcp-vision.com) and others.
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
package org.eclipse.emf.parsley.tests.swtbot.examples;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.examples.mail.Account;
import org.eclipse.emf.parsley.examples.mail.MailPackage;
import org.eclipse.emf.parsley.examples.mail.accountsview.views.AccountsView;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.forms.finder.SWTFormsBot;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.results.BoolResult;
import org.eclipse.swtbot.swt.finder.results.Result;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.junit.BeforeClass;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.junit.runner.RunWith;

/**
 * @author Lorenzo Bettini
 * 
 */
@RunWith(SWTBotJunit4ClassRunner.class)
public class EmfParsleyMailExampleTest {

	protected static SWTWorkbenchBot bot;

	@Rule
	public final TemporaryFolder folder = new TemporaryFolder();

	@BeforeClass
	public static void beforeClass() throws Exception {
		bot = new SWTWorkbenchBot();
	}

	@Test
	public void testExampleMail() {
		// in a CI (with xvfb-run or xvnc), it's crucial to
		// activate the shell and set the focus
		// otherwise the tree or table cannot be found
		SWTBotShell activeShell = bot.shell().activate();
		activeShell.setFocus();
		System.out.println("### Active shell: " + activeShell);
		System.out.println("*** expanding mail tree...");
		bot.tree().getTreeItem("lorenzo@foobar").expand().getNode("Inbox").select();
		bot.table().select(0);
		SWTFormsBot formbot = new SWTFormsBot(bot.viewByTitle("Mail Message View").getWidget());
		formbot.label("From");
	}

	@Test
	public void testAccountsViewAutosavesFromItsCommandCallback() throws Exception {
		var output = new File(folder.getRoot(), "accounts.mail");
		var edit = prepareAccountEdit(output);
		try {
			UIThreadRunnable.syncExec(() -> edit.stack().execute(edit.command()));

			awaitAutosave(edit, output);
			var reloaded = edit.factory().createResource(URI.createFileURI(output.toString()));
			reloaded.load(null);
			assertEquals("Edited mail account", ((Account) reloaded.getContents().getFirst()).getName());
		} finally {
			restoreAccounts(edit);
		}
	}

	private static AccountsEdit prepareAccountEdit(File output) {
		var reference = bot.viewByTitle("Mail Accounts View").getViewReference();
		return UIThreadRunnable.syncExec((Result<AccountsEdit>) () -> {
			var view = (AccountsView) reference.getView(false);
			var resource = (Resource) view.getViewer().getInput();
			var domain = view.getEditingDomain();
			var stack = (BasicCommandStack) domain.getCommandStack();
			assertFalse(stack.isSaveNeeded());
			assertEquals(List.of(resource), domain.getResourceSet().getResources());
			var account = (Account) resource.getContents().getFirst();
			var command = SetCommand.create(domain, account, MailPackage.Literals.ACCOUNT__NAME, "Edited mail account");
			assertTrue(command.canExecute());
			var uriMap = domain.getResourceSet().getURIConverter().getURIMap();
			var previous = uriMap.put(resource.getURI(), URI.createFileURI(output.toString()));
			var factory = domain.getResourceSet().getResourceFactoryRegistry().getFactory(resource.getURI());
			return new AccountsEdit(view, stack, command, factory, uriMap, resource.getURI(), previous);
		});
	}

	private static void awaitAutosave(AccountsEdit edit, File output) {
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() {
				return output.isFile() && UIThreadRunnable.syncExec((BoolResult) () -> !edit.view().isDirty());
			}

			@Override
			public String getFailureMessage() {
				return "The Accounts view did not autosave the edit to " + output;
			}
		});
	}

	private static void restoreAccounts(AccountsEdit edit) throws Exception {
		var restored = new CompletableFuture<Void>();
		UIThreadRunnable.syncExec(() -> {
			try {
				assertSame(edit.command(), edit.stack().getUndoCommand());
				edit.stack().undo();
			} finally {
				var display = Display.getCurrent();
				display.asyncExec(() -> display.asyncExec(() -> {
					if (edit.previous() == null) {
						edit.uriMap().remove(edit.uri());
					} else {
						edit.uriMap().put(edit.uri(), edit.previous());
					}
					restored.complete(null);
				}));
			}
		});
		restored.get(5, TimeUnit.SECONDS);
	}

	private record AccountsEdit(AccountsView view, BasicCommandStack stack, Command command,
			Resource.Factory factory, Map<URI, URI> uriMap, URI uri, URI previous) {
	}
}
