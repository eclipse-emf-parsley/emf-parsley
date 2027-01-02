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

import static org.eclipse.emf.parsley.junit4.parsley.BoundControlLookup.assertAndGetBoundControl;
import static org.eclipse.emf.parsley.junit4.ui.util.ControlAssertions.assertAndGetUniqueDescendant;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.doubleClick;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.selectTreeItem;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.pressDialogButton;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtModalDialogs.runWithExpectedDialog;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.eclipse.emf.parsley.junit4.util.CommandAssertions.assertAndGetUndoCommand;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME;
import static org.eclipse.emf.parsley.tests.models.testmodels.TestmodelsPackage.Literals.CLASS_WITH_NAME__NAME;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import java.util.function.Consumer;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.command.SetCommand;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.EmfParsleyJavaGuiceModule;
import org.eclipse.emf.parsley.composite.FormDetailComposite;
import org.eclipse.emf.parsley.edit.EditCommand;
import org.eclipse.emf.parsley.edit.IEditingStrategy;
import org.eclipse.emf.parsley.edit.UndoableEditingStrategy;
import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyApplicationTest;
import org.eclipse.emf.parsley.listeners.OpenDialogMouseAdapter;
import org.eclipse.emf.parsley.listeners.OpenFormBasedDialogMouseAdapter;
import org.eclipse.emf.parsley.tests.models.testmodels.ClassWithName;
import org.eclipse.emf.parsley.tests.util.EmfParsleyFixturesAndUtilitiesTestRule;
import org.eclipse.emf.parsley.viewers.ViewerFactory;
import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import com.google.inject.Injector;

/**
 * Exercises the dialogs that edit the object double-clicked in a viewer, with the
 * editing strategies that execute, accept or discard the edits.
 *
 * @author Lorenzo Bettini
 */
public class OpenDialogMouseAdapterTest extends AbstractEmfParsleyApplicationTest {

	@Rule
	public final EmfParsleyFixturesAndUtilitiesTestRule fixtures = new EmfParsleyFixturesAndUtilitiesTestRule();

	private Injector injector;
	private EditingDomain domain;
	private Resource resource;
	private ClassWithName model;

	@Before
	public void createModel() {
		useModule(new EmfParsleyJavaGuiceModule());
	}

	@Test
	public void opensDialogForDoubleClickedObject() {
		syncExecInRealmVoid(() -> editInDialog(dialogAdapter(), dialog -> {
			assertEquals("Original", nameField(dialog).getText());
			pressDialogButton(dialog, "Cancel");
		}));
	}

	@Test
	public void opensDialogForDoubleClickedTableRow() {
		syncExecInRealmVoid(() -> {
			var table = injector.getInstance(ViewerFactory.class)
					.createTableViewer(getShell(), SWT.FULL_SELECTION, CLASS_WITH_NAME);
			table.setInput(resource);
			table.getTable().setSelection(assertAndGetUniqueItemByData(table.getTable().getItems(), model));

			editInDialog(table.getTable(), dialogAdapter(), dialog -> {
				assertEquals("Original", nameField(dialog).getText());
				pressDialogButton(dialog, "Cancel");
			});
		});
	}

	@Test
	public void opensFormForDoubleClickedObject() {
		syncExecInRealmVoid(() -> editInDialog(formAdapter(), dialog -> {
			var form = assertAndGetUniqueDescendant(dialog, FormDetailComposite.class, candidate -> true, "form");
			assertEquals("Original", assertAndGetBoundControl(form, Text.class, model, CLASS_WITH_NAME__NAME).getText());
			pressDialogButton(dialog, "Cancel");
		}));
	}

	@Test
	public void executesEditsInEditingDomainOfObject() {
		syncExecInRealmVoid(() -> {
			editInDialog(dialogAdapter(), dialog -> {
				nameField(dialog).setText("Edited");
				pressDialogButton(dialog, "OK");
			});

			assertEquals("Edited", model.getName());
			assertAndGetUndoCommand(domain.getCommandStack(), SetCommand.class);
		});
	}

	@Test
	public void keepsImmediateEditsWhenDialogIsCancelled() {
		syncExecInRealmVoid(() -> {
			editInDialog(dialogAdapter(), dialog -> {
				nameField(dialog).setText("Edited");
				pressDialogButton(dialog, "Cancel");
			});

			assertEquals("Edited", model.getName());
		});
	}

	@Test
	public void recordsAcceptedEditsAsUndoableCommand() {
		useUndoableEditingStrategy();
		syncExecInRealmVoid(() -> {
			editInDialog(formAdapter(), dialog -> {
				nameField(dialog).setText("Edited");
				pressDialogButton(dialog, "OK");
			});

			assertEquals("Edited", model.getName());
			assertAndGetUndoCommand(domain.getCommandStack(), EditCommand.class);
		});
	}

	@Test
	public void discardsEditsWhenDialogIsCancelled() {
		useUndoableEditingStrategy();
		syncExecInRealmVoid(() -> {
			editInDialog(dialogAdapter(), dialog -> {
				nameField(dialog).setText("Discarded");
				pressDialogButton(dialog, "Cancel");
			});

			assertEquals("Original", model.getName());
			assertFalse(domain.getCommandStack().canUndo());
		});
	}

	private void useUndoableEditingStrategy() {
		useModule(new EmfParsleyJavaGuiceModule() {
			@Override
			public Class<? extends IEditingStrategy> bindIEditingStrategy() {
				return UndoableEditingStrategy.class;
			}
		});
	}

	private void useModule(EmfParsleyJavaGuiceModule module) {
		injector = createInjector(module);
		domain = injector.getInstance(EditingDomain.class);
		resource = fixtures.createResourceInResouceSet(domain.getResourceSet());
		resource.setURI(URI.createURI("memory:/object-dialog.xmi"));
		model = fixtures.createClassWithName(resource, "Original");
	}

	/**
	 * The adapter opens its dialog over the active shell. No shell is active while
	 * the tests run in the background, so the fixtures supply the test's shell.
	 */
	private OpenDialogMouseAdapter dialogAdapter() {
		var adapter = new OpenDialogMouseAdapter() {
			@Override
			protected Dialog createDialog(EObject object, EditingDomain editingDomain, Shell activeShell,
					String title) {
				return super.createDialog(object, editingDomain, getShell(), title);
			}
		};
		injector.injectMembers(adapter);
		return adapter;
	}

	private OpenDialogMouseAdapter formAdapter() {
		var adapter = new OpenFormBasedDialogMouseAdapter() {
			@Override
			protected Dialog createDialog(EObject object, EditingDomain editingDomain, Shell activeShell,
					String title) {
				return super.createDialog(object, editingDomain, getShell(), title);
			}
		};
		injector.injectMembers(adapter);
		return adapter;
	}

	private void editInDialog(OpenDialogMouseAdapter adapter, Consumer<Shell> interact) {
		var viewer = new TreeViewer(getShell());
		injector.getInstance(ViewerFactory.class).initialize(viewer, resource);
		selectTreeItem(assertAndGetUniqueItemByData(viewer.getTree().getItems(), model));
		editInDialog(viewer.getTree(), adapter, interact);
	}

	private void editInDialog(Control control, OpenDialogMouseAdapter adapter, Consumer<Shell> interact) {
		control.addMouseListener(adapter);
		runWithExpectedDialog(getShell(), 5000, () -> doubleClick(control), "Class With Name Original", interact);
	}

	private Text nameField(Shell dialog) {
		return assertAndGetBoundControl(dialog, Text.class, model, CLASS_WITH_NAME__NAME);
	}
}
