/*******************************************************************************
 * Copyright (c) 2014, 2026 RCP Vision (http://www.rcp-vision.com) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * Lorenzo Bettini - initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.edit.action;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.viewers.IStructuredSelection;

/**
 * The implementation wrapping an actual {@link Action}
 *
 * @author Lorenzo Bettini - initial contribution and API
 *
 */
public class MenuActionContributionSpecification implements IMenuContributionSpecification {

	private final Action action;

	public MenuActionContributionSpecification(Action action) {
		this.action = action;
	}

	@Override
	public void updateSelection(IStructuredSelection selection) {
		// nothing to update for a standard Action
	}

	@Override
	public IContributionItem getContributionItem() {
		return new ActionContributionItem(action);
	}

}
