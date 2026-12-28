/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views.library;

/**
 * Exercises the inherited save operation in a Library view that opts into save on close.
 *
 * @author Lorenzo Bettini
 */
public class TestConfirmingLibraryView extends TestSaveableTreeView {

	@Override
	public boolean isSaveOnCloseNeeded() {
		return isDirty();
	}
}
