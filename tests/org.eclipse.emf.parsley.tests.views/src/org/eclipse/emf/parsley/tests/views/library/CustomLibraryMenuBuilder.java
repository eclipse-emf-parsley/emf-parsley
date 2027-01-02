/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views.library;

import java.util.List;

import org.eclipse.emf.parsley.edit.action.EditingMenuBuilder;
import org.eclipse.emf.parsley.edit.action.IMenuContributionSpecification;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.Writer;

/**
 * Adds a command to the popup of a writer that creates a book in the library.
 *
 * @author Lorenzo Bettini
 */
public class CustomLibraryMenuBuilder extends EditingMenuBuilder {

	public List<IMenuContributionSpecification> emfMenuContributions(Writer writer) {
		return List.of(actionChange("New book", (Library) writer.eContainer(), library -> {
			var book = EXTLibraryFactory.eINSTANCE.createBook();
			library.getBooks().add(book);
			book.setTitle("A new book");
			book.setAuthor(writer);
		}));
	}
}
