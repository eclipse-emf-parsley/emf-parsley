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
 * Francesco Guidieri - Initial contribution and API
 * Lorenzo Bettini - use SWTBotJunit4ClassRunner to generate screenshots
 *                   in case of failures
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.swtbot.cdo;

import static org.eclipse.swtbot.swt.finder.waits.Conditions.shellCloses;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.cdo.eresource.CDOResource;
import org.eclipse.emf.cdo.net4j.CDONet4jSessionConfiguration;
import org.eclipse.emf.cdo.net4j.CDONet4jUtil;
import org.eclipse.emf.cdo.session.CDOSession;
import org.eclipse.emf.cdo.transaction.CDOTransaction;
import org.eclipse.emf.cdo.view.CDOView;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.provider.ReflectiveItemProviderAdapterFactory;
import org.eclipse.emf.parsley.cdo.CDOResourceSaveStrategy;
import org.eclipse.emf.parsley.edit.domain.InjectableAdapterFactoryEditingDomain;
import org.eclipse.emf.parsley.examples.cdo.server.CDOServer;
import org.eclipse.net4j.connector.IConnector;
import org.eclipse.net4j.util.container.IManagedContainer;
import org.eclipse.net4j.util.security.PasswordCredentialsProvider;
import org.eclipse.net4j.util.transaction.TransactionException;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.TreeItem;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.eclipse.swtbot.swt.finder.results.ListResult;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotShell;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IViewReference;
import org.eclipse.ui.PlatformUI;
import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;
import org.junit.runner.RunWith;

import library.Library;
import library.LibraryFactory;
import library.LibraryPackage;

@RunWith(SWTBotJunit4ClassRunner.class)
public class EmfParsleyCdoSWTBotTests {

	private static final String TEST_CDO_FORM_VIEW = "Test CDO form view";
	private static int SLOWDOWN = 1000;

	private static final String PORT = "2037";
	private static final String SERVER = "localhost";
	private static final String REPOSITORY = "demo";
	private static final String USER = "user";
	private static final String PASSWORD = "password";

	private static final String EMF_PARSLEY_CATEGORY = "EMF Parsley";

	public static String OPEN_DIALOG_SUBMIT = "OK";

	private static SWTWorkbenchBot bot;

	@BeforeClass
	public static void prepare() throws Exception {
		startCDOServer();
		bot = new SWTWorkbenchBot();
		SWTBotPreferences.KEYBOARD_LAYOUT = "EN_US";
		closeWelcomePage();
		if (isOxygen()) {
			// they changed "OK" to "Open" in Oxygen
			OPEN_DIALOG_SUBMIT = "Open";
		}
		openTestView(TEST_CDO_FORM_VIEW);
	}

	@AfterClass
	public static void closeView() {
		getLibraryView(TEST_CDO_FORM_VIEW).close();
	}

	protected static boolean isOxygen() {
		// org.eclipse.ui has minor number 109 for Oxygen
		return getOrgEclipseUiMinorVersion() >= 109;
	}

	protected static int getOrgEclipseUiMinorVersion() {
		String version = Platform.getBundle(PlatformUI.PLUGIN_ID).getHeaders()
				.get("Bundle-Version");

		Pattern versionPattern = Pattern.compile("\\d+\\.(\\d+)\\..*");
		Matcher m = versionPattern.matcher(version);
		if (m.matches()) {
			return Integer.parseInt(m.group(1));
		} else {
			throw new RuntimeException("Can't parse version " + version);
		}
	}

	@Test
	public void testExploreLibraryTree() {
		SWTBotView botView = getLibraryView(TEST_CDO_FORM_VIEW);
		SWTBotTreeItem libraryNode = getLibraryNode(botView);
		Assert.assertNotNull(libraryNode);
	}

	@Test
	public void testSelectAuthor() {
		SWTBotView botView = getLibraryView(TEST_CDO_FORM_VIEW);
		SWTBotTreeItem libraryNode = getLibraryNode(botView);
		SWTBotTreeItem authorNode = libraryNode.getNode("Author Ed Merks");
		Assert.assertNotNull(authorNode);
	}

	@Test
	public void testDetailFormForSelectedAuthor() {
		SWTBotView botView = getLibraryView(TEST_CDO_FORM_VIEW);
		SWTBotTreeItem libraryNode = getLibraryNode(botView);
		libraryNode.select("Author Ed Merks");
		Assert.assertEquals(botView.bot().textWithLabel("Name").getText(), "Ed Merks");
	}

	@Test
	public void testDirtyForSelectedBook() {
		SWTBotView botView = getLibraryView(TEST_CDO_FORM_VIEW);
		SWTBotTreeItem libraryNode = getLibraryNode(botView);
		libraryNode.select("Book Domain Specific Languages");
		botView.bot().textWithLabel("Title").setText("My Tyltle");
		someSleep();
		assertLibraryViewDirty(TEST_CDO_FORM_VIEW, true);
		forceSaveView(botView);
		assertLibraryViewDirty(TEST_CDO_FORM_VIEW, false);
	}

