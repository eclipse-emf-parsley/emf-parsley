/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4.tests;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorSite;
import org.eclipse.ui.IFileEditorInput;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.part.EditorPart;

/**
 * File-backed editor contributed by the harness test bundle.
 *
 * @author Lorenzo Bettini
 */
public class HarnessTestEditor extends EditorPart {

	static final String ID = "org.eclipse.emf.parsley.ui.junit4.tests.harnessEditor";

	private IFile file;
	private String initialText;
	private Text text;
	private boolean dirty;
	int saves;
	boolean disposed;
	boolean projectExistedOnDispose;

	@Override
	public void init(IEditorSite site, IEditorInput input) throws PartInitException {
		if (!(input instanceof IFileEditorInput fileInput)) {
			throw new PartInitException("Expected a workspace file");
		}
		file = fileInput.getFile();
		try (var contents = file.getContents()) {
			initialText = new String(contents.readAllBytes(), StandardCharsets.UTF_8);
		} catch (CoreException | IOException e) {
			throw new PartInitException("Cannot read " + file.getFullPath(), e);
		}
		setSite(site);
		setInput(input);
		setPartName(file.getName());
	}

	@Override
	public void createPartControl(Composite parent) {
		text = new Text(parent, SWT.MULTI);
		text.setText(initialText);
		text.addModifyListener(event -> setDirty(true));
	}

	void edit(String content) {
		text.setText(content);
	}

	@Override
	public void setFocus() {
		text.setFocus();
	}

	@Override
	public boolean isDirty() {
		return dirty;
	}

	private void setDirty(boolean dirty) {
		this.dirty = dirty;
		firePropertyChange(PROP_DIRTY);
	}

	@Override
	public void doSave(IProgressMonitor monitor) {
		saves++;
		try {
			file.setContents(new ByteArrayInputStream(text.getText().getBytes(StandardCharsets.UTF_8)),
					false, true, monitor);
			setDirty(false);
		} catch (CoreException e) {
			throw new IllegalStateException(e);
		}
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}

	@Override
	public void doSaveAs() {
		throw new UnsupportedOperationException();
	}

	@Override
	public void dispose() {
		disposed = true;
		projectExistedOnDispose = file != null && file.getProject().exists();
		super.dispose();
	}
}
