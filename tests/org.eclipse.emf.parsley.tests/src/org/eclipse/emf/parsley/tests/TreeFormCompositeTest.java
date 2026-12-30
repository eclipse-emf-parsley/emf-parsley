/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.requireUniqueDescendant;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME__NAME;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.composite.TreeFormComposite;
import org.eclipse.emf.parsley.composite.TreeFormFactory;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

/**
 * Exercises detail creation and disposal driven by a tree selection.
 *
 * @author Lorenzo Bettini
 */
public class TreeFormCompositeTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	private TreeFormComposite treeForm;
	private ClassWithName first;
	private ClassWithName second;

	@Before
	public void createMaster() {
		syncExecInRealm(() -> {
			var resource = fixtures.createResourceInResouceSet();
			first = fixtures.createClassWithName(resource, "First detail");
			second = fixtures.createClassWithName(resource, "Second detail");
			treeForm = getOrCreateInjector().getInstance(TreeFormFactory.class)
					.createTreeFormComposite(getShell(), SWT.NONE);
			treeForm.update(resource);
			return null;
		});
	}

	@Test
	public void showsBoundDetailsForMasterSelection() {
		syncExecInRealm(() -> {
			select(first);
			var detail = currentDetailForm();
			requireUniqueDescendant(detail, Label.class, label -> "Name".equals(label.getText()), "Name caption");
			assertEquals("First detail", nameControl(detail, first).getText());
			return null;
		});
	}

	@Test
	public void disposesPreviousDetailWhenMasterSelectionChanges() {
		syncExecInRealm(() -> {
			select(first);
			var previous = currentDetailForm();
			var oldName = nameControl(previous, first);

			select(second);

			assertTrue(previous.isDisposed());
			assertTrue(oldName.isDisposed());
			assertEquals("Second detail", nameControl(currentDetailForm(), second).getText());
			return null;
		});
	}

	@Test
	public void removesDetailWhenMasterSelectionClears() {
		syncExecInRealm(() -> {
			select(first);
			var previous = currentDetailForm();

			treeForm.getViewer().setSelection(StructuredSelection.EMPTY);

			assertTrue(previous.isDisposed());
			return null;
		});
	}

	private void select(ClassWithName owner) {
		treeForm.getViewer().setSelection(new StructuredSelection(owner), true);
	}

	private FormDetailComposite currentDetailForm() {
		return requireUniqueDescendant(treeForm, FormDetailComposite.class, form -> true, "selected detail form");
	}

	private Text nameControl(FormDetailComposite form, ClassWithName owner) {
		return requireBoundControl(form, Text.class, owner, CLASS_WITH_NAME__NAME);
	}
}
