/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * Portions adapted from the EMF generated editor,
 * Copyright (c) 2002 IBM Corporation and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *   IBM - Initial API and implementation
 *   Lorenzo Bettini - extracted from EmfAbstractEditor
 *******************************************************************************/
package org.eclipse.emf.parsley.internal.editors.util;

import java.util.Map;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.ecore.presentation.EcoreEditorPlugin;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.util.EcoreUtil;

/**
 * Computes the diagnostics of an editor's resources, as EMF's generated
 * editors do: analyzes a resource's load and save problems, updates the map of
 * recorded diagnostics and composes the recorded problems into the diagnostic
 * the editor presents. It holds no state; the caller owns the map.
 *
 * @author Lorenzo Bettini
 */
public final class ResourceDiagnostics {

	private static final String SOURCE = "org.eclipse.emf.ecore.editor";

	private ResourceDiagnostics() {
		// only static methods
	}

	/**
	 * Describes the errors and warnings recorded in a resource and the
	 * exception of a failed load or save. A resource with only warnings also
	 * yields an {@link Diagnostic#ERROR} diagnostic.
	 *
	 * @param resource the analyzed resource
	 * @param exception the exception of a failed load or save, or {@code null}
	 * @return an {@link Diagnostic#ERROR} diagnostic whose data is the exception,
	 *         or the resource without exception, and whose children describe the
	 *         recorded errors and warnings; {@link Diagnostic#OK_INSTANCE} if the
	 *         resource records no problems and there is no exception
	 */
	public static Diagnostic analyze(Resource resource, Exception exception) {
		if (!resource.getErrors().isEmpty()
				|| !resource.getWarnings().isEmpty()) {
			BasicDiagnostic basicDiagnostic = new BasicDiagnostic(
					Diagnostic.ERROR,
					SOURCE,
					0,
					getString("_UI_CreateModelError_message", resource.getURI()),
					new Object[] { exception == null ? (Object) resource
							: exception });
			basicDiagnostic.merge(EcoreUtil.computeDiagnostic(resource, true));
			return basicDiagnostic;
		} else if (exception != null) {
			return new BasicDiagnostic(Diagnostic.ERROR,
					SOURCE, 0, getString(
							"_UI_CreateModelError_message", resource.getURI()),
					new Object[] { exception });
		} else {
			return Diagnostic.OK_INSTANCE;
		}
	}

	/**
	 * Records the diagnostic of a resource, replacing a previous one, or removes
	 * the resource from the map if the diagnostic has {@link Diagnostic#OK}
	 * severity.
	 *
	 * @param diagnostics the caller's map of recorded diagnostics, modified in place
	 * @param resource the resource the diagnostic describes
	 * @param diagnostic the current diagnostic of the resource
	 */
	public static void update(Map<Resource, Diagnostic> diagnostics, Resource resource, Diagnostic diagnostic) {
		if (diagnostic.getSeverity() != Diagnostic.OK) {
			diagnostics.put(resource, diagnostic);
		} else {
			diagnostics.remove(resource);
		}
	}

	/**
	 * Composes the recorded diagnostics that are not {@link Diagnostic#OK}, in
	 * the map's iteration order, under a diagnostic for the resource set.
	 *
	 * @param diagnostics the recorded diagnostics, not modified
	 * @param resourceSet the resource set, which becomes the data of the result
	 * @return a diagnostic with the severity of its most severe child, or
	 *         {@link Diagnostic#OK} without children
	 */
	public static BasicDiagnostic createDiagnostic(Map<Resource, Diagnostic> diagnostics, ResourceSet resourceSet) {
		BasicDiagnostic diagnostic = new BasicDiagnostic(Diagnostic.OK,
				SOURCE, 0, null,
				new Object[] { resourceSet });
		for (Diagnostic childDiagnostic : diagnostics.values()) {
			if (childDiagnostic.getSeverity() != Diagnostic.OK) {
				diagnostic.add(childDiagnostic);
			}
		}
		return diagnostic;
	}

	private static String getString(String key, Object s1) {
		return EcoreEditorPlugin.INSTANCE.getString(key, new Object[] { s1 });
	}
}
