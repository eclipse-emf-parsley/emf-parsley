/*******************************************************************************
 * Copyright (c) 2016, 2026 RCP Vision (http://www.rcp-vision.com) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.internal.edit.ui.dnd;

import java.util.Collection;

import org.eclipse.emf.edit.ui.dnd.EditingDomainViewerDropAdapter;
import org.eclipse.emf.parsley.edit.domain.EditingDomainFinderStrategy;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.swt.dnd.DropTargetEvent;

import com.google.common.collect.Iterables;
import com.google.inject.Inject;

/**
 * A specialization of {@link EditingDomainViewerDropAdapter} that retrieves the
 * editing domain dynamically from the object that is being dragged and dropped.
 *
 * @noextend This class is not intended to be subclassed by clients.
 * @noinstantiate This class is not intended to be instantiated by clients.
 *
 * @author Lorenzo Bettini - initial API and implementation
 *
 */
public class DynamicEditingDomainViewerDropAdapter extends EditingDomainViewerDropAdapter {

	@Inject
	private EditingDomainFinderStrategy editingDomainFinderStrategy;

	public DynamicEditingDomainViewerDropAdapter(Viewer viewer) {
		super(null, viewer);
	}

	@Override
	public void drop(DropTargetEvent event) {
		Collection<?> dragSource = extractDragSource(event.data);
		Object firstElement = Iterables.getFirst(dragSource, null); // NOSONAR: issue reported on getFirst which is not our code
		editingDomainFinderStrategy.updateEditingDomain(firstElement);
		domain = editingDomainFinderStrategy.getEditingDomain();
		if (domain != null) {
			super.drop(event);
		}
	}
}
