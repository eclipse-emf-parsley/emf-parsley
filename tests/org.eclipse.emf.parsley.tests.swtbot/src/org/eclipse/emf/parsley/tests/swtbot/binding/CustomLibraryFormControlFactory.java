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
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.swtbot.binding;

import static org.eclipse.xtext.xbase.lib.IterableExtensions.join;
import static org.eclipse.xtext.xbase.lib.IterableExtensions.map;

import java.util.LinkedList;
import java.util.List;

import org.eclipse.core.databinding.DataBindingContext;
import org.eclipse.core.databinding.observable.value.IObservableValue;
import org.eclipse.emf.parsley.composite.FormControlFactory;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.inject.parameters.CompositeParameter;
import org.eclipse.emf.parsley.inject.parameters.EObjectParameter;
import org.eclipse.emf.parsley.inject.parameters.FormToolkitParameter;
import org.eclipse.emf.parsley.util.DatabindingUtil;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.forms.IFormColors;
import org.eclipse.xtext.xbase.lib.Functions.Function1;

import com.google.inject.Inject;

/**
 * @author Lorenzo Bettini
 * 
 */
public class CustomLibraryFormControlFactory extends FormControlFactory {

//	public ControlObservablePair control_Writer_name(EStructuralFeature feature) {
//		Text t = getToolkit().createText(getParent(), "");
//		t.setData(FormToolkit.KEY_DRAW_BORDER, FormToolkit.TREE_BORDER);
//		t.setBackground(getToolkit().getColors().getColor(IFormColors.TITLE));
//		return new ControlObservablePair(t, SWTObservables.observeText(t,
//				SWT.Modify));
//	}

	@Inject
	public CustomLibraryFormControlFactory(CompositeParameter compositeParameter, EObjectParameter eObjectParameter,
			FormToolkitParameter formToolkitParameter) {
		super(compositeParameter, eObjectParameter, formToolkitParameter);
	}

	@SuppressWarnings({ "rawtypes", "unchecked" })
	public Control control_Writer_name(DataBindingContext dbc,
			IObservableValue featureObservable) {
		Text text = createText("");
		text.setBackground(getFormToolkit().getColors().getColor(IFormColors.TITLE));
		dbc.bindValue(DatabindingUtil.observeText(text, SWT.Modify),
				featureObservable);
		return text;
	}
	
	public Control control_Writer_books(Writer writer) {
		return createLabel(
				join(map(writer.getBooks(), new Function1<Book, String>() {
					@Override
					public String apply(Book book) {
						return book.getTitle();
					}
				}), ", "));
	}

	public List<?> proposals_Book_author(Book book) {
		List<Object> proposals = new LinkedList<Object>();
		Writer writer = EXTLibraryFactory.eINSTANCE.createWriter();
		writer.setFirstName("Fake");
		writer.setLastName("Writer");
		proposals.add(writer);
		writer = EXTLibraryFactory.eINSTANCE.createWriter();
		writer.setFirstName("Fake");
		writer.setLastName("Writer2");
		proposals.add(writer);
		return proposals;
	}
}
