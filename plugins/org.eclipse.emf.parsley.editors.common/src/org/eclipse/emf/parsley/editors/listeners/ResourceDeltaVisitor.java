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
package org.eclipse.emf.parsley.editors.listeners;

import java.util.ArrayList;
import java.util.Collection;

import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.IResourceDeltaVisitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;

/**
 * Collects the resources of a resource set whose workspace files were changed
 * or removed, ignoring marker-only changes and the changes due to recorded
 * saves. Use a new instance for each resource change event.
 *
 * Extracted and adapted from EmfAbstractEditor
 *
 * @author Lorenzo Bettini
 *
 */
public class ResourceDeltaVisitor implements IResourceDeltaVisitor {
	protected ResourceSet resourceSet;

	protected Collection<Resource> savedResources;

	protected Collection<Resource> changedResources = new ArrayList<>();

	protected Collection<Resource> removedResources = new ArrayList<>();

	/**
	 * Call before visiting a delta.
	 *
	 * @param resourceSet the resources to look for; no resource is loaded into it
	 * @param savedResources the resources recorded as saved by the caller, modified
	 *        in place: a record is removed when its file is found changed
	 */
	public void init(ResourceSet resourceSet,
			Collection<Resource> savedResources) {
		this.resourceSet = resourceSet;
		this.savedResources = savedResources;
	}

	@Override
	public boolean visit(IResourceDelta delta) {
		if (delta.getResource().getType() == IResource.FILE && deltaShouldBeHandled(delta)) {
			// see whether it's a resource of our resource set
			Resource resource = resourceSet.getResource(URI
					.createPlatformResourceURI(delta.getFullPath()
							.toString(), true), false);
			if (resource != null) {
				if (delta.getKind() == IResourceDelta.REMOVED) {
					removedResources.add(resource);
				} else if (!consumeOwnSave(delta, resource)) {
					changedResources.add(resource);
				}
			}
		}

		return true;
	}

	/**
	 * A recorded save explains the change only if the file still has the time
	 * stamp of that save. The record can outlive its save, for example when the
	 * save created the file, and must not hide a later external change.
	 */
	private boolean consumeOwnSave(IResourceDelta delta, Resource resource) {
		return savedResources.remove(resource)
				&& delta.getResource().getLocalTimeStamp() == resource.getTimeStamp();
	}

	private boolean deltaShouldBeHandled(IResourceDelta delta) {
		return delta.getKind() == IResourceDelta.REMOVED
				|| delta.getKind() == IResourceDelta.CHANGED
				&& delta.getFlags() != IResourceDelta.MARKERS;
	}

	/**
	 * @return the live collection of the resources whose files were changed by
	 *         something other than a recorded save
	 */
	public Collection<Resource> getChangedResources() {
		return changedResources;
	}

	/**
	 * @return the live collection of the resources whose files were removed
	 */
	public Collection<Resource> getRemovedResources() {
		return removedResources;
	}
}