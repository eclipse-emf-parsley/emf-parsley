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

import org.junit.runner.RunWith;
import org.junit.runners.Suite;

/**
 * Runs the generic harness tests together from the PDE launch.
 *
 * @author Lorenzo Bettini
 */
@RunWith(Suite.class)
@Suite.SuiteClasses({ WorkbenchHarnessTest.class, WorkspaceHarnessTest.class, WorkbenchPartsHarnessTest.class })
public class WorkbenchHarnessSuite {
}
