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

import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.part.IPage;
import org.eclipse.ui.part.Page;
import org.eclipse.ui.part.PageBook;
import org.eclipse.ui.part.PageBookView;

/**
 * Contributed page-book view for current-page inspection tests.
 *
 * @author Lorenzo Bettini
 */
public class HarnessPageBookView extends PageBookView {

	static final String ID = "org.eclipse.emf.parsley.ui.junit4.tests.harnessPageBookView";

	@Override
	protected IPage createDefaultPage(PageBook book) {
		var page = new FixturePage();
		initPage(page);
		page.createControl(book);
		return page;
	}

	@Override
	protected PageRec doCreatePage(IWorkbenchPart part) {
		var page = new FixturePage();
		initPage(page);
		page.createControl(getPageBook());
		return new PageRec(part, page);
	}

	@Override
	protected void doDestroyPage(IWorkbenchPart part, PageRec pageRecord) {
		pageRecord.dispose();
	}

	@Override
	protected IWorkbenchPart getBootstrapPart() {
		return getSite().getPage().getActiveEditor();
	}

	@Override
	protected boolean isImportant(IWorkbenchPart part) {
		return part instanceof HarnessTestEditor;
	}

	/**
	 * Page with a stable live control and an injectable observation result.
	 *
	 * @author Lorenzo Bettini
	 */
	static class FixturePage extends Page {
		private Label control;
		Control reportedControl;

		@Override
		public void createControl(Composite parent) {
			control = new Label(parent, SWT.NONE);
			control.setText("Fixture page");
			reportedControl = control;
		}

		@Override
		public Control getControl() {
			return reportedControl;
		}

		@Override
		public void setFocus() {
			control.setFocus();
		}
	}
}
