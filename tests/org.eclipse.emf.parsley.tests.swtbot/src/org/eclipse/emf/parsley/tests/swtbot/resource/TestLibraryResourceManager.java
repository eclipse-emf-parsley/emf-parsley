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
package org.eclipse.emf.parsley.tests.swtbot.resource;


import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.parsley.examples.library.Book;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.resource.ResourceManager;

/**
 * @author Lorenzo Bettini
 * 
 */
public class TestLibraryResourceManager extends
		ResourceManager {

	@Override
	public void initialize(Resource resource) {
		super.initialize(resource);

		if (resource.getURI().lastSegment().endsWith("extlibrary")) {
			Library library = EXTLibraryFactory.eINSTANCE.createLibrary();
			resource.getContents().add(library);
			createBook(library, "First Book", null);
			createBook(library, "Second Book", createWriter("A Writer"));
			createBook(library, "Third Book", null);
		}
	}

	protected void createBook(Library library, String title, Writer writer) {
		Book book = EXTLibraryFactory.eINSTANCE.createBook();
		book.setTitle(title);
		library.getBooks().add(book);
		if (writer != null) {
			library.getWriters().add(writer);
			book.setAuthor(writer);
		}
	}

	protected Writer createWriter(String name) {
		Writer writer = EXTLibraryFactory.eINSTANCE.createWriter();
		writer.setName(name);
		return writer;
	}
}
