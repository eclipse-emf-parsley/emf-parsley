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
 * Lorenzo Bettini - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.util;

import static org.eclipse.emf.parsley.util.EmfParsleyUtil.getEObjectOrNull;

import org.eclipse.emf.ecore.EObject;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.Tree;

/**
 * Utility methods for retrieving EMF stuff from events.
 *
 * @author Lorenzo Bettini - Initial contribution and API
 */
public class EmfEventHelper {

	public EObject getEObjectFromMouseEvent(MouseEvent event) {
		Object source = event.getSource();
		if (source instanceof Tree tree) {
			if (tree.getSelectionCount() == 1) {
				return getEObjectOrNull(tree.getSelection()[0].getData());
			}
		} else if (source instanceof Table table && table.getSelectionCount() == 1) {
			return getEObjectOrNull(table.getSelection()[0].getData());
		}

		return null;
	}
}
