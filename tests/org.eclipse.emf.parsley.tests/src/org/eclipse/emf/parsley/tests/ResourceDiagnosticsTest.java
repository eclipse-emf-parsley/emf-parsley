/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.common.util.BasicDiagnostic;
import org.eclipse.emf.common.util.Diagnostic;
import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.ecore.resource.ResourceSet;
import org.eclipse.emf.ecore.resource.impl.ResourceSetImpl;
import org.eclipse.emf.ecore.xmi.XMIException;
import org.eclipse.emf.ecore.xmi.impl.XMIResourceImpl;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.internal.editors.util.ResourceDiagnostics;
import org.junit.Test;

/**
 * Exercises the analysis, recording and composition of resource diagnostics
 * used by the Parsley editors, without a workbench.
 *
 * @author Lorenzo Bettini
 */
public class ResourceDiagnosticsTest {

	private static final String NAMESPACES = "xmi:version=\"2.0\" xmlns:xmi=\"http://www.omg.org/XMI\""
			+ " xmlns:extlib=\"" + EXTLibraryPackage.eNS_URI + "\"";
	private static final String LIBRARY = "<extlib:Library %s name=\"My Library\"/>".formatted(NAMESPACES);
	private static final String LIBRARY_WITH_UNKNOWN_FEATURE = "<extlib:Library %s name=\"My Library\" unknownFeature=\"value\"/>"
			.formatted(NAMESPACES);

	private final ResourceSet resourceSet = libraryResourceSet();

	@Test
	public void reportsLoadErrorsWithTheLoadException() {
		var resource = createResource(resourceSet, "Unknown.extlibrary");
		var exception = assertThrows(IOException.class, () -> load(resource, LIBRARY_WITH_UNKNOWN_FEATURE));

		var diagnostic = ResourceDiagnostics.analyze(resource, exception);

		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertEquals("Problems encountered in file \"" + resource.getURI() + "\"", diagnostic.getMessage());
		assertEquals(List.of(exception), diagnostic.getData());
		assertEquals(1, resource.getErrors().size());
		assertEquals(List.of(resource.getErrors().getFirst()), onlyChild(diagnostic).getData());
	}

	@Test
	public void identifiesResourceOfRecordedErrorsWithoutException() {
		var resource = createResource(resourceSet, "Unknown.extlibrary");
		assertThrows(IOException.class, () -> load(resource, LIBRARY_WITH_UNKNOWN_FEATURE));

		var diagnostic = ResourceDiagnostics.analyze(resource, null);

		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertEquals(List.of(resource), diagnostic.getData());
		assertEquals(List.of(resource.getErrors().getFirst()), onlyChild(diagnostic).getData());
	}

	@Test
	public void reportsResourceWithOnlyWarningsAsError() throws IOException {
		var resource = createResource(resourceSet, "Library.extlibrary");
		load(resource, LIBRARY);
		var warning = new XMIException("Questionable value");
		resource.getWarnings().add(warning);

		var diagnostic = ResourceDiagnostics.analyze(resource, null);

		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertEquals(List.of(resource), diagnostic.getData());
		assertEquals(List.of(warning), onlyChild(diagnostic).getData());
	}

	@Test
	public void reportsExceptionOfResourceWithoutRecordedProblems() {
		var resource = createResource(resourceSet, "Missing.extlibrary");
		var exception = new IOException("Cannot read");

		var diagnostic = ResourceDiagnostics.analyze(resource, exception);

		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertEquals("Problems encountered in file \"" + resource.getURI() + "\"", diagnostic.getMessage());
		assertEquals(List.of(exception), diagnostic.getData());
		assertTrue(diagnostic.getChildren().isEmpty());
	}

	@Test
	public void reportsNoProblemsForReadableResource() throws IOException {
		var resource = createResource(resourceSet, "Library.extlibrary");
		load(resource, LIBRARY);

		assertSame(Diagnostic.OK_INSTANCE, ResourceDiagnostics.analyze(resource, null));
	}

	@Test
	public void recordsProblemDiagnosticAndForgetsItWhenResolved() {
		var resource = createResource(resourceSet, "Library.extlibrary");
		var problem = ResourceDiagnostics.analyze(resource, new IOException("Cannot read"));
		Map<Resource, Diagnostic> diagnostics = new LinkedHashMap<>();

		ResourceDiagnostics.update(diagnostics, resource, problem);
		assertEquals(Map.of(resource, problem), diagnostics);

		ResourceDiagnostics.update(diagnostics, resource, Diagnostic.OK_INSTANCE);
		assertTrue(diagnostics.isEmpty());
	}

	@Test
	public void composesRecordedProblemsInMapOrder() {
		var first = createResource(resourceSet, "First.extlibrary");
		var second = createResource(resourceSet, "Second.extlibrary");
		var clean = createResource(resourceSet, "Clean.extlibrary");
		var warning = new BasicDiagnostic(Diagnostic.WARNING, "test", 0, "Warning", null);
		var error = ResourceDiagnostics.analyze(first, new IOException("Cannot read"));
		Map<Resource, Diagnostic> diagnostics = new LinkedHashMap<>();
		diagnostics.put(second, warning);
		diagnostics.put(clean, Diagnostic.OK_INSTANCE);
		diagnostics.put(first, error);

		var diagnostic = ResourceDiagnostics.createDiagnostic(diagnostics, resourceSet);

		assertEquals(Diagnostic.ERROR, diagnostic.getSeverity());
		assertEquals(List.of(resourceSet), diagnostic.getData());
		assertEquals(List.of(warning, error), diagnostic.getChildren());
		assertEquals(3, diagnostics.size());
	}

	@Test
	public void composesOkDiagnosticWithoutRecordedProblems() {
		var diagnostic = ResourceDiagnostics.createDiagnostic(Map.of(), resourceSet);

		assertEquals(Diagnostic.OK, diagnostic.getSeverity());
		assertEquals(List.of(resourceSet), diagnostic.getData());
		assertTrue(diagnostic.getChildren().isEmpty());
	}

	private static ResourceSet libraryResourceSet() {
		var libraryResourceSet = new ResourceSetImpl();
		libraryResourceSet.getPackageRegistry().put(EXTLibraryPackage.eNS_URI, EXTLibraryPackage.eINSTANCE);
		return libraryResourceSet;
	}

	private static Resource createResource(ResourceSet resourceSet, String fileName) {
		var resource = new XMIResourceImpl(URI.createFileURI("/library/" + fileName));
		resourceSet.getResources().add(resource);
		return resource;
	}

	private static void load(Resource resource, String contents) throws IOException {
		resource.load(new ByteArrayInputStream(contents.getBytes(StandardCharsets.UTF_8)), null);
	}

	private static Diagnostic onlyChild(Diagnostic diagnostic) {
		assertEquals(1, diagnostic.getChildren().size());
		return diagnostic.getChildren().getFirst();
	}
}
