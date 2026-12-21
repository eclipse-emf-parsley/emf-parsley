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

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;

import org.junit.runner.JUnitCore;
import org.junit.runner.Result;
import org.junit.runners.BlockJUnit4ClassRunner;
import org.junit.runners.model.FrameworkMethod;
import org.junit.runners.model.InitializationError;

/**
 * Runs fixture methods that are excluded from project-wide JUnit discovery.
 * JUnit still executes the fixture's normal lifecycle.
 *
 * @author Lorenzo Bettini
 */
final class FixtureRunner {

	private FixtureRunner() {
	}

	@Retention(RetentionPolicy.RUNTIME)
	@Target(ElementType.METHOD)
	@interface Body {
	}

	static Result run(Class<?> fixture) throws InitializationError {
		var runner = new BlockJUnit4ClassRunner(fixture) {
			@Override
			protected List<FrameworkMethod> computeTestMethods() {
				return getTestClass().getAnnotatedMethods(Body.class);
			}
		};
		return new JUnitCore().run(runner);
	}
}
