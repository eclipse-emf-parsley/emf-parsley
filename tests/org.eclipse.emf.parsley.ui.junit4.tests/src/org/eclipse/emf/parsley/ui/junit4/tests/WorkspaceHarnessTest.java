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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectNature;
import org.eclipse.core.resources.IResourceChangeEvent;
import org.eclipse.core.resources.IResourceChangeListener;
import org.eclipse.core.resources.IResourceDelta;
import org.eclipse.core.resources.IncrementalProjectBuilder;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Platform;
import org.eclipse.emf.parsley.ui.junit4.AbstractWorkbenchTest;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;

/**
 * Exercises workspace fixture creation and import through the running platform.
 *
 * @author Lorenzo Bettini
 */
public class WorkspaceHarnessTest extends AbstractWorkbenchTest {

	private static final String FIXTURE = "fixtures/project-directory";
	private static final String PROJECT = "harness-imported-project";
	private static final String NATURE = "org.eclipse.emf.parsley.ui.junit4.tests.fixtureNature";
	private static final String BUILDER = "org.eclipse.emf.parsley.ui.junit4.tests.fixtureBuilder";
	private static final String PAYLOAD = "nested/content.txt";

	@Rule
	public final TemporaryFolder temp = new TemporaryFolder();

	@Test
	public void createsFilesAndRejectsCollisions() throws Exception {
		var project = createProject("harness-created");
		assertTrue(project.isOpen());
		var file = createFile(project, "one/two/message.txt", "caffè λ");
		assertTrue(project.getFolder("one/two").exists());
		assertEquals("UTF-8", file.getCharset(false));
		assertArrayEquals("caffè λ".getBytes(StandardCharsets.UTF_8), read(file));

		String bundlePath = FIXTURE + "/" + PAYLOAD;
		var copied = createFileFromBundle(project, "another/folder/copy.bin", bundle(), bundlePath);
		assertArrayEquals(readBundle(bundlePath), read(copied));
		assertThrows(CoreException.class, () -> createFile(project, file.getProjectRelativePath().toString(), "other"));
		assertThrows(CoreException.class, () -> createFile(project, "one/two/message.txt/child", "other"));
		assertThrows(CoreException.class, () -> createFile(project, "../outside.txt", "other"));
		assertArrayEquals("caffè λ".getBytes(StandardCharsets.UTF_8), read(file));

		project.close(null);
		assertThrows(CoreException.class, () -> createProject(project.getName()));
		assertTrue(project.exists());
		assertFalse(project.isOpen());

		var root = ResourcesPlugin.getWorkspace().getRoot().getLocation().toFile().toPath();
		var stale = Files.createDirectory(root.resolve("harness-stale-destination"));
		try {
			assertThrows(CoreException.class, () -> createProject(stale.getFileName().toString()));
			assertTrue(Files.isDirectory(stale));
		} finally {
			Files.delete(stale);
		}
	}

	@Test
	public void replacesFileContentsAndDeliversTheChangeBeforeReturning() throws Exception {
		var project = createProject("harness-replaced");
		var file = createFile(project, "message.txt", "before");
		var contentChanges = new ArrayList<IPath>();
		IResourceChangeListener listener = event -> {
			var delta = event.getDelta().findMember(file.getFullPath());
			if (delta != null && (delta.getFlags() & IResourceDelta.CONTENT) != 0) {
				contentChanges.add(delta.getFullPath());
			}
		};
		var workspace = ResourcesPlugin.getWorkspace();
		workspace.addResourceChangeListener(listener, IResourceChangeEvent.POST_CHANGE);
		try {
			replaceFileContents(file, "after λ");
			assertEquals(List.of(file.getFullPath()), contentChanges);
		} finally {
			workspace.removeResourceChangeListener(listener);
		}
		assertArrayEquals("after λ".getBytes(StandardCharsets.UTF_8), read(file));

		assertThrows(CoreException.class, () -> replaceFileContents(project.getFile("missing.txt"), "other"));
		var foreign = workspace.getRoot().getProject("harness-not-owned").getFile("message.txt");
		assertThrows(AssertionError.class, () -> replaceFileContents(foreign, "other"));
	}

	@Test
	public void importsBundleProjectAndPreservesSourceAndDescription() throws Exception {
		byte[] sourceDescription = readBundle(FIXTURE + "/.project");
		byte[] sourceContent = readBundle(FIXTURE + "/" + PAYLOAD);
		IProject project = importProject(bundle(), FIXTURE);
		assertEquals(PROJECT, project.getName());
		assertTrue(project.isOpen());
		assertEquals("/" + PROJECT + "/" + PAYLOAD, project.getFile(PAYLOAD).getFullPath().toString());
		var description = project.getDescription();
		assertNull(description.getLocationURI());
		assertEquals("Harness import fixture", description.getComment());
		assertArrayEquals(new String[] { NATURE }, description.getNatureIds());
		assertEquals(1, description.getBuildSpec().length);
		assertEquals(BUILDER, description.getBuildSpec()[0].getBuilderName());
		assertEquals(Map.of("fixture", "preserved"), description.getBuildSpec()[0].getArguments());
		assertArrayEquals(sourceContent, read(project.getFile(PAYLOAD)));
		project.getFile(PAYLOAD).setContents(new ByteArrayInputStream(new byte[] { 1 }), false, false, null);
		assertThrows(CoreException.class, () -> importProject(bundle(), FIXTURE));
		assertArrayEquals(new byte[] { 1 }, read(project.getFile(PAYLOAD)));
		assertArrayEquals(sourceContent, readBundle(FIXTURE + "/" + PAYLOAD));
		assertArrayEquals(sourceDescription, readBundle(FIXTURE + "/.project"));
	}

