/**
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
 */
package org.eclipse.emf.parsley.dsl.jvmmodel;

import static org.eclipse.xtext.EcoreUtil2.getContainerOfType;

import java.beans.Introspector;
import java.util.List;

import org.eclipse.emf.parsley.dsl.model.PartSpecification;
import org.eclipse.emf.parsley.dsl.model.PartsSpecifications;
import org.eclipse.xtext.naming.IQualifiedNameProvider;

import com.google.inject.Inject;

/**
 * @author Lorenzo Bettini
 */
public class EmfParsleyDslGeneratorUtils {
	@Inject
	private IQualifiedNameProvider qualifiedNameProvider;

	public String getPropertyNameForGetterSetterMethod(final String opName) {
		if (opName.startsWith("get") && opName.length() > 3 && Character.isUpperCase(opName.charAt(3))) {
			return Introspector.decapitalize(opName.substring(3));
		}
		if (opName.startsWith("is") && opName.length() > 2 && Character.isUpperCase(opName.charAt(2))) {
			return Introspector.decapitalize(opName.substring(2));
		}
		return opName;
	}

	public String executableExtensionFactoryQN(final org.eclipse.emf.parsley.dsl.model.Module element) {
		String name = qualifiedNameProvider.getFullyQualifiedName(element).toString();
		return name + "." + EmfParsleyDslNaming.buildClassNameFromProject(name)
				+ "ExecutableExtensionFactory";
	}

	public String executableExtensionFactoryQN(final PartSpecification element) {
		return executableExtensionFactoryQN(
				getContainerOfType(element,
						org.eclipse.emf.parsley.dsl.model.Module.class));
	}

	public boolean shouldGenerateExtensions(final org.eclipse.emf.parsley.dsl.model.Module module) {
		PartsSpecifications partsSpecifications = null;
		if (module != null) {
			partsSpecifications = module.getPartsSpecifications();
		}
		List<PartSpecification> parts = null;
		if (partsSpecifications != null) {
			parts = partsSpecifications.getParts();
		}
		return parts != null && !parts.isEmpty();
	}
}
