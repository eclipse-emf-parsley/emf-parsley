/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.ADDRESSABLE__ADDRESS;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.eclipse.emf.parsley.composite.FormDetailReadOnlyComposite;
import org.eclipse.emf.parsley.views.OnSelectionReadOnlyFormView;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Specifies the read-only selection-driven form view: it creates a read-only
 * detail form for the selected object.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySelectionReadOnlyFormViewWorkbenchTest extends AbstractLibraryWorkbenchTest {

	@Test
	public void createsReadOnlyDetailForSelectedObject() throws Exception {
		var source = openLibraryEditorFixture();
		var view = openView("org.eclipse.emf.parsley.readonlyformview", OnSelectionReadOnlyFormView.class);
		var library = source.library();

		publishSelection(source.editor(), source.tree(), library);

		var form = detailForm(view, FormDetailReadOnlyComposite.class);
		var address = assertAndGetBoundControl(form, Text.class, library, ADDRESSABLE__ADDRESS);
		assertEquals("Library's address", address.getText());
		assertFalse("Expected a read-only address", address.getEditable());
	}
}
