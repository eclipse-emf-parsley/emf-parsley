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

import java.util.List;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.edit.provider.ItemProviderAdapter;

/**
 * Finds the observers that a form leaves on its model.
 *
 * @author Lorenzo Bettini
 */
final class ModelObserverTestSupport {

	private ModelObserverTestSupport() {
	}

	/**
	 * Returns the adapters of the object, except every {@link ItemProviderAdapter}.
	 *
	 * Item providers belong to the adapter factory of the label provider, and can
	 * outlive a form. An empty result therefore does not mean that the object has no
	 * adapters.
	 */
	static List<Adapter> modelObservers(EObject object) {
		return object.eAdapters().stream()
				.filter(adapter -> !(adapter instanceof ItemProviderAdapter))
				.toList();
	}
}
