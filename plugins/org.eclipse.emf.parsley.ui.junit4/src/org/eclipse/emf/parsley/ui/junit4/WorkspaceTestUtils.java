/*******************************************************************************
 * Copyright (c) 2026 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.ui.junit4;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.ICoreRunnable;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.Status;
import org.osgi.framework.Bundle;
import org.xml.sax.SAXException;

/**
 * Creates isolated test fixtures in the running Eclipse workspace. These
 * methods require workspace services and can be called without a workbench.
 * Callers own the resources returned by successful operations. Use a dedicated
 * test workspace and leave fixture sources unchanged while copying them.
 *
 * @author Lorenzo Bettini
 * @since 1.21
 */
public final class WorkspaceTestUtils {


	private WorkspaceTestUtils() {
	}

	/**
	 * Creates and opens a fresh project at the default workspace location.
	 *
	 * @param name the workspace project name
	 * @return the new open project
	 * @throws CoreException if the name is invalid, the destination already
	 *         exists in the workspace or on disk, or creation fails
	 */
	public static IProject createProject(String name) throws CoreException {
		IWorkspace workspace = ResourcesPlugin.getWorkspace();
		return createProject(workspace.newProjectDescription(name), null);
	}

	/**
	 * Creates a new UTF-8 text file and sets its Eclipse charset to UTF-8.
	 * Missing parent folders are created as needed.
	 *
	 * @param project the open local project in which to create the file
	 * @param relativePath the project-relative path using slash separators
	 * @param contents the text to encode as UTF-8
	 * @return the new workspace file
	 * @throws CoreException if any destination conflicts, the path crosses a
	 *         link, or the file or its folders cannot be created
	 */
	public static IFile createFile(IProject project, String relativePath, String contents) throws CoreException {
		return createFile(project, relativePath, contents.getBytes(StandardCharsets.UTF_8), StandardCharsets.UTF_8.name());
	}

	/**
	 * Replaces the contents of an existing file with UTF-8 text, as an external
	 * edit of the file would. Called outside a workspace operation, the
	 * resulting resource change is delivered to listeners before this method
	 * returns; their own deferred processing may still be pending.
	 *
	 * @param file the existing local file to overwrite, out of sync or not
	 * @param contents the text to encode as UTF-8
	 * @throws CoreException if the file does not exist, is not local or cannot be written
	 */
	public static void replaceFileContents(IFile file, String contents) throws CoreException {
		if (!file.exists()) {
			throw failure("Expected an existing file: " + file.getFullPath(), null);
		}
		file.setContents(new ByteArrayInputStream(contents.getBytes(StandardCharsets.UTF_8)), IResource.FORCE, null);
	}

	/**
	 * Copies a bundle entry byte for byte to a fresh workspace file.
	 *
	 * @param project the open local project in which to create the file
	 * @param relativePath the project-relative path using slash separators
	 * @param bundle the bundle containing the entry
	 * @param bundlePath the file path relative to the bundle root
	 * @return the new workspace file
	 * @throws CoreException if the entry cannot be read, a destination
	 *         conflicts, the path crosses a link, or creation fails
	 */
	public static IFile createFileFromBundle(IProject project, String relativePath, Bundle bundle, String bundlePath)
			throws CoreException {
		validateRelativePath(bundlePath);
		var entry = bundle.getEntry(bundlePath);
		if (entry == null) {
			throw failure("Missing entry " + bundlePath + " in " + bundle.getSymbolicName(), null);
		}
		byte[] contents;
		try (InputStream input = entry.openStream()) {
			contents = input.readAllBytes();
		} catch (IOException e) {
			throw failure("Cannot read bundle entry " + entry, e);
		}
		return createFile(project, relativePath, contents, null);
	}

