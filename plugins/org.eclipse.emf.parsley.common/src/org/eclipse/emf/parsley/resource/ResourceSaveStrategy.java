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
 * Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.resource;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;

import com.google.inject.Inject;

/**
 * Strategy for saving a {@link Resource}
 *
 * @author Lorenzo Bettini
 *
 */
public class ResourceSaveStrategy {

	@Inject
	private ResourceManager resourceManager;

	/**
	 * Simply delegates saving to the {@link ResourceManager}.
	 *
	 * @param resource the resource to persist
	 * @return whether the resource was saved
	 * @throws IOException if the write fails
	 */
	public boolean save(Resource resource) throws IOException {
		return resourceManager.save(resource);
	}

	/**
	 * Persists the unit represented by the editing domain's command stack on the
	 * caller's UI thread. The default assumes that the domain owns its writable
	 * file and workspace resources and that the same save strategy applies to each.
	 * It calls {@link #save(Resource)} for the primary resource and each eligible
	 * secondary resource. A custom persistence unit can override this method.
	 * Implementations must leave the command-stack save point to the caller.
	 * A refusal, cancellation or error can follow successful individual writes.
	 *
	 * @param domain the editing domain being saved
	 * @param primary the view's primary resource
	 * @param monitor the enclosing save monitor, or {@code null}
	 * @return whether the entire persistence unit was successfully saved
	 * @throws IOException if the scope cannot be saved or a required write fails
	 */
	public boolean saveEditingDomain(EditingDomain domain, Resource primary, IProgressMonitor monitor)
			throws IOException {
		if (monitor != null && monitor.isCanceled()) {
			return false;
		}
		for (var resource : resourcesToSave(domain, primary)) {
			if ((monitor != null && monitor.isCanceled()) || !save(resource)) {
				return false;
			}
		}
		return monitor == null || !monitor.isCanceled();
	}

	private static List<Resource> resourcesToSave(EditingDomain domain, Resource primary) throws IOException {
		var resourceSet = domain.getResourceSet();
		if (primary == null || primary.getResourceSet() != resourceSet
				|| primary.getURI() != null && domain.isReadOnly(primary)) {
			throw new IOException("The primary resource is unavailable or read-only: " + primary);
		}
		checkResourceOwner(domain, primary);
		var converter = resourceSet.getURIConverter();
		if (!primary.isLoaded() && wasPersisted(primary, converter)) {
			throw new IOException("The primary resource is unloaded: " + primary.getURI());
		}
		var primaryURI = normalize(primary, converter);
		var targets = new HashSet<URI>();
		targets.add(primaryURI);
		var resources = new ArrayList<Resource>();
		resources.add(primary);
		for (var resource : List.copyOf(resourceSet.getResources())) {
			if (resource == primary || resource.getURI() == null) {
				continue;
			}
			var uri = normalize(resource, converter);
			if (!resource.isLoaded() || resource.getURI().isPlatformPlugin() || uri.isPlatformPlugin()
					|| uri.isArchive() || domain.isReadOnly(resource)) {
				if (resource.isModified()) {
					throw new IOException("A modified resource is unavailable or read-only: " + uri);
				}
				continue;
			}
			if (!isFileOrWorkspace(uri)) {
				throw new IOException("No domain save strategy for writable resource: " + uri);
			}
			if (resource.getContents().isEmpty() && !wasPersisted(resource, converter)) {
				continue;
			}
			if (!resource.getErrors().isEmpty()) {
				throw new IOException("The resource has load errors: " + uri);
			}
			checkResourceOwner(domain, resource);
			if (!targets.add(uri)) {
				throw new IOException("Multiple resources have the same save target: " + uri);
			}
			resources.add(resource);
		}
		if (resources.size() > 1) {
			var owner = resourceSet instanceof IEditingDomainProvider provider ? provider
					: (IEditingDomainProvider) EcoreUtil.getExistingAdapter(resourceSet, IEditingDomainProvider.class);
			if (!isFileOrWorkspace(primaryURI) || owner == null
					|| owner.getEditingDomain().getCommandStack() != domain.getCommandStack()) {
				throw new IOException("The editing domain requires an explicit save strategy for " + primary.getURI());
			}
		}
		return resources;
	}

	private static void checkResourceOwner(EditingDomain domain, Resource resource) throws IOException {
		var owner = (IEditingDomainProvider) EcoreUtil.getExistingAdapter(resource, IEditingDomainProvider.class);
		if (owner != null && owner.getEditingDomain().getCommandStack() != domain.getCommandStack()) {
			throw new IOException("Another command stack owns the resource: " + resource.getURI());
		}
	}

	private static URI normalize(Resource resource, URIConverter converter) {
		return resource.getURI() == null ? null : converter.normalize(resource.getURI());
	}

	private static boolean isFileOrWorkspace(URI uri) {
		return uri != null && (uri.isPlatformResource() || uri.isFile() && !uri.isRelative());
	}

	private static boolean wasPersisted(Resource resource, URIConverter converter) {
		return resource.getTimeStamp() != URIConverter.NULL_TIME_STAMP
				|| resource.getURI() != null && converter.exists(resource.getURI(), null);
	}
}
