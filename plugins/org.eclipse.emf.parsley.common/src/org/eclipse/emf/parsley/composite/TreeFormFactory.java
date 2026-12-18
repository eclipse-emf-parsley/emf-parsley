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
 * Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.composite;


import java.util.List;

import org.eclipse.emf.parsley.EmfParsleyConstants;
import org.eclipse.emf.parsley.util.EmfParsleyUtil;
import org.eclipse.swt.widgets.Composite;

import com.google.inject.Inject;
import com.google.inject.MembersInjector;
import com.google.inject.name.Named;

/**
 * @author Lorenzo Bettini
 *
 */
public class TreeFormFactory {

	@Inject
	protected MembersInjector<TreeFormComposite> treeFormCompositeMembersInjector;

	@Inject
	@Named(EmfParsleyConstants.TREE_FORM_SASH_STYLE)
	private int sashStyle;

	@Inject
	@Named(EmfParsleyConstants.TREE_FORM_SASH_WEIGHTS)
	private List<Integer> weights;

	@Inject
	public TreeFormFactory() {
		// nothing to do
	}

	/**
	 * This method is not intended to be extended. Use {link {@link #createComposite(Composite, int)} to customize the creation of the {@link TreeFormComposite}.
	 * @return the TreeFormComposite instance
	 */
	public TreeFormComposite createTreeFormComposite(Composite parent, int style) {
		TreeFormComposite treeFormComposite = createComposite(parent, style);
		treeFormCompositeMembersInjector.injectMembers(treeFormComposite);
		return treeFormComposite;
	}

	protected TreeFormComposite createComposite(Composite parent, int style) {
		return new TreeFormComposite(parent, style, sashStyle, EmfParsleyUtil.toIntArray(weights));
	}
}
