/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views.library;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;

/**
 * Configures the shared Library views to use the imported workspace model.
 *
 * @author Lorenzo Bettini
 */
public class LibrarySaveableViewConfigurator extends LibraryTableConfigurator {

	private static final URI RESOURCE_URI = URI.createPlatformResourceURI(
			LibraryFixtures.PROJECT_NAME + "/" + LibraryFixtures.MODEL_FILENAME, true);

	/**
	 * Supplies the resource URI when the saveable Library tree opens.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the Library fixture in the test workspace
	 */
	public URI resourceURI(TestSaveableTreeView requestor) {
		return RESOURCE_URI;
	}

	/**
	 * Supplies the resource URI when the Library tree with explicit columns opens.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the Library fixture in the test workspace
	 */
	public URI resourceURI(TestSaveableTreeViewWithSpecificColumns requestor) {
		return RESOURCE_URI;
	}
	/**
	 * Supplies the workspace Library resource for the tree-form contribution.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the imported Library fixture
	 */
	public URI resourceURI(TestSaveableResourceTreeFormView requestor) {
		return RESOURCE_URI;
	}

	/**
	 * Supplies the workspace Library resource for the table contribution.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the imported Library fixture
	 */
	public URI resourceURI(TestSaveableResourceTableView requestor) {
		return RESOURCE_URI;
	}

	/**
	 * Supplies the workspace Library resource for the table-form contribution.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the imported Library fixture
	 */
	public URI resourceURI(TestSaveableResourceTableFormView requestor) {
		return RESOURCE_URI;
	}

	/**
	 * Supplies the workspace Library resource for the EClass-derived tree contribution.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the imported Library fixture
	 */
	public URI resourceURI(TestSaveableTreeViewWithColumns requestor) {
		return RESOURCE_URI;
	}

	/**
	 * Supplies the resource used by the custom-content Library trees.
	 *
	 * @param requestor the view requesting the resource
	 * @return the URI of the second Library model in the workspace
	 */
	public URI resourceURI(TestSaveableTreeView2 requestor) {
		return URI.createPlatformResourceURI(LibraryFixtures.PROJECT_NAME + "/My2.extlibrary", true);
	}

	/**
	 * Supplies the EClass used to build the table columns.
	 *
	 * @param requestor the view requesting its column type
	 * @return the column EClass
	 */
	public EClass eClass(TestSaveableResourceTableView requestor) {
		return EXTLibraryPackage.Literals.BOOK;
	}

	/**
	 * Supplies the EClass used to build the table-form columns.
	 *
	 * @param requestor the view requesting its column type
	 * @return the column EClass
	 */
	public EClass eClass(TestSaveableResourceTableFormView requestor) {
		return EXTLibraryPackage.Literals.BOOK;
	}

	/**
	 * Supplies the EClass used to build the tree columns.
	 *
	 * @param requestor the view requesting its column type
	 * @return the column EClass
	 */
	public EClass eClass(TestSaveableTreeViewWithColumns requestor) {
		return EXTLibraryPackage.Literals.WRITER;
	}
}
