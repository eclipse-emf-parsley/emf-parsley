/*******************************************************************************
 * Copyright (c) 2013, 2026 RCP Vision (http://www.rcp-vision.com) and others.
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
package org.eclipse.emf.parsley.views;

import java.io.IOException;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import org.apache.log4j.Logger;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.emf.common.command.BasicCommandStack;
import org.eclipse.emf.common.command.Command;
import org.eclipse.emf.common.command.CommandStack;
import org.eclipse.emf.common.command.CommandStackListener;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.edit.domain.IEditingDomainProvider;
import org.eclipse.emf.parsley.listeners.AsyncCommandStackListenerClient;
import org.eclipse.emf.parsley.listeners.AsyncCommandStackListenerHelper;
import org.eclipse.emf.parsley.resource.ResourceLoader;
import org.eclipse.emf.parsley.resource.ResourceSaveStrategy;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.ISaveablePart;
import org.eclipse.ui.part.ViewPart;

import com.google.inject.Inject;

public abstract class AbstractSaveableView extends ViewPart implements ISaveablePart, IEditingDomainProvider, AsyncCommandStackListenerClient {
	private Resource resource;

	private IProgressMonitor currentSaveMonitor;

	private SaveScope saveScope;

	private Composite partControl;

	private static final Logger LOGGER = Logger.getLogger(AbstractSaveableView.class);

	@Inject
	private ResourceLoader resourceLoader;

	@Inject
	private ResourceSaveStrategy resourceSaveStrategy;

	@Inject
	private AsyncCommandStackListenerHelper commandStackListenerHelper;

	@Inject
	private EditingDomain editingDomain;

	@Override
	public void createPartControl(Composite parent) {
		resource = loadResource(createResourceURI());
		commandStackListenerHelper.addCommandStackListener(editingDomain, getSite().getWorkbenchWindow().getShell(),
				this, resource);
		partControl = parent;
		saveScope = SaveScope.register(getEditingDomain().getResourceSet(), getBasicCommandStack(), this,
				parent.getDisplay());
	}

	@Override
	public void dispose() {
		if (saveScope != null) {
			saveScope.unregister(this);
			saveScope = null;
		}
		partControl = null;
		super.dispose();
	}

	protected abstract URI createResourceURI();

	protected Resource loadResource(URI uri) {
		return resourceLoader.getResource(editingDomain, uri).getResource();
	}

	/**
	 * It is called when the {@link CommandStack} changed and the change
	 * concerns something which is in our {@link Resource}.
	 *
	 * @param mostRecentCommand
	 */
	@Override
	public void mostRecentCommandAffectsResource(Command mostRecentCommand) {
		setDirtyAndFirePropertyChange(true);
	}

	/**
	 * Publishes the dirty state on the workbench UI thread. Passing
	 * {@code false} records a save point and notifies the other live views
	 * on the same stack. Callers must persist the complete unit first.
	 *
	 * @param dirtyState whether to retain the current save point
	 */
	protected void setDirtyAndFirePropertyChange(boolean dirtyState) {
		var scope = saveScope;
		var becameClean = !dirtyState && isDirty();
		if (!dirtyState) {
			getBasicCommandStack().saveIsDone();
		}
		firePropertyChange(PROP_DIRTY);
		if (becameClean && scope != null && !isDirty()) {
			scope.notifyPeers(this);
		}
	}

	protected Resource getResource() {
		return resource;
	}

	@Override
	public EditingDomain getEditingDomain() {
		return editingDomain;
	}

	/**
	 * @return The {@link BasicCommandStack} of the editing domain
	 */
	protected BasicCommandStack getBasicCommandStack() {
		return (BasicCommandStack) getEditingDomain().getCommandStack();
	}

	/**
	 * Saves this view's persistence unit on the workbench UI thread. If the save is
	 * declined by the default save hook or an I/O error prevents saving, the
	 * supplied monitor is cancelled so the workbench can keep the view open.
	 *
	 * @param monitor the workbench progress monitor, or {@code null}
	 */
	@Override
	public void doSave(IProgressMonitor monitor) {
		var previousSaveMonitor = currentSaveMonitor;
		currentSaveMonitor = monitor;
		try {
			if (monitor == null || !monitor.isCanceled()) {
				saveResourceAndUpdateDirtyState();
			}
		} catch (IOException e) {
			LOGGER.error("doSave", e);
			cancelCurrentSave();
		} finally {
			currentSaveMonitor = previousSaveMonitor;
		}
	}

	/**
	 * Attempts to save the editing domain on the workbench UI thread and fires
	 * dirty state notifications after a successful save. If the strategy declines
	 * the save, this cancels the enclosing {@link #doSave(IProgressMonitor)}
	 * operation when it supplied a monitor.
	 *
	 * @throws IOException if the persistence unit cannot be saved or the stack changes
	 *         during the attempt
	 */
	protected void saveResourceAndUpdateDirtyState() throws IOException {
		var scope = saveScope;
		if (scope == null || !scope.beginSave()) {
			cancelCurrentSave();
			return;
		}
		var changed = new AtomicBoolean();
		CommandStackListener changeListener = event -> changed.set(true);
		var stack = getBasicCommandStack();
		try {
			stack.addCommandStackListener(changeListener);
			boolean saved;
			try {
				saved = resourceSaveStrategy.saveEditingDomain(getEditingDomain(), resource, currentSaveMonitor);
			} finally {
				stack.removeCommandStackListener(changeListener);
			}
			if (changed.get()) {
				throw new IOException("The command stack changed during the save of " + resource.getURI());
			}
			if (saved && scope == saveScope && !partControl.isDisposed()
					&& (currentSaveMonitor == null || !currentSaveMonitor.isCanceled())) {
				setDirtyAndFirePropertyChange(false);
			} else {
				cancelCurrentSave();
			}
		} finally {
			scope.endSave();
		}
	}

	private void cancelCurrentSave() {
		if (currentSaveMonitor != null) {
			currentSaveMonitor.setCanceled(true);
		}
	}

	@Override
	public boolean isDirty() {
		return getBasicCommandStack().isSaveNeeded();
	}

	@Override
	public void doSaveAs() {
	}

	@Override
	public boolean isSaveAsAllowed() {
		return false;
	}

	@Override
	public boolean isSaveOnCloseNeeded() {
		return false;
	}

	/**
	 * Keeps dirty-only notifications tied to live views in one resource set and
	 * command stack. Display identity also distinguishes RAP UI sessions.
	 *
	 * @author Lorenzo Bettini
	 */
	private static final class SaveScope extends AdapterImpl {
		private final ResourceSet resources;
		private final BasicCommandStack stack;
		private final Map<AbstractSaveableView, Display> views = new IdentityHashMap<>();
		private boolean saving;

		private SaveScope(ResourceSet resources, BasicCommandStack stack) {
			this.resources = resources;
			this.stack = stack;
		}

		static SaveScope register(ResourceSet resources, BasicCommandStack stack, AbstractSaveableView view,
				Display display) {
			synchronized (resources) {
				for (var adapter : resources.eAdapters()) {
					if (adapter instanceof SaveScope scope && scope.stack == stack) {
						scope.views.put(view, display);
						return scope;
					}
				}
				var scope = new SaveScope(resources, stack);
				scope.views.put(view, display);
				resources.eAdapters().add(scope);
				return scope;
			}
		}

		void unregister(AbstractSaveableView view) {
			synchronized (resources) {
				views.remove(view);
				detachIfUnused();
			}
		}

		boolean beginSave() throws IOException {
			synchronized (resources) {
				if (saving) {
					return false;
				}
				for (var display : views.values()) {
					if (display != Display.getCurrent()) {
						throw new IOException("A saveable editing domain cannot span UI sessions");
					}
				}
				saving = true;
				return true;
			}
		}

		void endSave() {
			synchronized (resources) {
				saving = false;
				detachIfUnused();
			}
		}

		private void detachIfUnused() {
			if (views.isEmpty() && !saving) {
				resources.eAdapters().remove(this);
			}
		}

		void notifyPeers(AbstractSaveableView source) {
			List<AbstractSaveableView> peers;
			synchronized (resources) {
				peers = views.entrySet().stream()
						.filter(entry -> entry.getKey() != source && entry.getValue() == Display.getCurrent())
						.map(Map.Entry::getKey).toList();
			}
			for (var peer : peers) {
				if (peer.saveScope == this && !peer.partControl.isDisposed() && !stack.isSaveNeeded()) {
					peer.firePropertyChange(PROP_DIRTY);
				}
			}
		}
	}
}