	@Test
	public void testSavesEachRequiredTransactionOnceAndRetriesAfterPartialCommit() throws Exception {
		var domain = new InjectableAdapterFactoryEditingDomain(new ReflectiveItemProviderAdapterFactory());
		var session = openSession(SERVER, PORT, REPOSITORY, USER, PASSWORD);
		try {
			session.getPackageRegistry().putEPackage(LibraryPackage.eINSTANCE);
			seedLibraries(session);
			var firstTransaction = session.openTransaction();
			var secondTransaction = session.openTransaction();
			var primary = renameAuthor(firstTransaction, "/primary-library", "Primary Library");
			var companion = renameAuthor(firstTransaction, "/companion-library", "Companion Library");
			var secondary = renameAuthor(secondTransaction, "/secondary-library", "Edited secondary Library");
			domain.getResourceSet().getResources().addAll(List.of(primary, companion, secondary));

			var attempts = new ArrayList<Resource>();
			var strategy = recordingStrategy(attempts, secondary);
			var failure = Assert.assertThrows(IOException.class, () -> strategy.saveEditingDomain(domain, primary, null));
			Assert.assertTrue(failure.getCause() instanceof TransactionException);
			Assert.assertEquals("Fixture refused the second CDO transaction", failure.getCause().getMessage());
			Assert.assertEquals(List.of(primary, secondary), attempts);
			Assert.assertFalse(firstTransaction.isDirty());
			Assert.assertTrue(secondTransaction.isDirty());
			assertPersistedLibraries(session, "Original secondary Library");

			attempts.clear();
			Assert.assertTrue(recordingStrategy(attempts, null).saveEditingDomain(domain, primary, null));
			Assert.assertEquals(List.of(primary, secondary), attempts);
			Assert.assertFalse(secondTransaction.isDirty());
			assertPersistedLibraries(session, "Edited secondary Library");
		} finally {
			session.close();
		}
	}

	private static void seedLibraries(CDOSession session) throws Exception {
		var transaction = session.openTransaction();
		try {
			addLibrary(transaction, "/primary-library", "Original primary Library");
			addLibrary(transaction, "/companion-library", "Original companion Library");
			addLibrary(transaction, "/secondary-library", "Original secondary Library");
			transaction.commit();
		} finally {
			transaction.close();
		}
	}

	private static void addLibrary(CDOTransaction transaction, String path, String name) {
		var resource = transaction.createResource(path);
		var library = LibraryFactory.eINSTANCE.createLibrary();
		var author = LibraryFactory.eINSTANCE.createAuthor();
		author.setName(name);
		library.getAuthors().add(author);
		resource.getContents().add(library);
	}

	private static CDOResource renameAuthor(CDOTransaction transaction, String path, String name) {
		var resource = transaction.getResource(path, true);
		((Library) resource.getContents().getFirst()).getAuthors().getFirst().setName(name);
		return resource;
	}

	private static CDOResourceSaveStrategy recordingStrategy(List<Resource> attempts, Resource refused) {
		return new CDOResourceSaveStrategy() {
			@Override
			public boolean save(Resource resource) throws IOException {
				attempts.add(resource);
				if (resource == refused) {
					throw new TransactionException("Fixture refused the second CDO transaction");
				}
				resource.save(null);
				return true;
			}
		};
	}

	private static void assertPersistedLibraries(CDOSession session, String secondaryName) {
		var view = session.openView();
		try {
			Assert.assertEquals("Primary Library", libraryName(view, "/primary-library"));
			Assert.assertEquals("Companion Library", libraryName(view, "/companion-library"));
			Assert.assertEquals(secondaryName, libraryName(view, "/secondary-library"));
		} finally {
			view.close();
		}
	}

	private static String libraryName(CDOView view, String path) {
		return ((Library) view.getResource(path).getContents().getFirst()).getAuthors().getFirst().getName();
	}

	private void someSleep() {
		bot.sleep(SLOWDOWN);
	}

	private SWTBotTreeItem getLibraryNode(SWTBotView botView) {
		SWTBotTreeItem libraryNode = botView.bot().tree().expandNode("Library");
		return libraryNode;
	}

	private static void startCDOServer() {
		CDOServer.startMemoryRepository(REPOSITORY, PORT);
		Assert.assertTrue(doTestCdoConnection(SERVER, PORT, REPOSITORY));
	}

	private static boolean doTestCdoConnection(String server, String port, String repository) {
		String user = USER;
		String password = PASSWORD;
		try {
			checkCDOServer(server, user, password, port);
		} catch (RuntimeException e) {
			return false;
		}
		return true;
	}

