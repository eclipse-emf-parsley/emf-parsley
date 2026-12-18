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

import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.viewers.IStructuredSelection;

/**
 * An abstract specification of a menu item; mostly it will be a wrapper for an
 * {@link IContributionItem} and an helper wrapper for actions; this way, we will
 * have a common superclass for contributing to a MenuManager.
 *
 * @author Lorenzo Bettini - initial contribution and API
 *
 */
public interface IMenuContributionSpecification {

	/**
	 * This specification must update its selection using the passed parameter.
	 *
	 * @param selection
	 */
	void updateSelection(IStructuredSelection selection);

	/**
	 * @return the wrapped {@link IContributionItem}
	 */
	IContributionItem getContributionItem();
}
