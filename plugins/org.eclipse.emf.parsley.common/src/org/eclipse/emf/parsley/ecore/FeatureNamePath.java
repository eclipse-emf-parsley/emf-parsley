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

package org.eclipse.emf.parsley.ecore;

import java.util.List;

/**
 * @author Lorenzo Bettini
 *
 */
public class FeatureNamePath {

	String featureName;

	List<FeatureNamePath> paths;

	public FeatureNamePath(String featureName) {
		super();
		this.featureName = featureName;
	}

	public FeatureNamePath(String featureName, List<FeatureNamePath> paths) {
		super();
		this.featureName = featureName;
		this.paths = paths;
	}

	public String getFeatureName() {
		return featureName;
	}

	public List<FeatureNamePath> getPaths() {
		return paths;
	}

}
