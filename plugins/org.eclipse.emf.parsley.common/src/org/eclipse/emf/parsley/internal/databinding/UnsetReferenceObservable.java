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

import org.eclipse.core.databinding.observable.value.DecoratingObservableValue;
import org.eclipse.core.databinding.observable.value.IObservableValue;
import org.eclipse.core.runtime.Assert;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.edit.command.SetCommand;

/**
 * Observes a single-valued reference that is set without an editing domain, and
 * unsets it when the value is {@link SetCommand#UNSET_VALUE}.
 *
 * With an editing domain, {@link SetCommand} interprets that value. An EMF
 * observable without an editing domain would pass it to the object as if it were
 * the referenced object.
 *
 * Like any other write, unsetting must be done in the realm of this observable,
 * before it is disposed. Otherwise it fails and the object is not changed.
 *
 * @author Lorenzo Bettini
 *
 * @noextend This class is not intended to be subclassed by clients.
 * @noinstantiate This class is not intended to be instantiated by clients.
 */
// java:S2160: the inherited equality compares the decorated observables, which
// already represent the object and the reference stored in the fields
@SuppressWarnings("java:S2160")
public class UnsetReferenceObservable extends DecoratingObservableValue<Object> {

	private final EObject object;

	private final EReference reference;

	/**
	 * @param decorated the EMF observable of the reference, disposed with this one
	 * @param object    the observed object
	 * @param reference the observed single-valued reference
	 */
	public UnsetReferenceObservable(IObservableValue<Object> decorated, EObject object, EReference reference) {
		super(decorated, true);
		this.object = object;
		this.reference = reference;
	}

	@Override
	public void setValue(Object value) {
		if (value == SetCommand.UNSET_VALUE) {
			checkRealm();
			Assert.isTrue(!isDisposed(), "This observable is disposed");
			object.eUnset(reference);
		} else {
			super.setValue(value);
		}
	}
}
