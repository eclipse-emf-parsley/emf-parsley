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

import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.core.databinding.observable.value.IObservableValue;
import org.eclipse.core.runtime.AssertionFailedException;
import org.eclipse.emf.databinding.EMFProperties;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EReference;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.impl.DynamicEObjectImpl;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.parsley.internal.databinding.UnsetReferenceObservable;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsFactory;
import org.junit.Before;
import org.junit.Test;

/**
 * Checks that unsetting a reference follows the contract of other observable writes.
 * The reference is unsettable, to distinguish an explicit null from an unset value.
 *
 * @author Lorenzo Bettini
 */
public class UnsetReferenceObservableTest {

	private final SwitchableRealm realm = new SwitchableRealm();
	private final EReference reference = createUnsettableReference();
	private EObject owner;
	private ClassWithName referenced;
	private IObservableValue<Object> decorated;
	private UnsetReferenceObservable observable;

	@Before
	@SuppressWarnings("unchecked")
	public void observeReference() {
		owner = new DynamicEObjectImpl(reference.getEContainingClass());
		referenced = TestmodelsFactory.eINSTANCE.createClassWithName();
		owner.eSet(reference, referenced);
		decorated = EMFProperties.value(reference).observe(realm, owner);
		observable = new UnsetReferenceObservable(decorated, owner, reference);
	}

	@Test
	public void replacesReference() {
		var replacement = TestmodelsFactory.eINSTANCE.createClassWithName();

		observable.setValue(replacement);

		assertSame(replacement, owner.eGet(reference));
	}

	@Test
	public void keepsReferenceSetWhenValueIsNull() {
		observable.setValue(null);

		assertNull(owner.eGet(reference));
		assertTrue(owner.eIsSet(reference));
	}

	@Test
	public void unsetsReferenceInItsRealm() {
		observable.setValue(SetCommand.UNSET_VALUE);

		assertNull(owner.eGet(reference));
		assertFalse(owner.eIsSet(reference));
	}

	@Test
	public void rejectsUnsetOutsideItsRealm() {
		realm.current = false;

		assertThrows(AssertionFailedException.class, () -> observable.setValue(SetCommand.UNSET_VALUE));

		assertSame(referenced, owner.eGet(reference));
	}

	@Test
	public void disposesDecoratedObservable() {
		observable.dispose();

		assertTrue(decorated.isDisposed());
	}

	@Test
	public void rejectsUnsetAfterDisposal() {
		observable.dispose();

		assertThrows(AssertionFailedException.class, () -> observable.setValue(SetCommand.UNSET_VALUE));

		assertSame(referenced, owner.eGet(reference));
	}

	@Test
	public void rejectsUnsetAfterDisposalOfDecoratedObservable() {
		decorated.dispose();

		assertThrows(AssertionFailedException.class, () -> observable.setValue(SetCommand.UNSET_VALUE));

		assertSame(referenced, owner.eGet(reference));
	}

	private static EReference createUnsettableReference() {
		var unsettable = EcoreFactory.eINSTANCE.createEReference();
		unsettable.setName("unsettableReference");
		unsettable.setEType(CLASS_WITH_NAME);
		unsettable.setUnsettable(true);
		var ownerClass = EcoreFactory.eINSTANCE.createEClass();
		ownerClass.setName("UnsettableOwner");
		ownerClass.getEStructuralFeatures().add(unsettable);
		EcoreFactory.eINSTANCE.createEPackage().getEClassifiers().add(ownerClass);
		return unsettable;
	}

	private static class SwitchableRealm extends Realm {
		private boolean current = true;

		@Override
		public boolean isCurrent() {
			return current;
		}
	}
}
