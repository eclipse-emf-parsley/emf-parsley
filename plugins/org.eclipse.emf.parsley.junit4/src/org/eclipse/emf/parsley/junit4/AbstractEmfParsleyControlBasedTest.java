/*******************************************************************************
 * Copyright (c) 2015, 2026 Lorenzo Bettini and others.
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
package org.eclipse.emf.parsley.junit4;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions;
import org.eclipse.emf.parsley.junit4.util.TestDefaultRealm;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.jface.viewers.ComboViewer;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.junit.After;
import org.junit.Before;

/**
 * Base class for Junit tests concerning {@link Control}s.
 *
 * @author Lorenzo Bettini - Initial contribution and API
 *
 */
public abstract class AbstractEmfParsleyControlBasedTest extends
		AbstractEmfParsleyShellBasedTest {

	private TestDefaultRealm realm;

	@Before
	public void setupRealm() {
		this.realm = new TestDefaultRealm();
	}

	@After
	public void disposeRealm() {
		this.realm.dispose();
	}

	protected void assertCheckbox(final Control control, final boolean checked) {
		assertControlClass(control, Button.class);
		final Button button = ((Button) control);
		syncExecVoid(() -> ControlAssertions.assertCheckbox(button, checked));
	}

	protected void assertLabel(final Control control, final String expectedText) {
		assertControlClass(control, Label.class);
		final Label label = ((Label) control);
		syncExecVoid(() -> assertEquals(expectedText, label.getText()));
	}

	protected void assertStyle(final Control control, final int expectedStyle) {
		syncExecVoid(() -> assertTrue((control.getStyle() & expectedStyle) > 0));
	}

	protected void assertStyle(final ComboViewer comboViewer, final int expectedStyle) {
		assertStyle(comboViewer.getCombo(), expectedStyle);
	}

	protected void assertEnabled(final Control control,
			final boolean expectedEnabled) {
		syncExecVoid(() -> assertEquals(expectedEnabled, control.getEnabled()));
	}

	/**
	 * The expectedElements is of the shape (not the space after the comma)
	 * "elem1, elem2, elem3"
	 */
	protected void assertCombo(final Control control,
			final String expectedElements, final int selected) {
		assertControlClass(control, Combo.class);
		final Combo combo = ((Combo) control);
		syncExecVoid(() -> ControlAssertions.assertCombo(combo, expectedElements, selected));
	}

	protected void assertText(final Control control, final String expectedText) {
		assertControlClass(control, Text.class);
		final Text text = ((Text) control);
		syncExecVoid(() -> assertEquals(expectedText, text.getText()));
	}

	protected void modifyText(final Control control, final String newText) {
		assertControlClass(control, Text.class);
		final Text text = ((Text) control);
		syncExecVoid(() -> text.setText(newText));
		assertText(control, newText);
	}

	protected void setSelectionProgrammatically(
			final ISelectionProvider selectionProvider,
			final EObject... elements) {
		syncExecVoid(() -> selectionProvider
				.setSelection(new StructuredSelection(elements)));
	}

	protected void assertTextEditable(final Control control,
			final boolean expectedEditable) {
		assertControlClass(control, Text.class);
		final Text text = ((Text) control);
		syncExecVoid(() -> assertEquals(expectedEditable, text.getEditable()));
	}

	protected void assertTextEnabled(final Control control,
			final boolean expectedEnabled) {
		assertControlClass(control, Text.class);
		final Text text = ((Text) control);
		syncExecVoid(() -> assertEquals(expectedEnabled, text.isEnabled()));
	}

	protected void assertControlClass(final Control control,
			final Class<? extends Control> clazz) {
		Class<? extends Control> controlClass = control.getClass();
		assertTrue("expected class: " + clazz.getSimpleName()
				+ ", actual class: " + controlClass.getSimpleName(),
				clazz.isAssignableFrom(controlClass));
	}

	/**
	 * Executes the specified {@link Supplier} synchronously on the SWT display
	 * thread with the display realm as the default and returns its result.
	 * Restores the previous default realm when the operation completes.
	 * <p>
	 * The supplier may contain JUnit assertions. An assertion failure causes the
	 * calling test to fail. Runtime exceptions thrown by the supplier are
	 * propagated as {@link AssertionError}s.
	 *
	 * @param toExecute the operation to execute
	 * @return the result produced by the operation
	 */
	protected <T> T syncExecInRealm(final Supplier<T> toExecute) {
		return syncExec(() -> {
			var result = new AtomicReference<T>();

			Realm.runWithDefault(
					DisplayRealm.getRealm(getDisplay()),
					() -> result.setPlain(toExecute.get()));

			return result.getPlain();
		});
	}

	/**
	 * Executes the specified {@link Runnable} synchronously on the SWT display
	 * thread with the display realm as the default.
	 * Restores the previous default realm when the operation completes.
	 * <p>
	 * The runnable may contain JUnit assertions. An assertion failure causes the
	 * calling test to fail. Runtime exceptions thrown by the runnable are
	 * propagated as {@link AssertionError}s.
	 *
	 * @param toExecute the operation to execute
	 * @see #syncExecInRealm(Supplier)
	 * @since 1.21
	 */
	protected void syncExecInRealmVoid(final Runnable toExecute) {
		syncExecInRealm(() -> {
			toExecute.run();
			return null;
		});
	}
}
