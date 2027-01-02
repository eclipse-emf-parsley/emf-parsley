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

import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ContentAssistTestUtils.acceptProposal;
import static org.eclipse.emf.parsley.junit4.ui.util.ContentAssistTestUtils.openContentAssist;
import static org.eclipse.emf.parsley.junit4.ui.util.ContentAssistTestUtils.proposalLabels;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__STRING_FEATURE;
import static org.junit.Assert.assertEquals;

import java.util.List;

import org.eclipse.emf.parsley.EmfParsleyJavaGuiceModule;
import org.eclipse.emf.parsley.composite.FormFactory;
import org.eclipse.emf.parsley.composite.ProposalCreator;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForControls;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Text;
import org.junit.Rule;
import org.junit.Test;

/**
 * Exercises the content assist popup of a form field with custom proposals.
 *
 * @author Lorenzo Bettini
 */
public class FormContentAssistTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	@Test
	public void acceptsProposalFromPopupIntoModel() {
		var injector = createInjector(new EmfParsleyJavaGuiceModule() {
			@Override
			public Class<? extends ProposalCreator> bindProposalCreator() {
				return StringFeatureProposals.class;
			}
		});
		var model = fixtures.getClassForControlsInstance();
		fixtures.createResourceInResouceSet().getContents().add(model);
		syncExecInRealmVoid(() -> {
			var form = injector.getInstance(FormFactory.class).createFormDetailComposite(getShell(), SWT.NONE);
			form.init(model);
			var text = assertAndGetBoundControl(form, Text.class, model, CLASS_FOR_CONTROLS__STRING_FEATURE);

			var popup = openContentAssist(text);
			assertEquals(List.of("First Proposal", "Second Proposal"), proposalLabels(popup));
			acceptProposal(popup, "Second Proposal");

			assertEquals("Second Proposal", text.getText());
			assertEquals("Second Proposal", model.getStringFeature());
		});
	}

	/**
	 * Supplies the proposals of the field under test.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class StringFeatureProposals extends ProposalCreator {
		public List<String> proposals_ClassForControls_stringFeature(ClassForControls object) {
			return List.of("First Proposal", "Second Proposal");
		}
	}
}
