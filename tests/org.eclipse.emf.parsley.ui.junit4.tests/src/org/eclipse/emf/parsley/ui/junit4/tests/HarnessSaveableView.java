/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4.tests;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.ui.ISaveablePart;

/**
 * Contributed view whose close policy allows the workbench to discard edits.
 *
 * @author Lorenzo Bettini
 */
public class HarnessSaveableView extends HarnessTestView implements ISaveablePart {

	static final String ID = "org.eclipse.emf.parsley.ui.junit4.tests.harnessSaveableView";

	private boolean dirty;

	boolean refuseSave;

	void edit() {
		setDirty(true);
	}

	void rename(String name) {
		setPartName(name);
	}

	@Override
	public void doSave(IProgressMonitor monitor) {
		if (refuseSave) {
			monitor.setCanceled(true);
			return;
		}
		setDirty(false);
	}

	@Override
	public void doSaveAs() {
	}

	@Override
	public boolean isDirty() {
		return dirty;
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}

	@Override
	public boolean isSaveOnCloseNeeded() {
		return false;
	}

	private void setDirty(boolean dirty) {
		this.dirty = dirty;
		firePropertyChange(PROP_DIRTY);
	}
}
