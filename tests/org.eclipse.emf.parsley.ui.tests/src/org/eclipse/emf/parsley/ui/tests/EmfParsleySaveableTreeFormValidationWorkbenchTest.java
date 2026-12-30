/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.tests;

import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.requireBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ContextMenuTestUtils.runContextMenuAction;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialogs;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.findUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerWait.awaitTreeChildPresent;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_FOR_VALIDATION__NOT_EMPTY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.util.List;

import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.Expectation;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassForValidation;
import org.eclipse.emf.parsley.tests.models.testmodels.TestContainer;
import org.eclipse.emf.parsley.tests.views.ViewsSaveableTreeFormView;
import org.eclipse.emf.parsley.tests.views.library.LibraryFixtures;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Text;
import org.junit.Before;
import org.junit.Test;

/**
 * Exercises initialization and explicit Save validation in a contributed
 * saveable tree-form view.
 *
 * @author Lorenzo Bettini
 */
public class EmfParsleySaveableTreeFormValidationWorkbenchTest extends AbstractSaveableViewWorkbenchTest {

	private static final String VIEW_ID = VIEW_PREFIX;
	private static final String CORRECTED_VALUE = "Corrected valid value";

	private SaveableViewFixture<TreeViewer, TestContainer> fixture;

	@Before
	public void openTreeFormForMissingFile() throws Exception {
		var file = createProject(LibraryFixtures.PROJECT_NAME).getFile("TestContainer.xmi");
		assertFalse(file.exists());
		fixture = openSaveableView(file, VIEW_ID, ViewsSaveableTreeFormView.class, TreeViewer.class, TestContainer.class);
	}

	@Test
	public void initializesMissingFileInMemory() {
		var container = fixture.model();
		var root = findUniqueItemByData(fixture.viewer().getTree().getItems(), container);
		assertEquals("Test Container", root.getText());
		assertTrue(container.getObjectsForValidation().isEmpty());
		assertFalse(fixture.file().exists());
	}

	@Test
	public void refusesInvalidSaveAndPersistsCorrectionInSamePart() {
		var child = addInvalidChild();
		var view = fixture.view();
		var tree = fixture.viewer();
		assertTrue(view.isDirty());

		var refused = new NullProgressMonitor();
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> view.doSave(refused),
				new Expectation("Validation Errors", "Problems encountered during validation", "OK"));
		assertTrue(refused.isCanceled());
		assertSame(view, findView(VIEW_ID));
		assertFalse(tree.getTree().isDisposed());
		assertTrue(view.isDirty());
		assertTrue(Files.notExists(fixture.file().getLocation().toFile().toPath()));

		select(tree, child);
		var detail = detailForm(view, FormDetailComposite.class);
		var text = requireBoundControl(detail, Text.class, child, CLASS_FOR_VALIDATION__NOT_EMPTY);
		assertTrue(text.getEditable() && text.isEnabled());
		text.setText(CORRECTED_VALUE);
		assertEquals(CORRECTED_VALUE, child.getNotEmpty());

		var saved = new NullProgressMonitor();
		runWithExpectedDialogs(getWorkbenchWindow().getShell(), TIMEOUT_MILLIS, () -> view.doSave(saved));
		assertFalse(saved.isCanceled());
		assertSame(view, findView(VIEW_ID));
		assertFalse(view.isDirty());
		assertFalse(fixture.stack().isSaveNeeded());
		var persisted = (TestContainer) reloadPersistedModel(fixture.file()).getContents().getFirst();
		assertEquals(List.of(CORRECTED_VALUE),
				persisted.getObjectsForValidation().stream().map(ClassForValidation::getNotEmpty).toList());
	}

	private ClassForValidation addInvalidChild() {
		var tree = fixture.viewer();
		var container = fixture.model();
		select(tree, container);
		runContextMenuAction(tree, "New Child", "Objects For Validation Class For Validation");
		assertEquals(1, container.getObjectsForValidation().size());
		var child = container.getObjectsForValidation().getFirst();
		awaitTreeChildPresent(tree, container, child);
		var root = findUniqueItemByData(tree.getTree().getItems(), container);
		assertEquals("Class For Validation", findUniqueItemByData(root.getItems(), child).getText());
		return child;
	}
}
