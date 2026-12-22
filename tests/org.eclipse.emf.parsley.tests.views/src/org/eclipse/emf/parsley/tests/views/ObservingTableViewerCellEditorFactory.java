/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests.views;

import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.parsley.viewers.TableViewerCellEditorFactory;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationEvent;
import org.eclipse.jface.viewers.ColumnViewerEditorActivationListener;
import org.eclipse.jface.viewers.ColumnViewerEditorDeactivationEvent;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.ViewerCell;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;

/**
 * Observes the production editor created for one requested table activation.
 *
 * @author Lorenzo Bettini
 */
public class ObservingTableViewerCellEditorFactory extends TableViewerCellEditorFactory {

	private static final String CAPTURE_KEY = ObservingTableViewerCellEditorFactory.class.getName();

	/**
	 * Activates one cell and returns the editor created and activated by JFace.
	 * The observation is present only during this call. On success the editor
	 * remains active for the caller to apply or cancel.
	 *
	 * @param viewer the live, idle fixture table viewer, on its display thread
	 * @param element the displayed model element to edit
	 * @param creationColumn the column index in creation order
	 * @return the editor captured for the requested cell
	 * @throws IllegalStateException if the caller is off the display thread, the
	 *         viewer is busy, or activation does not produce one matching editor
	 */
	public static CellEditor captureCellEditor(TableViewer viewer, Object element, int creationColumn) {
		var table = viewer.getTable();
		if (table.isDisposed() || Display.getCurrent() != table.getDisplay()) {
			throw new IllegalStateException("Cell editor capture requires the live fixture table's display thread");
		}
		if (viewer.isCellEditorActive() || table.getData(CAPTURE_KEY) != null) {
			throw new IllegalStateException("Cell editor capture requires an idle fixture table");
		}

		var capture = new Capture();
		var viewerEditor = viewer.getColumnViewerEditor();
		viewerEditor.addEditorActivationListener(capture);
		table.setData(CAPTURE_KEY, capture);
		try {
			viewer.editElement(element, creationColumn);
			if (capture.created != 1 || capture.activated != 1 || capture.editor == null
					|| capture.editorElement != element || capture.cell.getElement() != element
					|| capture.cell.getColumnIndex() != creationColumn || !viewer.isCellEditorActive()) {
				throw new IllegalStateException("Expected one active editor for column " + creationColumn + " on "
						+ element + ", created " + capture.created + " and activated " + capture.activated);
			}
			return capture.editor;
		} finally {
			viewerEditor.removeEditorActivationListener(capture);
			if (!table.isDisposed()) {
				table.setData(CAPTURE_KEY, null);
			}
		}
	}

	@Override
	public CellEditor createCellEditor(Composite parent, Object element, EStructuralFeature feature) {
		var editor = super.createCellEditor(parent, element, feature);
		if (parent.getData(CAPTURE_KEY) instanceof Capture capture) {
			capture.created++;
			capture.editor = editor;
			capture.editorElement = element;
		}
		return editor;
	}

	/** Records the exact editor and cell observed during one activation. */
	private static class Capture extends ColumnViewerEditorActivationListener {
		private int created;
		private int activated;
		private CellEditor editor;
		private Object editorElement;
		private ViewerCell cell;

		@Override
		public void beforeEditorActivated(ColumnViewerEditorActivationEvent event) {
		}

		@Override
		public void afterEditorActivated(ColumnViewerEditorActivationEvent event) {
			activated++;
			cell = (ViewerCell) event.getSource();
		}

		@Override
		public void beforeEditorDeactivated(ColumnViewerEditorDeactivationEvent event) {
		}

		@Override
		public void afterEditorDeactivated(ColumnViewerEditorDeactivationEvent event) {
		}
	}
}
