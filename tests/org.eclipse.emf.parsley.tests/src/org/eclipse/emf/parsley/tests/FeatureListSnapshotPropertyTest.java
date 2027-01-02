/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.examples.library.EXTLibraryPackage.Literals.LIBRARY__BOOKS;
import static org.junit.Assert.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.databinding.observable.value.ValueDiff;
import org.eclipse.core.databinding.property.SimplePropertyEvent;
import org.eclipse.emf.databinding.EMFProperties;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.parsley.examples.library.EXTLibraryFactory;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.internal.databinding.FeatureListSnapshotProperty;
import org.junit.Before;
import org.junit.Test;

/**
 * Checks which model notifications are reported as changes of the observed list.
 *
 * @author Lorenzo Bettini
 */
public class FeatureListSnapshotPropertyTest {

	private final List<SimplePropertyEvent<EObject, ValueDiff<? extends List<?>>>> changes = new ArrayList<>();
	private Library library;

	@Before
	public void listenToBooks() {
		library = EXTLibraryFactory.eINSTANCE.createLibrary();
		library.getBooks().add(EXTLibraryFactory.eINSTANCE.createBook());
		var property = new FeatureListSnapshotProperty(EMFProperties.value(LIBRARY__BOOKS));
		property.adaptListener(changes::add).addTo(library);
	}

	@Test
	public void reportsChangeOfListContents() {
		library.getBooks().add(EXTLibraryFactory.eINSTANCE.createBook());

		assertEquals(1, changes.size());
	}

	@Test
	public void ignoresChangeOfAnotherFeature() {
		library.setName("Changed");

		assertEquals(List.of(), changes);
	}

	@Test
	public void ignoresNotificationThatLeavesListUnchanged() {
		library.getBooks().move(0, 0);

		assertEquals(List.of(), changes);
	}
}
