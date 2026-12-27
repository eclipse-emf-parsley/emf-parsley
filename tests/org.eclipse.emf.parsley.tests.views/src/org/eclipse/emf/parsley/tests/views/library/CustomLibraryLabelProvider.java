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
package org.eclipse.emf.parsley.tests.views.library;

import org.eclipse.emf.edit.ui.provider.AdapterFactoryLabelProvider;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.Borrower;
import org.eclipse.emf.parsley.ui.provider.ViewerLabelProvider;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.resource.JFaceResources;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.widgets.Display;

import com.google.inject.Inject;

/**
 * Custom label provider for the Library, with custom text, image, font,
 * foreground and background color.
 * 
 * @author Lorenzo Bettini
 * 
 */
public class CustomLibraryLabelProvider extends ViewerLabelProvider {

	@Inject
	public CustomLibraryLabelProvider(AdapterFactoryLabelProvider delegate) {
		super(delegate);
	}

	public String text(Book book) {
		return "Book: " + book.getTitle();
	}

	public ImageDescriptor image(Book book) {
		return ImageDescriptor.createFromURL(LibraryFixtures.bundle().getEntry("icons/book2.png"));
	}

	public Font font(Book book) {
		return JFaceResources.getFontRegistry().getBold(JFaceResources.DEFAULT_FONT);
	}

	public Color foreground(Book book) {
		return Display.getCurrent().getSystemColor(SWT.COLOR_BLUE);
	}

	public Color background(Book book) {
		return Display.getCurrent().getSystemColor(SWT.COLOR_GREEN);
	}

	public String text(Borrower b) {
		return "Borrower: " + b.getFirstName();
	}
}
