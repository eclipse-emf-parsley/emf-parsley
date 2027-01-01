/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.assertEditingCompleted;
import static org.eclipse.emf.parsley.junit4.ui.util.CellEditorAssertions.assertAndGetActiveEditorControl;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.List;

import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyShellBasedTest;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.TextCellEditor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.CCombo;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Text;
import org.junit.Before;
import org.junit.Test;

/**
 * Checks the active editor control assertion against real JFace editors.
 *
 * @author Lorenzo Bettini
 */
public class CellEditorAssertionsTest extends AbstractEmfParsleyShellBasedTest {

	private static final String ELEMENT = "initial";

	@Before
	public void openShell() {
		getShell().setLayout(new FillLayout());
		getShell().setSize(400, 200);
		getShell().open();
	}

	@Test
	public void returnsLiveControlDuringEditing() {
		var fixture = createFixture();
		fixture.viewer().editElement(ELEMENT, 0);
		assertSame(fixture.editor().getControl(),
				assertAndGetActiveEditorControl(fixture.viewer(), fixture.editor(), Text.class));
	}

	@Test
	public void rejectsInactiveViewer() {
		var fixture = createFixture();
		var viewer = fixture.viewer();
		var editor = fixture.editor();
		viewer.editElement(ELEMENT, 0);
		viewer.cancelEditing();
		var failure = assertThrows(AssertionError.class, () -> assertAndGetActiveEditorControl(viewer, editor, Text.class));
		assertTrue(failure.getMessage().contains("viewer has no active cell editor"));
	}

	@Test
	public void rejectsUnexpectedControlType() {
		var fixture = createFixture();
		var viewer = fixture.viewer();
		var editor = fixture.editor();
		viewer.editElement(ELEMENT, 0);
		var failure = assertThrows(AssertionError.class, () -> assertAndGetActiveEditorControl(viewer, editor, CCombo.class));
		assertTrue(failure.getMessage().contains(CCombo.class.getName()));
	}

	@Test
	public void rejectsEditorFromAnotherViewer() {
		var first = createFixture();
		var second = createFixture();
		var firstViewer = first.viewer();
		var secondEditor = second.editor();
		firstViewer.editElement(ELEMENT, 0);
		second.viewer().editElement(ELEMENT, 0);
		assertTrue(firstViewer.isCellEditorActive());
		assertTrue(second.viewer().isCellEditorActive());
		assertTrue(secondEditor.isActivated());
		var failure = assertThrows(AssertionError.class,
				() -> assertAndGetActiveEditorControl(firstViewer, secondEditor, Text.class));
		assertTrue(failure.getMessage().contains("belongs to another viewer"));
	}

	private Fixture createFixture() {
		var viewer = new TableViewer(getShell(), SWT.FULL_SELECTION);
		var column = new TableViewerColumn(viewer, SWT.NONE);
		column.getColumn().setWidth(140);
		column.setLabelProvider(new ColumnLabelProvider());
		var editor = new TextCellEditor(viewer.getTable()) {
			@Override
			protected void doSetFocus() {
				// Keep both viewers' programmatic editors active in the foreign-control check.
			}
		};
		column.setEditingSupport(new EditingSupport(viewer) {
			@Override
			protected CellEditor getCellEditor(Object element) {
				return editor;
			}

			@Override
			protected boolean canEdit(Object element) {
				return true;
			}

			@Override
			protected Object getValue(Object element) {
				return element;
			}

			@Override
			protected void setValue(Object element, Object value) {
				throw new AssertionError("This fixture must not commit an edit");
			}
		});
		viewer.setContentProvider(ArrayContentProvider.getInstance());
		viewer.setInput(List.of(ELEMENT));
		getShell().layout();
		return new Fixture(viewer, editor);
	}

	private record Fixture(TableViewer viewer, TextCellEditor editor) {
	}

	@Test
	public void checksCompletionAfterCancel() {
		var fixture = createFixture();
		fixture.viewer().editElement(ELEMENT, 0);
		fixture.viewer().cancelEditing();
		assertEditingCompleted(fixture.viewer(), fixture.editor());
	}

	@Test
	public void distinguishesViewerAndCapturedEditorStillActive() {
		var fixture = createFixture();
		var viewer = fixture.viewer();
		var editor = fixture.editor();
		viewer.editElement(ELEMENT, 0);
		assertTrue(assertThrows(AssertionError.class, () -> assertEditingCompleted(viewer, editor))
				.getMessage().contains("Viewer still has an active editor"));
		viewer.cancelEditing();

		editor.getControl().setVisible(true);
		try {
			assertTrue(assertThrows(AssertionError.class, () -> assertEditingCompleted(viewer, editor))
					.getMessage().contains("Captured cell editor is still active"));
		} finally {
			editor.getControl().setVisible(false);
		}
	}
}