	public static void checkCDOServer(String host, String user, String password, String port) {
		openSession(host, port, REPOSITORY, user, password);
		// better not to close the session:
		// On GitHub Actions this seems to cause:
		// org.eclipse.net4j.channel.ChannelException: org.eclipse.net4j.util.concurrent.TimeoutRuntimeException: Channel registration timeout after 20000 milliseconds
	}

	private static CDOSession openSession(String host, String port, String repository, String user, String password) {
		final IConnector connector = (IConnector) IManagedContainer.INSTANCE.getElement("org.eclipse.net4j.connectors",
				"tcp", host + ":" + port);

		CDONet4jSessionConfiguration config = CDONet4jUtil.createNet4jSessionConfiguration();
		config.setConnector(connector);
		config.setRepositoryName(repository);

		PasswordCredentialsProvider credentialsProvider = new PasswordCredentialsProvider(user, password);
		config.setCredentialsProvider(credentialsProvider);

		long channelTimeout = SWTBotPreferences.TIMEOUT + SWTBotPreferences.TIMEOUT;
		connector.setOpenChannelTimeout(channelTimeout);
		return config.openNet4jSession();
	}

	private void assertLibraryViewDirty(final String id, final boolean expectedDirty) {
		final IViewReference viewReference = getLibraryView(id).getViewReference();
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() throws Exception {
				boolean dirty = viewReference.isDirty();
				return dirty == expectedDirty;
			}

			@Override
			public String getFailureMessage() {
				return "expected dirty: " + expectedDirty +
						", but was " + viewReference.isDirty();
			}
		});
	}

	private static SWTBotView openTestView(String libraryView) {
		bot.menu("Window").menu("Show View").menu("Other...").click();
		SWTBotShell shell = bot.shell("Show View");
		shell.activate();
		expandNodeSync(bot.tree(), EMF_PARSLEY_CATEGORY).select(libraryView);
		bot.button(OPEN_DIALOG_SUBMIT).click();
		bot.waitUntil(shellCloses(shell), 50000);
		return getLibraryView(libraryView);
	}

	private static SWTBotView getLibraryView(String libraryView) {
		return bot.viewByTitle(libraryView);
	}

	private static void closeWelcomePage() throws InterruptedException {
		Display.getDefault().syncExec(new Runnable() {
			public void run() {
				if (PlatformUI.getWorkbench().getIntroManager().getIntro() != null) {
					PlatformUI.getWorkbench().getIntroManager()
							.closeIntro(PlatformUI.getWorkbench().getIntroManager().getIntro());
				}
			}
		});
	}

	private static SWTBotTreeItem expandNodeSync(final SWTBotTree tree, String... names) {
		SWTBotTreeItem current = null;
		for (int i = 0; i < names.length; i++) {
			if (current == null) {
				current = tree.expandNode(names[i]);
			} else {
				current = current.expandNode(names[i]);
			}
			waitForTreeItems(current);
		}
		return current;
	}

	/**
	 * This should prevent test failures in slow machines.
	 * 
	 * @param treeItem
	 */
	private static void waitForTreeItems(final SWTBotTreeItem treeItem) {
		int retries = 3;
		int msecs = 2000;
		int count = 0;
		while (count < retries) {
			System.out.println("Checking that tree item " + treeItem.getText() + " has children...");
			List<SWTBotTreeItem> foundItems = UIThreadRunnable.syncExec(new ListResult<SWTBotTreeItem>() {
				public List<SWTBotTreeItem> run() {
					TreeItem[] items = treeItem.widget.getItems();
					List<SWTBotTreeItem> results = new ArrayList<SWTBotTreeItem>();
					for (TreeItem treeItem : items) {
						results.add(new SWTBotTreeItem(treeItem));
					}
					return results;
				}
			});
			if (foundItems.isEmpty()) {
				treeItem.collapse();
				System.out.println("No chilren... retrying in " + msecs + " milliseconds..."); //$NON-NLS-1$
				try {
					Thread.sleep(msecs);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				treeItem.expand();
			} else if (foundItems.size() == 1 && foundItems.get(0).getText().trim().isEmpty()) {
				treeItem.collapse();
				System.out.println("Only one child with empty text... retrying in " + msecs + " milliseconds..."); //$NON-NLS-1$
				try {
					Thread.sleep(msecs);
				} catch (InterruptedException e) {
					e.printStackTrace();
				}
				treeItem.expand();
			} else {
				System.out.println("Found " + foundItems.size() + " items. OK!");
				return;
			}

			count++;
		}
	}

	private void forceSaveView(SWTBotView botView) {
		final IViewPart view = botView.getViewReference().getView(false);
		if (view instanceof ISaveablePart) {
			Display.getDefault().syncExec(new Runnable() {
				public void run() {
					((ISaveablePart) view).doSave(new NullProgressMonitor());
				}
			});
		} else {
			throw new RuntimeException("View " + view.getTitle() + " is not saveable!");
		}
	}
}
