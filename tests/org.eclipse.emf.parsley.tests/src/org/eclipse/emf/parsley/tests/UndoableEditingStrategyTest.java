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

import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME__NAME;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.List;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.edit.UndoableEditingStrategy;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.emf.parsley.tests.util.TestAdapter;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

/**
 * Exercises edits that are applied directly to an object and then submitted as
 * one undoable command, or rolled back.
 *
 * @author Lorenzo Bettini
 */
public class UndoableEditingStrategyTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	private final TestAdapter observer = new TestAdapter();
	private EditingDomain domain;
	private UndoableEditingStrategy strategy;
	private ClassWithName model;

	@Before
	public void createStrategy() {
		domain = getOrCreateInjector().getInstance(EditingDomain.class);
		strategy = getOrCreateInjector().getInstance(UndoableEditingStrategy.class);
		var resource = fixtures.createResourceInResouceSet(domain.getResourceSet());
		resource.setURI(URI.createURI("memory:/undoable-editing.xmi"));
		model = fixtures.createClassWithName(resource, "Original");
		model.eAdapters().add(observer);
	}

	@Test
	public void withholdsNotificationsUntilEditIsSubmitted() {
		strategy.prepare(model);

		model.setName("Edited");
		assertEquals(List.of(), notifiedNames());

		strategy.update(model);
		assertEquals(List.of("Edited"), notifiedNames());
	}

	@Test
	public void undoesAndRedoesSubmittedEditAsOneCommand() {
		var stack = domain.getCommandStack();
		strategy.prepare(model);
		model.setName("Intermediate");
		model.setName("Edited");
		strategy.update(model);
		assertEquals("Edit Class With Name Edited", stack.getUndoCommand().getLabel());

		stack.undo();
		assertEquals("Original", model.getName());
		assertFalse(stack.canUndo());

		stack.redo();
		assertEquals("Edited", model.getName());
	}

	@Test
	public void restoresAttributeOnRollback() {
		strategy.prepare(model);
		model.setName("Discarded");

		strategy.rollback(model);

		assertEquals("Original", model.getName());
		assertFalse(domain.getCommandStack().canUndo());
	}

	@Test
	public void restoresReferencesOnRollback() {
		var owner = fixtures.getClassForControlsInstance();
		strategy.prepare(owner);
		owner.getMultiReferenceFeature().add(model);

		strategy.rollback(owner);

		assertEquals(List.of(), owner.getMultiReferenceFeature());
	}

	@Test
	public void resumesNotificationsAfterRollback() {
		strategy.prepare(model);
		model.setName("Discarded");
		strategy.rollback(model);

		model.setName("Later edit");

		assertEquals(List.of("Later edit"), notifiedNames());
	}

	private List<Object> notifiedNames() {
		return observer.notifications.stream()
				.filter(notification -> notification.getFeature() == CLASS_WITH_NAME__NAME)
				.map(Notification::getNewValue)
				.toList();
	}
}
