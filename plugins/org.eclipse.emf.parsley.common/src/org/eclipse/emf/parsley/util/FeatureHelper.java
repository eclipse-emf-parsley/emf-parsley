/*******************************************************************************
 * Copyright (c) 2015, 2026 RCP Vision (http://www.rcp-vision.com) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * Francesco Guidieri, Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.util;

import org.eclipse.emf.ecore.EClassifier;
import org.eclipse.emf.ecore.EDataType;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.EcorePackage;
import org.eclipse.emf.ecore.impl.EEnumImpl;

/**
 * Some helper methods for {@link EStructuralFeature}.
 *
 * @author Francesco Guidieri - initial API and implementation
 */
public class FeatureHelper {

	/**
	 * Whether the {@link EStructuralFeature} is considered as editable. The
	 * default behavior is not to consider as editable a derived feature, an
	 * unchangeable feature or any data type which is not serializable.
	 *
	 * @param f
	 * @return
	 */
	public boolean isEditable(EStructuralFeature f) {
		return !f.isDerived() &&
				f.isChangeable() &&
				!isNotSerializableDataType(f);
	}

	private boolean isNotSerializableDataType(EStructuralFeature f) {
		return f.getEType() instanceof EDataType &&
				!((EDataType) f.getEType()).isSerializable();
	}

	public boolean isBooleanFeature(EStructuralFeature feature) {
		return isBooleanEType(feature) || isBooleanDataType(feature);
	}

	private boolean isBooleanEType(EStructuralFeature feature) {
		EClassifier eType = feature.getEType();
		return eType.equals(EcorePackage.Literals.EBOOLEAN) || eType.equals(EcorePackage.Literals.EBOOLEAN_OBJECT);
	}

	private boolean isBooleanDataType(EStructuralFeature feature) {
		Class<?> instanceClass = feature.getEType().getInstanceClass();
		return feature.getEType() instanceof EDataType
				&& (instanceClass == Boolean.class
					|| instanceClass == Boolean.TYPE);
	}

	public boolean hasPredefinedProposals(EStructuralFeature feature) {
		return feature instanceof EReference || isEnum(feature);
	}

	public boolean isEnum(EStructuralFeature feature) {
		return feature.getEType() instanceof EEnumImpl;
	}

}
