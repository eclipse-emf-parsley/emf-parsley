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
 *     Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.internal.editors.util;

import java.util.function.Consumer;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.util.EContentAdapter;

/**
 * Observes the resources of the resource set it is added to, but not their
 * contents, and reports a resource whenever its loaded state, errors or
 * warnings change. Resources added to the resource set are observed. A resource
 * is reported as no longer observed when it is removed from the resource set or
 * the adapter is removed; unloading a resource does not stop its observation.
 *
 * @author Lorenzo Bettini - initial API and implementation
 *
 */
public class ProblemIndicationEContentAdapter extends EContentAdapter {

	private final Consumer<Resource> problemsChanged;
	private final Consumer<Resource> observationStopped;

	/**
	 * @param problemsChanged receives each resource whose problems may have
	 *        changed, on the thread that notifies the change
	 * @param observationStopped receives each resource that is no longer
	 *        observed, on the thread that removes the resource or the adapter
	 */
	public ProblemIndicationEContentAdapter(Consumer<Resource> problemsChanged,
			Consumer<Resource> observationStopped) {
		this.problemsChanged = problemsChanged;
		this.observationStopped = observationStopped;
	}

	@Override
	public void notifyChanged(Notification notification) {
		if (notification.getNotifier() instanceof Resource resource) {
			switch (notification.getFeatureID(Resource.class)) {
			case Resource.RESOURCE__IS_LOADED, Resource.RESOURCE__ERRORS, Resource.RESOURCE__WARNINGS:
				problemsChanged.accept(resource);
				break;
			default:
				break;
			}
		} else {
			super.notifyChanged(notification);
		}
	}

	@Override
	protected void setTarget(Resource target) {
		basicSetTarget(target);
	}

	@Override
	protected void unsetTarget(Resource target) {
		basicUnsetTarget(target);
		observationStopped.accept(target);
	}
}
