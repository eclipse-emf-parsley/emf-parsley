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
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views.library;


import org.eclipse.emf.parsley.EmfParsleyGuiceModule;
import org.eclipse.emf.parsley.composite.FormControlFactory;
import org.eclipse.emf.parsley.composite.ProposalCreator;
import org.eclipse.emf.parsley.config.Configurator;
import org.eclipse.emf.parsley.resource.ResourceManager;
import org.eclipse.emf.parsley.ui.provider.FeatureCaptionProvider;
import org.eclipse.emf.parsley.ui.provider.FeaturesProvider;
import org.eclipse.emf.parsley.ui.provider.FormFeatureCaptionProvider;
import org.eclipse.emf.parsley.ui.provider.TableColumnLabelProvider;
import org.eclipse.emf.parsley.ui.provider.TableFeaturesProvider;
import org.eclipse.jface.viewers.ILabelProvider;
import org.eclipse.ui.plugin.AbstractUIPlugin;

/**
 * Supplies the Library labels, forms, and resource defaults for the fixture views.
 *
 * @author Lorenzo Bettini
 */
public class LibrarySaveableViewModule extends EmfParsleyGuiceModule {

	/**
	 * Creates the fixture module for use by a workbench extension factory.
	 *
	 * @param plugin the active plug-in owning the injector
	 */
	public LibrarySaveableViewModule(AbstractUIPlugin plugin) {
		super(plugin);
	}

	@Override
	public Class<? extends Configurator> bindConfigurator() {
		return LibrarySaveableViewConfigurator.class;
	}

	@Override
	public Class<? extends ILabelProvider> bindILabelProvider() {
		return CustomLibraryLabelProvider.class;
	}

	@Override
	public Class<? extends FeatureCaptionProvider> bindFeatureCaptionProvider() {
		return CustomLibraryFeatureCaptionProvider.class;
	}

	@Override
	public Class<? extends FormFeatureCaptionProvider> bindFormFeatureCaptionProvider() {
		return CustomLibraryFormFeatureCaptionProvider.class;
	}

	@Override
	public Class<? extends FormControlFactory> bindFormControlFactory() {
		return CustomLibraryFormControlFactory.class;
	}

	@Override
	public Class<? extends ProposalCreator> bindProposalCreator() {
		return CustomLibraryProposalCreator.class;
	}

	@Override
	public Class<? extends TableColumnLabelProvider> bindTableColumnLabelProvider() {
		return CustomLibraryTableColumnLabelProvider.class;
	}

	@Override
	public Class<? extends ResourceManager> bindResourceManager() {
		return TestLibraryResourceManager.class;
	}

	@Override
	public Class<? extends FeaturesProvider> bindFeaturesProvider() {
		return TestFeaturesProvider.class;
	}

	@Override
	public Class<? extends TableFeaturesProvider> bindTableFeaturesProvider() {
		return TestTableFeaturesProvider.class;
	}
}
