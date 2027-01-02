/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.ui.util;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnViewer;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;

/**
 * Assertions for control-backed JFace cell editors captured by a test fixture.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class CellEditorAssertions {

	private CellEditorAssertions() {
	}

	/**
	 * Checks the supplied captured editor and returns its live control. The caller
	 * supplies the editor captured during activation, since JFace does not expose
	 * its internally registered active editor. This supports editors with a
	 * control directly parented by the viewer, such as text and combo editors.
	 *
	 * @param <C> expected control type
	 * @param viewer the live column viewer, accessed on its display thread
	 * @param editor the editor captured during activation
	 * @param controlType the expected control class
	 * @return the active editor's control
	 * @throws AssertionError if the viewer or editor is inactive, the editor has
	 *         no live control, or the control has a different type or parent
	 */
	public static <C extends Control> C assertAndGetActiveEditorControl(
			ColumnViewer viewer, CellEditor editor, Class<C> controlType) {
		var viewerControl = viewer.getControl();
		assertTrue("Expected a live viewer control", viewerControl != null && !viewerControl.isDisposed());
		assertTrue("The viewer has no active cell editor", viewer.isCellEditorActive());
		assertNotNull("No cell editor was captured during activation", editor);
		var control = editor.getControl();
		assertTrue("The captured editor has no live control", control != null && !control.isDisposed());
		assertTrue("The captured cell editor is inactive", editor.isActivated());
		assertSame("The captured editor control belongs to another viewer", viewerControl, control.getParent());
		assertTrue("Expected " + controlType.getName() + " but was " + control.getClass().getName(),
				controlType.isInstance(control));
		return controlType.cast(control);
	}

	/**
	 * Checks that an edit has ended in both the viewer and the captured editor.
	 *
	 * @param viewer the live viewer, accessed on its display thread
	 * @param capturedEditor the inspectable editor captured for that edit
	 * @throws AssertionError if the viewer is missing or disposed, the caller
	 *         is off the display thread, the editor is missing, or either is active
	 */
	public static void assertEditingCompleted(ColumnViewer viewer, CellEditor capturedEditor) {
		var control = viewer == null ? null : viewer.getControl();
		assertTrue("Expected a live viewer control", control != null && !control.isDisposed());
		assertTrue("Expected the viewer's SWT thread", Display.getCurrent() == control.getDisplay());
		assertNotNull("No cell editor was captured during activation", capturedEditor);
		assertFalse("Viewer still has an active editor", viewer.isCellEditorActive());
		assertFalse("Captured cell editor is still active", capturedEditor.isActivated());
	}
}
