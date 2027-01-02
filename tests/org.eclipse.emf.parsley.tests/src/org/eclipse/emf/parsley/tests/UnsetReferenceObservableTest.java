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

import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.core.databinding.observable.value.IObservableValue;
import org.eclipse.core.runtime.AssertionFailedException;
import org.eclipse.emf.databinding.EMFProperties;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.internal.databinding.UnsetReferenceObservable;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForControls;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsFactory;
import org.junit.Before;
import org.junit.Test;

/**
 * Checks that unsetting a reference follows the contract of other observable writes.
 *
 * @author Lorenzo Bettini
 */
public class UnsetReferenceObservableTest {

	private final SwitchableRealm realm = new SwitchableRealm();
	private ClassForControls owner;
	private ClassWithName referenced;
	private IObservableValue<Object> decorated;
	private UnsetReferenceObservable observable;

	@Before
	@SuppressWarnings("unchecked")
	public void observeReference() {
		owner = TestmodelsFactory.eINSTANCE.createClassForControls();
		referenced = TestmodelsFactory.eINSTANCE.createClassWithName();
		owner.setReferenceToClassWithName(referenced);
		decorated = EMFProperties.value(CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME).observe(realm, owner);
		observable = new UnsetReferenceObservable(decorated, owner, CLASS_FOR_CONTROLS__REFERENCE_TO_CLASS_WITH_NAME);
	}

	@Test
	public void unsetsReferenceInItsRealm() {
		observable.setValue(SetCommand.UNSET_VALUE);

		assertNull(owner.getReferenceToClassWithName());
	}

	@Test
	public void rejectsUnsetOutsideItsRealm() {
		realm.current = false;

		assertThrows(AssertionFailedException.class, () -> observable.setValue(SetCommand.UNSET_VALUE));

		assertSame(referenced, owner.getReferenceToClassWithName());
	}

	@Test
	public void disposesDecoratedObservable() {
		observable.dispose();

		assertTrue(decorated.isDisposed());
	}

	private static class SwitchableRealm extends Realm {
		private boolean current = true;

		@Override
		public boolean isCurrent() {
			return current;
		}
	}
}
