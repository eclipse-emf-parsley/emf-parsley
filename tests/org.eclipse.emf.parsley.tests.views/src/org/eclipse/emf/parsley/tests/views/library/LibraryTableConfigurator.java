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

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.parsley.config.Configurator;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;

/**
 * A {@link Configurator} for the shared Library table views.
 *
 * @author Lorenzo Bettini
 */
public class LibraryTableConfigurator extends Configurator {

	public EClass eClass(TestOnSelectionLibraryBooksTableView requestor) {
		return EXTLibraryPackage.Literals.BOOK;
	}

	/**
	 * Supplies the column type for the Library Books table-form contribution.
	 *
	 * @param requestor the view requesting its column type
	 * @return the column EClass
	 */
	public EClass eClass(TestOnSelectionLibraryBooksTableFormView requestor) {
		return EXTLibraryPackage.Literals.BOOK;
	}

}
