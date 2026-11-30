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
 * Francesco Guidieri - Initial contribution and API
 * Lorenzo Bettini - contributions and testing
 *******************************************************************************/
package org.eclipse.emf.parsley.views;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.parsley.composite.CompositeFactory;
import org.eclipse.emf.parsley.composite.TableFormComposite;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbenchPart;

import com.google.inject.Inject;

/**
 * A View that shows a table with the list of elements of an EObject (it also
 * acts as a selection provider), filtered by the specified type (EClass) and a
 * form.
 *
 * @author Francesco Guidieri - Initial contribution and API
 * @author Lorenzo Bettini - new API for table content provider
 */
public abstract class AbstractOnSelectionTableFormView extends AbstractOnSelectionViewerView<TableViewer> {

	@Inject
	private CompositeFactory compositeFactory;

	private TableFormComposite tableFormComposite;

	/**
	 * @since 2.0
	 */
	@Override
	public TableViewer getViewer() {
		return tableFormComposite.getViewer();
	}

	@Override
	protected void updateOnSelection(IWorkbenchPart sourcepart, ISelection selection) {
		Object selected = getFirstSelectedElement(selection);
		// the content provider is able to handle any input
		tableFormComposite.update(selected);
	}

	@Override
	protected void createViewer(Composite parent) {
		tableFormComposite = compositeFactory.
			createTableFormComposite(parent, SWT.BORDER, getEClass());
	}

	@Override
	public void setFocus() {
		tableFormComposite.getViewer().getControl().setFocus();
	}

	/**
	 * {@link EClass} to build the table columns.
	 *
	 * @return the {@link EClass} to build the table columns
	 */
	protected abstract EClass getEClass();

}
