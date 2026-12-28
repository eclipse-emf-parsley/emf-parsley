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
 * Francesco Guidieri - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views.library;

import java.util.List;

import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.views.SaveableTreeView;
import org.eclipse.jface.layout.TreeColumnLayout;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;

/**
 * @author Francesco Guidieri
 *
 */
public class TestSaveableTreeViewWithSpecificColumns extends SaveableTreeView {

	@Override
	protected TreeViewer createAndInitializeTreeViewer(Composite parent) {
		Composite viewerContainer = new Composite(parent, SWT.NONE);
		TreeColumnLayout layout = new TreeColumnLayout();
		viewerContainer.setLayout(layout);
		TreeViewer treeViewer = new TreeViewer(viewerContainer);
		var viewerFactory = getViewerFactory();
		viewerFactory.initialize(treeViewer, (Object) null);
		List<EStructuralFeature> features = List.of(EXTLibraryPackage.Literals.WRITER__NAME,
				EXTLibraryPackage.Literals.ADDRESSABLE__ADDRESS);
		viewerFactory.buildColumns(treeViewer, features);
		treeViewer.setInput(getContents());
		return treeViewer;
	}

}
