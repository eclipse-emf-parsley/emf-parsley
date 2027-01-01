/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * Portions adapted from the EMF generated editor,
 * Copyright (c) 2002 IBM Corporation and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   IBM - Initial API and implementation
 *   Lorenzo Bettini - extracted from EmfAbstractEditor
 *******************************************************************************/
package org.eclipse.emf.parsley.internal.editors.util;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.domain.EditingDomain;

/**
 * Decides how an editor persists the resources of its editing domain, as EMF's
 * generated editors do: with which options, which resources, and whether saving
 * one of them changed its time stamp. It holds no state; the caller iterates
 * over the resources and handles the outcome of each save.
 *
 * @author Lorenzo Bettini
 */
public final class ResourcePersistence {

	private ResourcePersistence() {
		// only static methods
	}

	/**
	 * Returns the default save options, which write a resource only if its
	 * serialization differs from the persisted contents.
	 *
	 * @return a new map, which the caller can modify
	 */
	public static Map<Object, Object> saveOptions() {
		Map<Object, Object> saveOptions = new HashMap<>();
		saveOptions.put(Resource.OPTION_SAVE_ONLY_IF_CHANGED, Resource.OPTION_SAVE_ONLY_IF_CHANGED_MEMORY_BUFFER);
		return saveOptions;
	}

	/**
	 * Returns whether a resource is to be saved. A resource that is read-only in
	 * the editing domain is not. An empty resource is saved only if it is the
	 * first one or it was already persisted, so that an empty resource created
	 * for a missing file does not create that file.
	 *
	 * @param resource the resource to check
	 * @param first whether no resource has been selected yet by the current save
	 * @param editingDomain the editing domain that knows the read-only resources
	 * @param persisted tells whether a resource was already persisted, evaluated
	 *        only for an empty resource that is not the first one
	 * @return whether the resource is to be saved
	 */
	public static boolean shouldSave(Resource resource, boolean first, EditingDomain editingDomain,
			Predicate<Resource> persisted) {
		return (first || !resource.getContents().isEmpty() || persisted.test(resource))
				&& !editingDomain.isReadOnly(resource);
	}

	/**
	 * Saves a resource.
	 *
	 * @param resource the resource to save
	 * @param saveOptions the save options
	 * @return whether the time stamp of the resource changed; {@code false} does not
	 *         imply that nothing was written, because the time stamp can have a
	 *         coarse resolution
	 * @throws IOException if the resource cannot be saved
	 */
	public static boolean save(Resource resource, Map<?, ?> saveOptions) throws IOException {
		long timeStamp = resource.getTimeStamp();
		resource.save(saveOptions);
		return resource.getTimeStamp() != timeStamp;
	}
}
