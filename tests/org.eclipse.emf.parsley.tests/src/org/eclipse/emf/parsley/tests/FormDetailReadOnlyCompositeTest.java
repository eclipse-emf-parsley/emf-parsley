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
import static org.eclipse.emf.parsley.tests.ModelObserverTestSupport.modelObservers;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;

import java.util.List;

import org.eclipse.emf.parsley.composite.EObjectTextObservable;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.FormFactory;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.jface.viewers.LabelProvider;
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

	@Test
	public void rendersUnsetSingleReferenceAsEmptyText() {
		syncExecInRealmVoid(() -> {
			var owner = EXTLibraryFactory.eINSTANCE.createBook();

			var reference = authorField(createForm(owner), owner);

			assertEquals("", reference.getText());
		});
	}

	@Test
	public void updatesReferenceTextWhenReferenceChanges() {
		syncExecInRealmVoid(() -> {
			var owner = EXTLibraryFactory.eINSTANCE.createBook();
			var reference = authorField(createForm(owner), owner);

			owner.setAuthor(createWriter("First author"));
			assertEquals("Writer First author", reference.getText());

			owner.setAuthor(createWriter("Second author"));
			assertEquals("Writer Second author", reference.getText());
		});
	}

	@Test
	public void clearsReferenceTextWhenReferenceIsCleared() {
		syncExecInRealmVoid(() -> {
			var owner = EXTLibraryFactory.eINSTANCE.createBook();
			owner.setAuthor(createWriter("Referenced author"));
			var reference = authorField(createForm(owner), owner);
			assertEquals("Writer Referenced author", reference.getText());

			owner.setAuthor(null);

			assertEquals("", reference.getText());
		});
	}

	@SuppressWarnings("unchecked")
	@Test
	public void ignoresValueThatIsNotAnObject() {
		syncExecInRealmVoid(() -> {
			var text = new Text(getShell(), SWT.NONE);
			var observable = new EObjectTextObservable(new LabelProvider(), text);
			var writer = createWriter("Referenced author");
			observable.setValue(writer);
			var textBefore = text.getText();

			observable.setValue("not an object");

			assertSame(writer, observable.getValue());
			assertEquals(textBefore, text.getText());
		});
	}

	@Test
	public void stopsObservingModelWhenFormIsDisposed() {
		syncExecInRealmVoid(() -> {
			var owner = EXTLibraryFactory.eINSTANCE.createBook();
			var form = createForm(owner);
			assertFalse(modelObservers(owner).isEmpty());

			form.dispose();

			assertEquals(List.of(), modelObservers(owner));
		});
	}

	private FormDetailComposite createForm(Book owner) {
		var form = getOrCreateInjector().getInstance(FormFactory.class)
				.createFormDetailReadOnlyComposite(getShell(), SWT.NONE);
		form.init(owner);
		return form;
	}

	private Text authorField(FormDetailComposite form, Book owner) {
		return assertAndGetBoundControl(form, Text.class, owner, BOOK__AUTHOR);
	}

	private Writer createWriter(String firstName) {
		var writer = EXTLibraryFactory.eINSTANCE.createWriter();
		writer.setFirstName(firstName);
		return writer;
	}
}
