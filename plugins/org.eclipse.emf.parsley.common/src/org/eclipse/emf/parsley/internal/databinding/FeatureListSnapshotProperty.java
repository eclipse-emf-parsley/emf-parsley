/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.internal.databinding;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.core.databinding.observable.value.ValueDiff;
import org.eclipse.core.databinding.property.INativePropertyListener;
import org.eclipse.core.databinding.property.ISimplePropertyListener;
import org.eclipse.core.databinding.property.NativePropertyListener;
import org.eclipse.core.databinding.property.value.SimpleValueProperty;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.databinding.IEMFValueProperty;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EStructuralFeature;

/**
 * A value property for a many-valued feature, whose value is a copy of the
 * feature's list.
 *
 * The value of the EMF property is the live list of the object. Its observable
 * compares that list with itself after a change, and so never reports changes of
 * the contents. Copies make the old and the new contents comparable. Values are
 * still set through the EMF property, and so with a command if that property
 * uses an editing domain.
 *
 * @author Lorenzo Bettini
 *
 * @noextend This class is not intended to be subclassed by clients.
 * @noinstantiate This class is not intended to be instantiated by clients.
 */
public class FeatureListSnapshotProperty extends SimpleValueProperty<EObject, List<?>> {

	private final IEMFValueProperty featureProperty;

	/**
	 * @param featureProperty the EMF property of a many-valued feature
	 */
	public FeatureListSnapshotProperty(IEMFValueProperty featureProperty) {
		this.featureProperty = featureProperty;
	}

	@Override
	public Object getValueType() {
		return featureProperty.getValueType();
	}

	@SuppressWarnings("unchecked")
	@Override
	protected List<?> doGetValue(EObject source) {
		return new ArrayList<>((List<?>) featureProperty.getValue(source));
	}

	@SuppressWarnings("unchecked")
	@Override
	protected void doSetValue(EObject source, List<?> value) {
		featureProperty.setValue(source, value);
	}

	@Override
	public INativePropertyListener<EObject> adaptListener(
			ISimplePropertyListener<EObject, ValueDiff<? extends List<?>>> listener) {
		return new FeatureListener(listener);
	}

	private class FeatureListener extends NativePropertyListener<EObject, ValueDiff<? extends List<?>>> {

		private final EStructuralFeature feature = featureProperty.getStructuralFeature();

		private final Adapter adapter = new AdapterImpl() {
			@Override
			public void notifyChanged(Notification msg) {
				if (feature == msg.getFeature() && !msg.isTouch()) {
					fireChange((EObject) msg.getNotifier(), null);
				}
			}
		};

		FeatureListener(ISimplePropertyListener<EObject, ValueDiff<? extends List<?>>> listener) {
			super(FeatureListSnapshotProperty.this, listener);
		}

		@Override
		protected void doAddTo(EObject source) {
			source.eAdapters().add(adapter);
		}

		@Override
		protected void doRemoveFrom(EObject source) {
			source.eAdapters().remove(adapter);
		}
	}
}
