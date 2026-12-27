/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.parsley.editors.EmfTreeEditor;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.emf.parsley.ui.junit4.parsley.AbstractEmfParsleyWorkbenchTest;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.ui.PartInitException;

/**
 * Mechanical Library fixture setup using the workbench harness's ownership.
 *
 * @author Lorenzo Bettini
 */
abstract class AbstractLibraryWorkbenchTest extends AbstractEmfParsleyWorkbenchTest {

	final IFile importLibraryModel() throws CoreException {
		var project = importProject(LibraryFixtures.bundle(), LibraryFixtures.PROJECT_DIRECTORY);
		assertEquals(LibraryFixtures.PROJECT_NAME, project.getName());
		var file = project.getFile(LibraryFixtures.MODEL_FILENAME);
		assertTrue(file + " was not imported", file.isAccessible());
		return file;
	}

	final EmfTreeEditor openLibraryTreeEditor(IFile file) throws PartInitException {
		return openEditor(file, "org.eclipse.emf.parsley.editors.treeEditor", EmfTreeEditor.class);
	}

	final Resource loadedLibraryResource(TreeViewer viewer, IFile file) {
		return getLoadedResource(viewer, platformResourceURI(file));
	}
}