	@Test
	public void importsAbsoluteFolderAndRejectsLinkedDescription() throws Exception {
		var fixture = temp.newFolder().toPath();
		var descriptionFile = fixture.resolve(".project");
		Files.writeString(descriptionFile, description("harness-folder-import", ""));
		Files.writeString(fixture.resolve("hello.txt"), "A folder fixture");
		assertArrayEquals("A folder fixture".getBytes(StandardCharsets.UTF_8),
				read(importProject(fixture).getFile("hello.txt")));

		Files.writeString(descriptionFile, description("harness-linked-import", """
				<linkedResources><link><name>linked.txt</name><type>1</type>
				<location>/external/linked.txt</location></link></linkedResources>
				"""));
		var failure = assertThrows(CoreException.class, () -> importProject(fixture));
		assertTrue(failure.getMessage(), failure.getMessage().contains("links or filters"));
		assertFalse(ResourcesPlugin.getWorkspace().getRoot().getProject("harness-linked-import").exists());
	}

	@Test
	public void importsPackagedBundleAndRollsBackInvalidFixture() throws Exception {
		var jar = temp.newFile("fixtures.jar").toPath();
		var manifest = new Manifest();
		var attributes = manifest.getMainAttributes();
		attributes.put(Attributes.Name.MANIFEST_VERSION, "1.0");
		attributes.putValue("Bundle-ManifestVersion", "2");
		attributes.putValue("Bundle-SymbolicName", "org.eclipse.emf.parsley.ui.junit4.tests.fixtureJar");
		byte[] binary = { 0, (byte) 0xFF, (byte) 0x80 };
		try (var output = new JarOutputStream(Files.newOutputStream(jar), manifest)) {
			entry(output, FIXTURE + "/.project", readBundle(FIXTURE + "/.project"));
			entry(output, FIXTURE + "/" + PAYLOAD, readBundle(FIXTURE + "/" + PAYLOAD));
			entry(output, "raw.bin", binary);
			entry(output, "invalid/.project", description("harness-invalid-import", "").getBytes(StandardCharsets.UTF_8));
			entry(output, "invalid/bad:name", new byte[] { 1 });
		}
		// PDE can load the tests without starting their bundle.
		var frameworkContext = Platform.getBundle("org.eclipse.osgi").getBundleContext();
		Bundle packaged = frameworkContext.installBundle(jar.toUri().toString());
		try {
			var imported = importProject(packaged, FIXTURE);
			assertArrayEquals(readBundle(FIXTURE + "/" + PAYLOAD), read(imported.getFile(PAYLOAD)));
			assertArrayEquals(binary, read(createFileFromBundle(imported, "copied/raw.bin", packaged, "raw.bin")));
			var failure = assertThrows(CoreException.class, () -> importProject(packaged, "invalid"));
			assertTrue(failure.getMessage(), failure.getMessage().contains("bad:name"));
			var root = ResourcesPlugin.getWorkspace().getRoot();
			assertFalse(root.getProject("harness-invalid-import").exists());
			assertFalse(Files.exists(root.getLocation().toFile().toPath().resolve("harness-invalid-import")));
		} finally {
			packaged.uninstall();
		}
	}

	private static String description(String name, String extra) {
		return "<projectDescription><name>" + name + "</name>" + extra + "</projectDescription>";
	}

	private static void entry(JarOutputStream output, String name, byte[] bytes) throws Exception {
		output.putNextEntry(new JarEntry(name));
		output.write(bytes);
		output.closeEntry();
	}

	private static Bundle bundle() {
		return FrameworkUtil.getBundle(WorkspaceHarnessTest.class);
	}

	private static byte[] readBundle(String path) throws Exception {
		try (var input = bundle().getEntry(path).openStream()) {
			return input.readAllBytes();
		}
	}

	static byte[] read(IFile file) throws CoreException, IOException {
		try (var input = file.getContents()) {
			return input.readAllBytes();
		}
	}

	/**
	 * No-op nature used to verify fixture metadata.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class FixtureNature implements IProjectNature {
		private IProject project;

		@Override
		public void configure() {
		}

		@Override
		public void deconfigure() {
		}

		@Override
		public IProject getProject() {
			return project;
		}

		@Override
		public void setProject(IProject project) {
			this.project = project;
		}
	}

	/**
	 * No-op builder used to verify fixture metadata.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class FixtureBuilder extends IncrementalProjectBuilder {
		@Override
		protected IProject[] build(int kind, Map<String, String> args, IProgressMonitor monitor) {
			return null;
		}
	}
}
