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
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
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
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.inject.Injector;

/**
 * Exercises how a bound many-valued field interacts with the EMF feature editor dialog.
 *
 * @author Lorenzo Bettini
 */
public class MultipleFeatureControlTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	private FormControlFactory factory;
	private ClassForControls owner;
	private ClassWithName candidate;
	private ClassWithName customCandidate;
	private MultipleFeatureControl field;

	@Override
	protected Injector createInjector() {
		return createInjector(new EmfParsleyJavaGuiceModule() {
			@Override
			public Class<? extends ProposalCreator> bindProposalCreator() {
				return AdditionalReferenceProposals.class;
			}
		});
	}

	@Before
	public void createReferenceField() {
		var resource = fixtures.createResourceInResouceSet();
		owner = fixtures.getClassForControlsInstance();
		resource.getContents().add(owner);
		candidate = fixtures.createClassWithName(resource, "Resource candidate");
		factory = new FormControlFactory();
		initialize(factory, owner);
		field = (MultipleFeatureControl) createControl(factory, CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE);
		var proposals = (AdditionalReferenceProposals) getOrCreateInjector().getInstance(ProposalCreator.class);
		customCandidate = proposals.customCandidate;
	}

	@After
	public void disposeReferenceFieldFactory() {
		if (factory != null) {
			syncExecInRealm(() -> {
				try {
					factory.dispose();
				} finally {
					if (factory.getToolkit() != null) {
						factory.getToolkit().dispose();
					}
				}
				return null;
			});
		}
	}

	@Test
	public void offersDefaultAndCustomReferenceChoices() {
		syncExecInRealm(() -> {
			openDialog(shell -> {
				var choices = availableChoices(shell, candidate);
				assertEquals("Class With Name Custom candidate",
						assertAndGetUniqueItemByData(choices.getItems(), customCandidate).getText());
				pressDialogButton(shell, "Cancel");
			});
			return null;
		});
	}

	@Test
	public void publishesAcceptedDialogResultToBinding() {
		syncExecInRealm(() -> {
			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "OK");
			});

			assertEquals(List.of(candidate), owner.getMultiReferenceFeature());
			assertEquals("Class With Name Resource candidate", field.getLabel().getText());
			return null;
		});
	}

	@Test
	public void leavesBindingUnchangedWhenDialogIsCancelled() {
		syncExecInRealm(() -> {
			owner.getMultiReferenceFeature().add(customCandidate);

			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "Cancel");
			});

			assertEquals(1, owner.getMultiReferenceFeature().size());
			assertSame(customCandidate, owner.getMultiReferenceFeature().getFirst());
			return null;
		});
	}

	private void openDialog(Consumer<Shell> interact) {
		runWithExpectedDialog(getShell(), 5000, () -> pressButton(field.getButton()),
				"Select -- Class For Controls", interact);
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
