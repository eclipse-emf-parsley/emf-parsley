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

import static org.junit.Assert.assertNull;

import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.junit.Test;

/**
 * Exercises the defaults of the Parsley application test harness.
 *
 * @author Lorenzo Bettini
 */
public class ApplicationHarnessTest extends AbstractEmfParsleyApplicationTest {

	@Test
	public void testEditingDomainIsNullByDefault() {
		assertNull(getEditingDomain());
	}
}
