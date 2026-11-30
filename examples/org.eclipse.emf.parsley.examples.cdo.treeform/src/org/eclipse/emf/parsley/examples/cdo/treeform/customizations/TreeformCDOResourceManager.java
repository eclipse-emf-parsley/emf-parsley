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
 * Vincenzo Caselli - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.examples.cdo.treeform.customizations;

import library.Author;
import library.Book;
import library.Library;
import library.LibraryFactory;

import org.eclipse.emf.cdo.eresource.CDOResource;
import org.eclipse.emf.cdo.transaction.CDOTransaction;
import org.eclipse.emf.cdo.util.CommitException;
import org.eclipse.emf.cdo.util.ConcurrentAccessException;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.parsley.resource.ResourceManager;

public class TreeformCDOResourceManager extends ResourceManager {

	@Override
	public void initialize(Resource resource) {
		Library library= LibraryFactory.eINSTANCE.createLibrary();
		
		Author author = LibraryFactory.eINSTANCE.createAuthor();
		author.setName("Ed Merks");
		library.getAuthors().add(author);

		Book book = LibraryFactory.eINSTANCE.createBook();
		book.setTitle("Domain Specific Languages");
		library.getBooks().add(book);
		author = LibraryFactory.eINSTANCE.createAuthor();
		author.setName("Martin Fowler");
		book.getAuthors().add(author);
		library.getAuthors().add(author);
		
		resource.getContents().add(library);
		
		try {
			CDOResource cdoResource = (CDOResource)resource;
			CDOTransaction cdoTransaction = (CDOTransaction)cdoResource.cdoView();
			cdoTransaction.commit();
		} catch (ConcurrentAccessException e) {
			e.printStackTrace();
		} catch (CommitException e) {
			e.printStackTrace();
		}
	}
}

