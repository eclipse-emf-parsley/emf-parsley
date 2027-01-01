/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.BOOK;
import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.BOOK__AUTHOR;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.junit.Assert.assertEquals;

import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.TableFormFactory;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Label;
import org.junit.Rule;
import org.junit.Test;

/**
 * Exercises the bound detail created by selection in a table master.
 *
 * @author Lorenzo Bettini
 */
public class TableFormCompositeTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	@Test
	public void createsBoundDetailForMasterSelection() {
		syncExecInRealm(() -> {
			var resource = fixtures.createResourceInResouceSet();
			resource.getContents().add(fixtures.getLibrary());
			var book = fixtures.getBook();
			var writer = fixtures.getWriter();
			writer.setFirstName("Referenced author");
			book.setAuthor(writer);
			var tableForm = getOrCreateInjector().getInstance(TableFormFactory.class)
					.createTableFormMasterDetailComposite(getShell(), SWT.NONE, BOOK);
			tableForm.update(fixtures.getLibrary());

			tableForm.getViewer().setSelection(new StructuredSelection(book), true);

			var detail = assertAndGetUniqueDescendant(tableForm, FormDetailComposite.class,
					form -> true, "selected detail form");
			assertAndGetUniqueDescendant(detail, Label.class, label -> "Author".equals(label.getText()),
					"author field caption");
			var author = assertAndGetBoundControl(detail, Combo.class, book, BOOK__AUTHOR);
			assertEquals("Writer Referenced author", author.getText());
			return null;
		});
	}
}
