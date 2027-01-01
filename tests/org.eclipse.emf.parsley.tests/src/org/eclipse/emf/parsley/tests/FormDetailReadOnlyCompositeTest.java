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

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.BOOK__AUTHOR;
import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.eclipse.emf.parsley.composite.FormFactory;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Exercises the control policy installed by the read-only form.
 *
 * @author Lorenzo Bettini
 */
public class FormDetailReadOnlyCompositeTest extends AbstractEmfParsleyApplicationTest {

	@Test
	public void rendersPopulatedSingleReferenceAsReadOnlyText() {
		syncExecInRealm(() -> {
			var owner = EXTLibraryFactory.eINSTANCE.createBook();
			var author = EXTLibraryFactory.eINSTANCE.createWriter();
			author.setFirstName("Referenced author");
			owner.setAuthor(author);
			var form = getOrCreateInjector().getInstance(FormFactory.class)
					.createFormDetailReadOnlyComposite(getShell(), SWT.NONE);
			try {
				form.init(owner);
				var reference = assertAndGetBoundControl(form, Text.class, owner, BOOK__AUTHOR);
				assertEquals("Writer Referenced author", reference.getText());
				assertFalse(reference.getEditable());
			} finally {
				form.dispose();
			}
			return null;
		});
	}
}
