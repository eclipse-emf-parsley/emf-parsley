/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.cdo;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;

import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.cdo.eresource.CDOResource;
import org.eclipse.emf.cdo.transaction.CDOTransaction;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.URIConverter;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.parsley.resource.ResourceSaveStrategy;
import org.eclipse.net4j.util.transaction.TransactionException;

/**
 * Saves a CDO domain through one representative resource per transaction.
 *
 * @author Lorenzo Bettini
 */
public class CDOResourceSaveStrategy extends ResourceSaveStrategy {
	@Override
	public boolean saveEditingDomain(EditingDomain domain, Resource primary, IProgressMonitor monitor)
			throws IOException {
		if (monitor != null && monitor.isCanceled()) {
			return false;
		}
		for (var resource : transactionResources(domain, primary)) {
			try {
				if ((monitor != null && monitor.isCanceled()) || !save(resource)) {
					return false;
				}
			} catch (TransactionException e) {
				throw new IOException("Cannot commit the CDO transaction for " + resource.getURI(), e);
			}
		}
		return monitor == null || !monitor.isCanceled();
	}

	private static List<CDOResource> transactionResources(EditingDomain domain, Resource primary)
			throws IOException {
		var resourceSet = domain.getResourceSet();
		if (!(primary instanceof CDOResource cdoPrimary)
				|| primary.getResourceSet() != resourceSet
				|| !(cdoPrimary.cdoView() instanceof CDOTransaction primaryTransaction)
				|| primaryTransaction.isClosed() || domain.isReadOnly(primary)) {
			throw new IOException("The primary CDO resource has no writable transaction: " + primary);
		}
		var transactions = Collections.newSetFromMap(new IdentityHashMap<CDOTransaction, Boolean>());
		var dirtyTransactions = Collections.newSetFromMap(new IdentityHashMap<CDOTransaction, Boolean>());
		var resources = new ArrayList<CDOResource>();
		checkResourceOwner(domain, primary);
		transactions.add(primaryTransaction);
		resources.add(cdoPrimary);

		for (var resource : List.copyOf(resourceSet.getResources())) {
			if (resource instanceof CDOResource cdoResource) {
				if (cdoResource.cdoView() instanceof CDOTransaction transaction && !transaction.isClosed()
						&& transaction.isDirty()) {
					checkResourceOwner(domain, resource);
					dirtyTransactions.add(transaction);
					if (!transactions.contains(transaction) && !domain.isReadOnly(resource)) {
						transactions.add(transaction);
						resources.add(cdoResource);
					}
				}
			} else if (isOtherWritableResource(domain, resource)) {
				throw new IOException("The CDO editing domain requires an explicit save strategy for " + resource.getURI());
			}
		}
		if (!transactions.containsAll(dirtyTransactions)) {
			throw new IOException("A dirty CDO transaction has no writable resource in the editing domain");
		}
		if (resources.size() > 1) {
			var owner = resourceSet instanceof IEditingDomainProvider provider ? provider
					: (IEditingDomainProvider) EcoreUtil.getExistingAdapter(resourceSet, IEditingDomainProvider.class);
			if (owner == null || owner.getEditingDomain().getCommandStack() != domain.getCommandStack()) {
				throw new IOException("The CDO editing domain requires an explicit transaction save scope");
			}
		}
		return resources;
	}

	private static void checkResourceOwner(EditingDomain domain, Resource resource) throws IOException {
		var owner = (IEditingDomainProvider) EcoreUtil.getExistingAdapter(resource, IEditingDomainProvider.class);
		if (owner != null && owner.getEditingDomain().getCommandStack() != domain.getCommandStack()) {
			throw new IOException("Another command stack owns the CDO resource: " + resource.getURI());
		}
	}

	private static boolean isOtherWritableResource(EditingDomain domain, Resource resource) {
		var uri = resource.getURI();
		if (uri == null) {
			return false;
		}
		var converter = domain.getResourceSet().getURIConverter();
		var normalized = converter.normalize(uri);
		if (!resource.isLoaded() || uri.isPlatformPlugin() || normalized.isPlatformPlugin()
				|| normalized.isArchive() || domain.isReadOnly(resource)) {
			return resource.isModified();
		}
		return !(normalized.isPlatformResource() || normalized.isFile() && !normalized.isRelative())
				|| !resource.getContents().isEmpty() || resource.getTimeStamp() != URIConverter.NULL_TIME_STAMP
				|| converter.exists(uri, null);
	}
}
