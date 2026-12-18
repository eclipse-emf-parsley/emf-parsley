/**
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
 */
package org.eclipse.emf.parsley.tests.swtbot;

import org.eclipse.swtbot.swt.finder.junit.SWTBotJunit4ClassRunner;
import org.junit.runner.RunWith;

@RunWith(SWTBotJunit4ClassRunner.class)
public abstract class EmfParsleyDslUiAbstractTests extends EmfParsleySWTBotAbstractTests {
	protected final String TEST_PROJ_NAME = "my.emfparsley.proj";

	protected final String TEST_PROJ_NAME_BAD1 = "My-EmfParsley--project";

	public void createDslProjectWithWizard() throws Exception {
		createEmptyDslProject(TEST_PROJ_NAME);
		assertNoIssuesInProjectAfterAutoBuild();
	}

	public void createDslProjectWithWizardFromBadProjectName1() throws Exception {
		createEmptyDslProject(TEST_PROJ_NAME_BAD1);
		assertNoIssuesInProjectAfterAutoBuild();
	}

	private void createEmptyDslProject(String name) {
		var shell = createNewProjectWizard(EMF_PARSLEY_CATEGORY,
				NEW_EMF_PARSLEY_DSL_PROJECT, name);
		bot.button("Next >").click();
		bot.table().select("Empty EMF Parsley Project");
		bot.button("Next >").click();
		bot.button("Finish").click();
		waitForShellToClose(shell);
		assertProjectIsCreated(name, shell);
	}
}
