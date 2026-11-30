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
 *     Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.internal.editors.listeners;

import org.eclipse.ui.IPartListener;
import org.eclipse.ui.IWorkbenchPart;

/**
 * Base class implementing all the methods as empty but from the one we'll
 * implement in the editor.
 *
 * @author Lorenzo Bettini - initial API and implementation
 *
 */
public abstract class PartListenerAdapter implements IPartListener {

	@Override
	public void partBroughtToTop(IWorkbenchPart p) {
		// Ignore.
	}

	@Override
	public void partClosed(IWorkbenchPart p) {
		// Ignore.
	}

	@Override
	public void partDeactivated(IWorkbenchPart p) {
		// Ignore.
	}

	@Override
	public void partOpened(IWorkbenchPart p) {
		// Ignore.
	}
}
