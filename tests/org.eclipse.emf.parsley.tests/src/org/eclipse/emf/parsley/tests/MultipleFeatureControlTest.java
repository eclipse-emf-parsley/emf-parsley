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
import static org.eclipse.emf.parsley.tests.FeatureEditorDialogTestSupport.assertAndGetAvailableChoices;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE;
import static org.junit.Assert.assertEquals;

import java.util.List;
import java.util.function.Consumer;

import org.eclipse.core.databinding.observable.value.IObservableValue;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.composite.DialogControlFactory;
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
 * Exercises how a bound many-valued field follows its model feature and interacts
 * with the EMF feature editor dialog.
 *
 * @author Lorenzo Bettini
 */
public class MultipleFeatureControlTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	private FormControlFactory factory;
	protected ClassForControls owner;
	protected ClassWithName candidate;
	protected ClassWithName customCandidate;
	protected MultipleFeatureControl field;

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
	public void createFactoryAndCandidates() {
		var resource = createResource();
		owner = fixtures.getClassForControlsInstance();
		resource.getContents().add(owner);
		candidate = fixtures.createClassWithName(resource, "Resource candidate");
		factory = new FormControlFactory();
		initialize(factory, owner);
		var proposals = (AdditionalReferenceProposals) getOrCreateInjector().getInstance(ProposalCreator.class);
		customCandidate = proposals.customCandidate;
		customCandidate.setName("Custom candidate");
	}

	@After
	public void disposeFactoryAndToolkit() {
		if (factory != null) {
			syncExecInRealmVoid(() -> {
				try {
					factory.dispose();
				} finally {
					if (factory.getToolkit() != null) {
						factory.getToolkit().dispose();
					}
				}
			});
		}
	}

	@Test
	public void offersDefaultAndCustomReferenceChoices() {
		syncExecInRealmVoid(() -> {
			createReferenceField();

			openDialog(shell -> {
				var choices = assertAndGetAvailableChoices(shell, candidate);
				assertEquals("Class With Name Custom candidate",
						assertAndGetUniqueItemByData(choices.getItems(), customCandidate).getText());
				pressDialogButton(shell, "Cancel");
			});
		});
	}

	@Test
	public void publishesAcceptedDialogResultToBinding() {
		syncExecInRealmVoid(() -> {
			createReferenceField();

			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "OK");
			});

			assertEquals(List.of(candidate), owner.getMultiReferenceFeature());
			assertEquals("Class With Name Resource candidate", field.getLabel().getText());
		});
	}

	@Test
	public void preservesExistingReferencesWhenAddingChoice() {
		syncExecInRealmVoid(() -> {
			owner.getMultiReferenceFeature().add(customCandidate);
			createReferenceField();
			assertEquals("Class With Name Custom candidate", field.getLabel().getText());

			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "OK");
			});

			assertEquals(List.of(customCandidate, candidate), owner.getMultiReferenceFeature());
			assertEquals("Class With Name Custom candidate, Class With Name Resource candidate",
					field.getLabel().getText());
		});
	}

	@Test
	public void leavesReferencesUnchangedWhenDialogIsCancelled() {
		syncExecInRealmVoid(() -> {
			owner.getMultiReferenceFeature().add(customCandidate);
			createReferenceField();
			assertEquals("Class With Name Custom candidate", field.getLabel().getText());

			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "Cancel");
			});

			assertEquals(List.of(customCandidate), owner.getMultiReferenceFeature());
			assertEquals("Class With Name Custom candidate", field.getLabel().getText());
		});
	}

	@Test
	public void updatesSummaryWhenModelReferenceIsAdded() {
		syncExecInRealmVoid(() -> {
			createReferenceField();

			owner.getMultiReferenceFeature().add(candidate);

			assertEquals("Class With Name Resource candidate", field.getLabel().getText());
		});
	}

	@Test
	public void updatesSummaryWhenModelReferenceIsRemoved() {
		syncExecInRealmVoid(() -> {
			owner.getMultiReferenceFeature().addAll(List.of(customCandidate, candidate));
			createReferenceField();

			owner.getMultiReferenceFeature().remove(customCandidate);

			assertEquals("Class With Name Resource candidate", field.getLabel().getText());
		});
	}

	@Test
	public void preservesReferencesAddedToModelAfterFieldCreation() {
		syncExecInRealmVoid(() -> {
			createReferenceField();
			owner.getMultiReferenceFeature().add(customCandidate);

			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "OK");
			});

			assertEquals(List.of(customCandidate, candidate), owner.getMultiReferenceFeature());
		});
	}

	@Test
	public void stopsObservingModelWhenFieldIsDisposed() {
		syncExecInRealmVoid(() -> {
			var adaptersBeforeBinding = List.copyOf(owner.eAdapters());
			createReferenceField();

			field.dispose();

			assertEquals(adaptersBeforeBinding, owner.eAdapters());
		});
	}

	@Test
	public void customObservableUpdatesSummaryAndPreservesModelReferences() {
		syncExecInRealmVoid(() -> {
			var observed = createReferenceFieldObservingAnotherObject();
			observed.getMultiReferenceFeature().add(customCandidate);
			assertEquals("Class With Name Custom candidate", field.getLabel().getText());

			openDialog(shell -> {
				addChoice(shell, candidate);
				pressDialogButton(shell, "OK");
			});

			assertEquals(List.of(customCandidate, candidate), observed.getMultiReferenceFeature());
			assertEquals(List.of(), owner.getMultiReferenceFeature());
		});
	}

	@Test
	public void customObservableStopsObservingModelWhenFieldIsDisposed() {
		syncExecInRealmVoid(() -> {
			var observed = createReferenceFieldObservingAnotherObject();

			field.dispose();

			assertEquals(List.of(), observed.eAdapters());
		});
	}

	protected Resource createResource() {
		return fixtures.createResourceInResouceSet();
	}

	protected void createReferenceField() {
		field = (MultipleFeatureControl) createControl(factory, CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE);
	}

	/**
	 * Creates the field for {@link #owner} with a custom <code>observe_</code> method
	 * that observes the same feature of another object.
	 *
	 * @return the observed object
	 */
	protected ClassForControls createReferenceFieldObservingAnotherObject() {
		var observed = TestmodelsFactory.eINSTANCE.createClassForControls();
		var customFactory = new AnotherObjectControlFactory(observed);
		initialize(customFactory, owner);
		field = (MultipleFeatureControl) createControl(customFactory, CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE);
		return observed;
	}

	protected void openDialog(Consumer<Shell> interact) {
		runWithExpectedDialog(getShell(), 5000, () -> pressButton(field.getButton()),
				"Select -- Class For Controls", interact);
	}

	/**
	 * Observes the multi reference feature of an object that is not the owner.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class AnotherObjectControlFactory extends DialogControlFactory {
		private final ClassForControls observed;

		AnotherObjectControlFactory(ClassForControls observed) {
			this.observed = observed;
		}

		public IObservableValue<?> observe_ClassForControls_multiReferenceFeature(EditingDomain domain,
				ClassForControls owner) {
			return createDefaultFeatureObservable(observed, CLASS_FOR_CONTROLS__MULTI_REFERENCE_FEATURE);
		}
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
			var values = defaultProposals(feature);
			values.add(customCandidate);
			return values;
		}
	}
}
