/*******************************************************************************
 * Copyright (c) 2014, 2026 RCP Vision (http://www.rcp-vision.com) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyControlBasedTest;
import org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.junit.ComparisonFailure;
import org.junit.Test;

/**
 * Check that failures in control based tests are caught and reported, and other tests.
 *
 * @author Lorenzo Bettini
 */
public class ControlBasedTest extends AbstractEmfParsleyControlBasedTest {

	@Test
	public void testSyncExecInRealmSuccess() {
		var previous = Realm.getDefault();
		assertSame(DisplayRealm.getRealm(getDisplay()), syncExecInRealm(Realm::getDefault));
		assertSame(previous, syncExec(Realm::getDefault));
	}

	@Test
	public void testSyncExecInRealmWithException() {
		var throwable = assertThrows(AssertionError.class, () ->
			syncExecInRealm(() -> {
				throw new NullPointerException("intentional NPE");
			})
		);

		assertTrue(
				"The cause of the AssertionError should be a NullPointerException: "
						+ throwable.getCause(),
				throwable.getCause() instanceof NullPointerException);
	}

	@Test
	public void testSyncExecInRealmVoidSuccess() {
		var previous = syncExec(Realm::getDefault);
		var used = new AtomicReference<Realm>();
		syncExecInRealmVoid(() -> used.setPlain(Realm.getDefault()));
		assertSame(DisplayRealm.getRealm(getDisplay()), used.getPlain());
		assertSame(previous, syncExec(Realm::getDefault));
	}

	@Test
	public void testSyncExecInRealmVoidWithException() {
		var failure = new IllegalStateException("intentional failure");

		var throwable = assertThrows(AssertionError.class, () -> syncExecInRealmVoid(() -> {
			throw failure;
		}));

		assertSame(failure, throwable.getCause());
	}

	@Test
	public void testNotACheckboxIsDetected() {
		var button = syncExec(() -> new Button(getShell(), SWT.NONE));
		assertThrows(AssertionError.class, () -> assertCheckbox(button, false));
	}
	@Test
	public void checkboxChecksStyleAndSelection() {
		syncExecVoid(() -> {
			var checkbox = new Button(getShell(), SWT.CHECK);
			var pushButton = new Button(getShell(), SWT.PUSH);
			ControlAssertions.assertCheckbox(checkbox, false);
			checkbox.setSelection(true);
			assertCheckbox(checkbox, true);
			var selection = assertThrows(AssertionError.class,
					() -> ControlAssertions.assertCheckbox(checkbox, false));
			assertTrue(selection.getMessage(), selection.getMessage().contains("expected:<false>"));
			var style = assertThrows(AssertionError.class,
					() -> ControlAssertions.assertCheckbox(pushButton, false));
			assertTrue(style.getMessage(), style.getMessage().contains("not a checkbox"));
		});
	}

	@Test
	public void comboChecksOrderedItemsAndSelectionIndex() {
		syncExecVoid(() -> {
			var combo = new Combo(getShell(), SWT.READ_ONLY);
			combo.setItems("", "second", "third");
			ControlAssertions.assertCombo(combo, ", second, third", -1);
			combo.select(2);
			assertCombo(combo, ", second, third", 2);
			var items = assertThrows(ComparisonFailure.class,
					() -> ControlAssertions.assertCombo(combo, ", third, second", 2));
			assertEquals(", second, third", items.getActual());
			var selection = assertThrows(AssertionError.class,
					() -> ControlAssertions.assertCombo(combo, ", second, third", 1));
			assertTrue(selection.getMessage(), selection.getMessage().contains("expected:<1>"));
			assertTrue(selection.getMessage(), selection.getMessage().contains("but was:<2>"));
		});
	}

	@Test
	public void requiresOneLiveDescendantInScope() {
		var root = new Composite(getShell(), SWT.NONE);
		var nested = new Composite(root, SWT.NONE);
		var expected = new Button(nested, SWT.PUSH);
		new Button(getShell(), SWT.PUSH);
		assertSame(nested, assertAndGetUniqueDescendant(root, Composite.class, control -> true, "nested composite"));
		assertSame(expected, assertAndGetUniqueDescendant(root, Button.class, control -> true, "test button"));
		new Button(root, SWT.PUSH);
		assertTrue(assertThrows(AssertionError.class,
				() -> assertAndGetUniqueDescendant(root, Button.class, control -> true, "test button"))
				.getMessage().contains("expected:<1> but was:<2>"));
		root.dispose();
		assertTrue(assertThrows(AssertionError.class,
				() -> assertAndGetUniqueDescendant(root, Button.class, control -> true, "test button"))
				.getMessage().contains("live composite"));
	}
}