	/**
	 * Imports a copy of a project into a fresh default workspace location.
	 * The fixture must have a .project description and contain ordinary files
	 * and directories. The project keeps its original description and name.
	 *
	 * @param fixtureDirectory the absolute path to the fixture root
	 * @return the new open project
	 * @throws CoreException if the fixture is invalid, includes links or
	 *         resource filters, the destination exists, or import fails
	 */
	public static IProject importProject(Path fixtureDirectory) throws CoreException {
		if (!fixtureDirectory.isAbsolute() || !Files.isDirectory(fixtureDirectory, LinkOption.NOFOLLOW_LINKS)) {
			throw failure("Expected an absolute fixture directory: " + fixtureDirectory, null);
		}
		Path descriptionFile = fixtureDirectory.resolve(IProjectDescription.DESCRIPTION_FILE_NAME);
		if (!Files.isRegularFile(descriptionFile, LinkOption.NOFOLLOW_LINKS)) {
			throw failure("Expected a regular project description: " + descriptionFile, null);
		}
		IProjectDescription description;
		try {
			byte[] contents = Files.readAllBytes(descriptionFile);
			var factory = DocumentBuilderFactory.newInstance();
			factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
			var document = factory.newDocumentBuilder().parse(new ByteArrayInputStream(contents));
			if (document.getElementsByTagName("linkedResources").getLength() > 0
					|| document.getElementsByTagName("filteredResources").getLength() > 0) {
				throw failure("Unsupported resource links or filters in " + descriptionFile, null);
			}
			description = ResourcesPlugin.getWorkspace().loadProjectDescription(new ByteArrayInputStream(contents));
		} catch (IOException | ParserConfigurationException | SAXException e) {
			throw failure("Cannot read project description " + descriptionFile, e);
		}
		description.setLocationURI(null);
		return createProject(description, fixtureDirectory);
	}

	/**
	 * Imports a project fixture from the root of an installed bundle.
	 * Exploded directories and packaged JARs are supported.
	 *
	 * @param bundle the bundle containing the fixture
	 * @param bundleDirectory the fixture directory relative to the bundle root
	 * @return the new open project in the default workspace location
	 * @throws CoreException if the bundle or fixture cannot be read, the fixture
	 *         uses unsupported resources, the destination exists, or import fails
	 */
	public static IProject importProject(Bundle bundle, String bundleDirectory) throws CoreException {
		validateRelativePath(bundleDirectory);
		Path location = FileLocator.getBundleFileLocation(bundle)
				.orElseThrow(() -> failure("Cannot locate bundle " + bundle.getSymbolicName(), null)).toPath();
		if (Files.isDirectory(location)) {
			Path fixture = location;
			for (String segment : bundleDirectory.split("/")) {
				fixture = fixture.resolve(segment);
				if (Files.isSymbolicLink(fixture)) {
					throw failure("Unsupported fixture directory link: " + fixture, null);
				}
			}
			return importProject(fixture);
		}
		return importArchive(location, bundleDirectory);
	}

	private static IProject importArchive(Path location, String bundleDirectory) throws CoreException {
		String fixture = bundleDirectory + " in " + location;
		FileSystem archive;
		try {
			archive = FileSystems.newFileSystem(location);
		} catch (IOException e) {
			throw failure("Cannot open project fixture " + fixture, e);
		}

		IProject imported;
		try {
			imported = importProject(archive.getPath("/").resolve(bundleDirectory));
		} catch (CoreException | RuntimeException | Error e) { // NOSONAR: we need to ensure closing the archive
			try {
				archive.close();
			} catch (IOException | RuntimeException cleanup) {
				e.addSuppressed(cleanup);
			}
			throw e;
		}

		try {
			archive.close();
		} catch (IOException | RuntimeException e) {
			CoreException failure = failure("Cannot close project fixture " + fixture, e);
			try {
				imported.delete(true, true, null);
			} catch (CoreException | RuntimeException cleanup) {
				failure.addSuppressed(cleanup);
			}
			throw failure;
		}
		return imported;
	}

	private static IProject createProject(IProjectDescription description, Path fixture) throws CoreException {
		IWorkspace workspace = ResourcesPlugin.getWorkspace();
		var status = workspace.validateName(description.getName(), IResource.PROJECT);
		if (!status.isOK()) {
			throw new CoreException(status);
		}
		IProject project = workspace.getRoot().getProject(description.getName());
		run(workspace, monitor -> {
			Path location = localPath(workspace.getRoot()).resolve(project.getName());
			requireAbsent(project, location);
			try {
				project.create(description, monitor);
				project.open(monitor);
				if (fixture != null) {
					copyFixture(fixture, project);
				}
			} catch (CoreException | RuntimeException e) {
				try {
					if (project.exists()) {
						project.delete(true, true, monitor);
					} else {
						Files.deleteIfExists(location.resolve(IProjectDescription.DESCRIPTION_FILE_NAME));
						Files.deleteIfExists(location);
					}
				} catch (CoreException | IOException | RuntimeException cleanup) {
					e.addSuppressed(cleanup);
				}
				throw e;
			}
		});
		return project;
	}

