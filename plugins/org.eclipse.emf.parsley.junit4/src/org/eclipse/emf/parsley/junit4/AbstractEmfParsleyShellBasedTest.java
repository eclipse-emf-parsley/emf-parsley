/*******************************************************************************
 * Copyright (c) 2015, 2026 RCP Vision (http://www.rcp-vision.com) and others.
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

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertLabelSnapshot;

import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import org.eclipse.core.databinding.observable.Realm;
import org.eclipse.emf.parsley.junit4.ui.util.DisplayHelperTestRule;
import org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions;
import org.eclipse.jface.databinding.swt.DisplayRealm;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.TreeItem;
import org.junit.Rule;

/**
 * Base class for Junit tests that require a Shell.
 *
 * Inherited classes can use {@link #getShell()} and {@link #getDisplay()};
 * note that by default the returned {@link Shell} will NOT be visible: if your tests
 * need to check visibility of controls, then you need to call {@link Shell#open()}
 * explicitly.
 *
 * @author Lorenzo Bettini - Initial contribution and API
 *
 */
public abstract class AbstractEmfParsleyShellBasedTest {

	protected static int TAB_INDENT = 2;

	@Rule
	public DisplayHelperTestRule displayHelperTestRule = new DisplayHelperTestRule();

	protected Shell getShell() {
		return displayHelperTestRule.getShell();
	}

	/**
	 * Executes the specified {@link Supplier} synchronously on the SWT display
	 * thread with the display realm and returns its result.
	 * <p>
	 * The supplier may contain JUnit assertions. An assertion failure causes the
	 * calling test to fail. Runtime exceptions thrown by the supplier are
	 * propagated as {@link AssertionError}s.
	 *
	 * @param toExecute the operation to execute
	 * @return the result produced by the operation
	 */
	protected <T> T syncExec(final Supplier<T> toExecute) {
		var result = new AtomicReference<T>();
		var failure = new AtomicReference<Exception>();

		var display = getDisplay();
		display.syncExec(() -> Realm.runWithDefault(DisplayRealm.getRealm(display), () -> {
			try {
				result.setPlain(toExecute.get());
			} catch (Exception e) {
				failure.setPlain(e);
			}
		}));

		var exception = failure.getPlain();
		if (exception != null) {
			throw new AssertionError("Failure in SWT display thread", exception);
		}

		return result.getPlain();
	}

	/**
	 * Executes the specified {@link Runnable} synchronously on the SWT display
	 * thread with the display realm.
	 * <p>
	 * The runnable may contain JUnit assertions. An assertion failure causes the
	 * calling test to fail. Runtime exceptions thrown by the runnable are
	 * propagated as {@link AssertionError}s.
	 *
	 * @param toExecute the operation to execute
	 */
	protected void syncExecVoid(final Runnable toExecute) {
		var failure = new AtomicReference<Exception>();

		var display = getDisplay();
		display.syncExec(() -> Realm.runWithDefault(DisplayRealm.getRealm(display), () -> {
			try {
				toExecute.run();
			} catch (Exception e) {
				failure.setPlain(e);
			}
		}));

		var exception = failure.getPlain();
		if (exception != null) {
			throw new AssertionError("Failure in SWT display thread", exception);
		}
	}

	protected Display getDisplay() {
		return displayHelperTestRule.getDisplay();
	}

	/**
	 * Executes the passed lambda and flushes the pending events before returning.
	 *
	 * @see #flushPendingEvents()
	 *
	 * @param toExecute
	 * @return
	 */
	protected <T> T execAndFlushPendingEvents(final Supplier<T> toExecute) {
		T result = toExecute.get();
		flushPendingEvents();
		return result;
	}

	/**
	 * Makes sure that all pending events are dispatched and executed; this is
	 * crucial if you want to test viewer updates that are executed with
	 * {@link Display#asyncExec(Runnable)}: for example, you modify an EMF
	 * model, you flush pending events, and you check that a viewer has been
	 * updated as expected.
	 */
	protected void flushPendingEvents() {
		displayHelperTestRule.flushPendingEvents();
	}

	/**
	 * Compares the first-column text of the table's items in order.
	 *
	 * @param tableViewer the live viewer, accessed on its owning SWT thread
	 * @param expected the expected snapshot
	 * @throws AssertionError if the normalized snapshots differ
	 */
	protected void assertTable(TableViewer tableViewer, CharSequence expected) {
		assertLabelSnapshot(expected, () -> tableItemsRepresentation(tableViewer.getTable().getItems()));
	}

	/**
	 * Reads the supplied table items in order.
	 *
	 * @param items live, populated items on their owning SWT thread
	 * @return the raw first-column text, with a newline after each row
	 */
	protected String tableItemsRepresentation(TableItem[] items) {
		return ViewerAssertions.tableItemsRepresentation(items);
	}

	/**
	 * Compares the first-column text of the materialized tree items in preorder,
	 * with {@link #TAB_INDENT} spaces per level.
	 *
	 * @param treeViewer the live viewer, accessed on its owning SWT thread
	 * @param expected the expected snapshot
	 * @throws AssertionError if the normalized snapshots differ
	 */
	protected void assertAllLabels(TreeViewer treeViewer, CharSequence expected) {
		assertLabelSnapshot(expected, () -> treeItemsRepresentation(getTreeItems(treeViewer)));
	}

	/**
	 * Supplies the starting items for the tree snapshot.
	 *
	 * @param treeViewer the live viewer, accessed on its owning SWT thread
	 * @return the root items by default, in SWT item order
	 */
	protected TreeItem[] getTreeItems(TreeViewer treeViewer) {
		return treeViewer.getTree().getItems();
	}

	/**
	 * Reads first-column text from the supplied items and their existing descendants.
	 *
	 * @param items live, populated items on their owning SWT thread
	 * @return the raw indented text, with a newline after each item
	 */
	protected String treeItemsRepresentation(TreeItem[] items) {
		return ViewerAssertions.treeItemsRepresentation(items, TAB_INDENT);
	}
}
