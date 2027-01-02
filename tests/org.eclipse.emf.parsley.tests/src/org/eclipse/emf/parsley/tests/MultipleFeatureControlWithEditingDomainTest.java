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

import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.tests.FeatureEditorDialogTestSupport.addChoice;
import static org.junit.Assert.assertEquals;

import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.junit.Test;

/**
 * Repeats the many-valued field tests with commands executed by an editing domain.
 *
 * @author Lorenzo Bettini
 */
public class MultipleFeatureControlWithEditingDomainTest extends MultipleFeatureControlTest {

	private EditingDomain domain;

	@Override
	protected EditingDomain getEditingDomain() {
		if (domain == null) {
			domain = getOrCreateInjector().getInstance(EditingDomain.class);
		}
		return domain;
	}

	@Override
	protected Resource createResource() {
		var resource = fixtures.createResourceInResouceSet(getEditingDomain().getResourceSet());
		resource.setURI(URI.createURI("memory:/multiple-feature-control.xmi"));
		return resource;
	}

	@Test
	public void updatesSummaryThroughUndoAndRedo() {
		syncExecInRealmVoid(() -> {
			owner.getMultiReferenceFeature().add(customCandidate);
			createReferenceField();
			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "OK");
			});
			var commandStack = getEditingDomain().getCommandStack();

			commandStack.undo();

			assertEquals(List.of(customCandidate), owner.getMultiReferenceFeature());
			assertEquals("Class With Name Custom candidate", field.getLabel().getText());

			commandStack.redo();

			assertEquals(List.of(customCandidate, candidate), owner.getMultiReferenceFeature());
			assertEquals("Class With Name Custom candidate, Class With Name Resource candidate",
					field.getLabel().getText());
		});
	}

	@Test
	public void customObservableIsEditedWithCommands() {
		syncExecInRealmVoid(() -> {
			var observed = createReferenceFieldObservingAnotherObject();
			observed.getMultiReferenceFeature().add(customCandidate);
			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "OK");
			});

			getEditingDomain().getCommandStack().undo();

			assertEquals(List.of(customCandidate), observed.getMultiReferenceFeature());
			assertEquals("Class With Name Custom candidate", field.getLabel().getText());
		});
	}
}
