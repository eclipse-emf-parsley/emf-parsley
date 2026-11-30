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
package org.eclipse.emf.parsley.validation;

import java.util.List;

import org.apache.log4j.Logger;
import org.eclipse.emf.common.util.Diagnostic;

import com.google.inject.Inject;

/**
 * @author Lorenzo Bettini - initial API and implementation
 *
 */
public class LogIssueReporter implements IssueReporter {

	private static final Logger LOGGER = Logger.getLogger(LogIssueReporter.class);

	@Inject
	private DiagnosticUtil diagnosticUtil;

	@Override
	public List<Diagnostic> report(Diagnostic diagnostic) {
		List<Diagnostic> diagnostics = diagnosticUtil.flatten(diagnostic);
		for (Diagnostic d : diagnostics) {
			int severity = d.getSeverity();
			if (severity == Diagnostic.ERROR) {
				logError(d);
			} else if (severity == Diagnostic.WARNING) {
				logWarning(d);
			} else {
				logInfo(d);
			}
		}
		return diagnostics;
	}

	protected void logInfo(Diagnostic d) {
		LOGGER.info(diagnosticUtil.format(d));
	}

	protected void logWarning(Diagnostic d) {
		LOGGER.warn(diagnosticUtil.format(d));
	}

	protected void logError(Diagnostic d) {
		LOGGER.error(diagnosticUtil.format(d));
	}

}
