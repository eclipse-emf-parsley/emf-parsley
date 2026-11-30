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
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.swtbot.labeling;

import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.BookCategory;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.inject.parameters.EStructuralFeatureParameter;
import org.eclipse.emf.parsley.ui.provider.TableColumnLabelProvider;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.widgets.Display;

import com.google.inject.Inject;

/**
 * Custom table label provider for the Library, with custom text, image, font,
 * foreground and background color.
 * 
 * @author Lorenzo Bettini
 * 
 */
public class CustomLibraryTableColumnLabelProvider extends TableColumnLabelProvider {

	@Inject
	public CustomLibraryTableColumnLabelProvider(EStructuralFeatureParameter param) {
		super(param);
	}

	public String text_Writer_name(Object element) {
		if (element instanceof Writer) {
			Writer writer = (Writer) element;
			return "Writer " + writer.getName();
		}
		return null;
	}

	public Font rowFont(Book book) {
		if (book.getAuthor() == null) {
			return JFaceResources.getFontRegistry().getItalic(JFaceResources.DEFAULT_FONT);
		}
		return null;
	}

	public Font font_Book_author(Book book) {
		if (book.getAuthor() != null) {
			return JFaceResources.getFontRegistry().getBold(JFaceResources.DEFAULT_FONT);
		}
		return null;
	}

	public Color rowForeground(Book book) {
		if ("".equals(book.getTitle())) {
			return Display.getCurrent().getSystemColor(SWT.COLOR_BLUE);
		}
		return null;
	}

	public Color foreground_Book_title(Book book) {
		if (!"".equals(book.getTitle())) {
			return Display.getCurrent().getSystemColor(SWT.COLOR_DARK_RED);
		}
		return null;
	}

	public Color rowBackground(Book book) {
		if (book.getCategory() == BookCategory.SCIENCE_FICTION_LITERAL) {
			return Display.getCurrent().getSystemColor(SWT.COLOR_GREEN);
		}
		return null;
	}

	public Color background_Book_category(Book book) {
		if (book.getCategory() != BookCategory.SCIENCE_FICTION_LITERAL) {
			return Display.getCurrent().getSystemColor(SWT.COLOR_YELLOW);
		}
		return null;
	}
}
