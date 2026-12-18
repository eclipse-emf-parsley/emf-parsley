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
 * Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.dsl.ui.tests;

import org.eclipse.emf.parsley.dsl.ui.internal.DslActivator;
import org.eclipse.xtext.testing.InjectWith;
import org.eclipse.xtext.testing.XtextRunner;
import org.eclipse.xtext.ui.editor.outline.IOutlineNode;
import org.eclipse.xtext.ui.testing.AbstractOutlineTest;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Lorenzo Bettini
 */
@RunWith(XtextRunner.class)
@InjectWith(EmfParsleyDslUiInjectorProvider.class)
public class EmfParsleyDslOutlineTest extends AbstractOutlineTest {

	@Override
	protected String getEditorId() {
		return DslActivator.ORG_ECLIPSE_EMF_PARSLEY_DSL_EMFPARSLEYDSL;
	}

	/**
	 * We must make sure to get rid of "\r" because in Windows
	 * Java text blocks do not contain "\r" and the comparison would fail.
	 */
	@Override
	protected String outlineStringRepresentation(IOutlineNode node) {
		return super.outlineStringRepresentation(node).replace("\r", "");
	}

	@Test
	public void testOutlineOfParsleyDslFile() throws Exception {
		assertAllLabels(
			"""
			import my.proj.ProjTreeFormView
			import org.eclipse.emf.parsley.edit.IEditingStrategy
			import org.eclipse.emf.parsley.edit.UndoableEditingStrategy

			/* my.proj EMF Parsley Dsl Module file */
			module my.proj {
				
				parts {
					viewpart my.proj {
						viewname "Proj"
						viewclass ProjTreeFormView
					}
				}
				
				bindings {
					type IEditingStrategy -> UndoableEditingStrategy
				}

				labelProvider {
					text {
						
					}
				}

				configurator {
					eClass {
						
					}
				}

				dialogControlFactory {
					control {
						
					}
				}

				dialogFeatureCaptionProvider {
					label {
						
					}
				}

				featureCaptionProvider {
					text {
						
					}
				}

				featuresProvider {
					features {
						
					}
				}

				formControlFactory {
					control {
						
					}
				}

				formFeatureCaptionProvider {
					label {
						
					}
				}

				proposals {
					
				}

				resourceManager {
					initializeResource {
						
					}
				}

				tableFeaturesProvider {
					features {
						
					}
				}

				tableLabelProvider {
					text {
						
					}
				}

				viewerContentProvider {
					elements {
						
					}
				}

				tableViewerContentProvider {
					elements {
						
					}
				}

				menuBuilder {
					menus {
						
					}
				}
			}
			""",
			"""
			my.proj
			  parts
			  bindings
			  labelProvider
			  configurator
			  dialogControlFactory
			  dialogFeatureCaptionProvider
			  featureCaptionProvider
			  featuresProvider
			  formControlFactory
			  formFeatureCaptionProvider
			  proposals
			  resourceManager
			  tableFeaturesProvider
			  tableLabelProvider
			  viewerContentProvider
			  tableViewerContentProvider
			  menuBuilder
			"""
		);
	}
}
