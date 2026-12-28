/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views;

/**
 * Exercises the configured validation strategy when the workbench saves on close.
 *
 * @author Lorenzo Bettini
 */
public class TestConfirmingValidationView extends ViewsSaveableEditableTableView {

	@Override
	public boolean isSaveOnCloseNeeded() {
		return isDirty();
	}
}
