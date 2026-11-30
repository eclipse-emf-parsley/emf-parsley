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
package org.eclipse.emf.parsley.tests.swtbot.providers;


import org.eclipse.emf.common.notify.AdapterFactory;
import org.eclipse.emf.parsley.edit.ui.provider.TableViewerContentProvider;
import org.eclipse.emf.parsley.examples.library.Writer;
import org.eclipse.emf.parsley.inject.parameters.EClassParameter;

import com.google.inject.Inject;

/**
 * A custom table content provider for Library: when a writer is selected
 * we return its books; its books would not be shown automatically since they
 * are not proper contents, but just references.
 * 
 * @author Lorenzo Bettini
 * 
 */
public class CustomLibraryTableViewerContentProvider extends TableViewerContentProvider {

	@Inject
	public CustomLibraryTableViewerContentProvider(AdapterFactory adapterFactory, EClassParameter eClassParameter) {
		super(adapterFactory, eClassParameter);
	}

	public Object elements(Writer writer) {
		return writer.getBooks();
	}
}