	private static void copyFixture(Path fixture, IProject project) throws CoreException {
		try (var paths = Files.walk(fixture)) {
			var entries = paths.iterator();
			while (entries.hasNext()) {
				Path entry = entries.next();
				String relative = fixture.relativize(entry).toString().replace(entry.getFileSystem().getSeparator(), "/");
				if (relative.isEmpty() || relative.equals(IProjectDescription.DESCRIPTION_FILE_NAME)) {
					continue;
				}
				IPath path = validateRelativePath(relative);
				BasicFileAttributes attributes = Files.readAttributes(entry, BasicFileAttributes.class,
						LinkOption.NOFOLLOW_LINKS);
				if (attributes.isDirectory()) {
					IFolder folder = project.getFolder(path);
					requireAbsent(folder);
					folder.create(false, true, null);
				} else if (attributes.isRegularFile()) {
					IFile file = project.getFile(path);
					requireAbsent(file);
					try (InputStream contents = Files.newInputStream(entry)) {
						file.create(contents, false, null);
					}
				} else {
					throw failure("Unsupported fixture entry: " + entry, null);
				}
			}
		} catch (IOException | UncheckedIOException e) {
			throw failure("Cannot copy fixture " + fixture, e);
		}
	}

	private static IFile createFile(IProject project, String relativePath, byte[] contents, String charset)
			throws CoreException {
		IPath path = validateRelativePath(relativePath);
		IFile file = project.getFile(path);
		run(project.getWorkspace(), monitor -> {
			if (!project.isAccessible() || Files.isSymbolicLink(localPath(project))) {
				throw failure("Expected an open local project: " + project.getFullPath(), null);
			}
			List<IResource> created = new ArrayList<>();
			try {
				createParentFolders(project, path, created, monitor);
				requireAbsent(file);
				created.add(file);
				file.create(new ByteArrayInputStream(contents), false, monitor);
				if (charset != null) {
					file.setCharset(charset, monitor);
				}
			} catch (CoreException | RuntimeException e) {
				rollbackCreatedResources(created, monitor, e);
				throw e;
			}
		});
		return file;
	}

	private static void createParentFolders(IProject project, IPath filePath, List<IResource> created,
			IProgressMonitor monitor) throws CoreException {
		for (int i = 1; i < filePath.segmentCount(); i++) {
			IFolder folder = project.getFolder(filePath.uptoSegment(i));
			if (folder.isLinked() || folder.isVirtual() || Files.isSymbolicLink(localPath(folder))) {
				throw failure("Unsupported destination folder: " + folder.getFullPath(), null);
			}
			if (!folder.exists()) {
				requireAbsent(folder);
				created.add(folder);
				folder.create(false, true, monitor);
			}
		}
	}

	private static void rollbackCreatedResources(List<IResource> created, IProgressMonitor monitor, Throwable failure) {
		for (IResource resource : created.reversed()) {
			try {
				if (resource.exists()) {
					resource.delete(true, monitor);
				} else {
					Files.deleteIfExists(localPath(resource));
				}
			} catch (CoreException | IOException | RuntimeException cleanup) {
				failure.addSuppressed(cleanup);
			}
		}
	}

	private static IPath validateRelativePath(String path) throws CoreException {
		for (String segment : path.split("/", -1)) {
			if (segment.isEmpty() || segment.equals(".") || segment.equals("..")
					|| segment.contains(":") || segment.contains("\\")) {
				throw failure("Expected a relative resource path: " + path, null);
			}
			var status = ResourcesPlugin.getWorkspace().validateName(segment, IResource.FILE);
			if (!status.isOK()) {
				throw new CoreException(status);
			}
		}
		return IPath.fromOSString(path);
	}

	private static void requireAbsent(IResource resource) throws CoreException {
		requireAbsent(resource, localPath(resource));
	}

	private static void requireAbsent(IResource resource, Path location) throws CoreException {
		if (resource.exists() || !Files.notExists(location, LinkOption.NOFOLLOW_LINKS)) {
			throw failure("Workspace destination already exists or is inaccessible: " + resource.getFullPath(), null);
		}
	}

	private static Path localPath(IResource resource) throws CoreException {
		IPath location = resource.getLocation();
		if (location == null) {
			throw failure("No local location for " + resource.getFullPath(), null);
		}
		return location.toFile().toPath();
	}

	private static void run(IWorkspace workspace, ICoreRunnable operation) throws CoreException {
		workspace.run(operation, workspace.getRoot(), IWorkspace.AVOID_UPDATE, null);
	}

	private static CoreException failure(String message, Throwable cause) {
		return new CoreException(Status.error(message, cause));
	}
}
