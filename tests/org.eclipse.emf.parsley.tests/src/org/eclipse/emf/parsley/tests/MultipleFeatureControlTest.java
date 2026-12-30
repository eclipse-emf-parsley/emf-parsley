/*******************************************************************************
 * Copyright (c) 2016, 2026 RCP Vision (http://www.rcp-vision.com) and others.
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
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.pressButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.tests.FeatureEditorDialogTestSupport.addChoice;
import static org.eclipse.emf.parsley.tests.FeatureEditorDialogTestSupport.availableChoices;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import java.util.List;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.parsley.composite.FormControlFactory;
import org.eclipse.emf.parsley.composite.MultipleFeatureControl;
import org.eclipse.emf.parsley.composite.ProposalCreator;
import org.eclipse.emf.parsley.EmfParsleyJavaGuiceModule;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForControls;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsFactory;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.forms.widgets.FormToolkit;
import org.junit.Rule;
import org.junit.Test;

/**
 * Exercises how a bound many-valued field interacts with the EMF feature editor dialog.
 *
 * @author Lorenzo Bettini
 */
public class MultipleFeatureControlTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	@Test
	public void offersDefaultAndCustomReferenceChoices() {
		withReferenceField(fixture -> openDialog(fixture.field(), shell -> {
			var choices = availableChoices(shell, fixture.candidate());
			assertEquals("Class With Name Custom candidate",
					findUniqueItemByData(choices.getItems(), fixture.customCandidate()).getText());
			pressDialogButton(shell, "Cancel");
		}));
	}

	@Test
	public void publishesAcceptedDialogResultToBinding() {
		withReferenceField(fixture -> {
			openDialog(fixture.field(), shell -> {
				addChoice(shell, fixture.candidate());
				pressDialogButton(shell, "OK");
			});

			assertEquals(List.of(fixture.candidate()), fixture.owner().getMultiReferenceFeature());
			assertEquals("Class With Name Resource candidate", fixture.field().getLabel().getText());
		});
	}

	@Test
	public void leavesBindingUnchangedWhenDialogIsCancelled() {
		withReferenceField(fixture -> {
			var initial = fixture.customCandidate();
			fixture.owner().getMultiReferenceFeature().add(initial);

			openDialog(fixture.field(), shell -> {
				addChoice(shell, fixture.candidate());
				pressDialogButton(shell, "Cancel");
			});

			assertEquals(1, fixture.owner().getMultiReferenceFeature().size());
			assertSame(initial, fixture.owner().getMultiReferenceFeature().getFirst());
		});
	}

	private void openDialog(MultipleFeatureControl field, Consumer<Shell> interact) {
		runWithExpectedDialog(getShell(), 5000, () -> pressButton(field.getButton()),
				"Select -- Class For Controls", interact);
	}

	private void withReferenceField(Consumer<ReferenceField> test) {
		syncExecInRealm(() -> {
			var injector = createInjector(new EmfParsleyJavaGuiceModule() {
				@Override
				public Class<? extends ProposalCreator> bindProposalCreator() {
					return AdditionalReferenceProposals.class;
				}
			});
			var resource = fixtures.createResourceInResouceSet();
			var owner = fixtures.getClassForControlsInstance();
			resource.getContents().add(owner);
			var candidate = fixtures.createClassWithName(resource, "Resource candidate");
			var toolkit = new FormToolkit(getDisplay());
			var factory = injector.getInstance(FormControlFactory.class);
			try {
				factory.init(null, owner, getShell(), toolkit);
				var field = (MultipleFeatureControl) factory.create(CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE);
				getShell().open();
				var proposals = (AdditionalReferenceProposals) injector.getInstance(ProposalCreator.class);
				test.accept(new ReferenceField(owner, candidate, proposals.customCandidate, field));
			} finally {
				factory.dispose();
				toolkit.dispose();
			}
			return null;
		});
	}

	private record ReferenceField(ClassForControls owner, ClassWithName candidate, ClassWithName customCandidate,
			MultipleFeatureControl field) {
	}

	/**
	 * Adds one choice through Parsley's feature-specific proposal dispatch.
	 *
	 * @author Lorenzo Bettini
	 */
	@com.google.inject.Singleton
	public static class AdditionalReferenceProposals extends ProposalCreator {
		private final ClassWithName customCandidate = TestmodelsFactory.eINSTANCE.createClassWithName();

		public List<?> proposals_ClassForControls_multiReferenceFeature(ClassForControls owner,
				EStructuralFeature feature) {
			retrieveResource(owner);
			customCandidate.setName("Custom candidate");
			var values = defaultProposals(feature);
			values.add(customCandidate);
			return values;
		}
	}
}
