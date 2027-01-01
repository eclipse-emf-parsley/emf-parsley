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
 * Lorenzo Bettini - Initial contribution and API
 *******************************************************************************/
package org.eclipse.emf.parsley.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertCellText;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.columnHeaders;
import static org.eclipse.emf.parsley.junit4.ui.util.ViewerAssertions.assertAndGetUniqueItemByData;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.common.util.URI;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.resource.Resource;
import org.eclipse.emf.edit.domain.AdapterFactoryEditingDomain;
import org.eclipse.emf.edit.domain.EditingDomain;
import org.eclipse.emf.parsley.edit.domain.SingletonAdapterFactoryEditingDomainProvider;
import org.eclipse.emf.parsley.edit.ui.provider.ViewerContentProvider;
import org.eclipse.emf.parsley.examples.library.EXTLibraryPackage;
import org.eclipse.emf.parsley.examples.library.Library;
import org.eclipse.emf.parsley.viewers.ViewerFactory;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.IContentProvider;
import org.eclipse.jface.viewers.StructuredViewer;
import org.eclipse.jface.viewers.TreeViewer;
import org.eclipse.jface.viewers.TreeViewerColumn;
import org.eclipse.swt.SWT;
import org.junit.Test;

import com.google.inject.Injector;
import com.google.inject.Provider;

public class ViewerFactoryTest extends AbstractViewerTest {

	private Injector injector;

	private static final String LOCAL_EMPTY_RESOURCE_URI = "resources/EmptyResource.xmi";

	@Override
	public void setupViewerStuff() {
		super.setupViewerStuff();
		// make sure we use a @Singleton adapter factory editing domain
		// so that we can setup its resource set
		injector = createInjector(new EmfParsleyGuiceModuleForTesting() {
			@Override
			public Class<? extends Provider<AdapterFactoryEditingDomain>> provideAdapterFactoryEditingDomain() {
				return SingletonAdapterFactoryEditingDomainProvider.class;
			}

			@Override
			public Class<? extends IContentProvider> bindIContentProvider() {
				return LibraryContentProvider.class;
			}
		});
		createViewerFactory(injector);
	}

	@Test
	public void testInitializeWithUri() {
		var editingDomain = injector.getInstance(EditingDomain.class);
		fixtures.setupResouceFactory(editingDomain.getResourceSet());
		viewerFactory.initialize(treeViewer, fixtures.createTestResourceURI());
		syncExecVoid(() -> {
			assertEquals(1, treeViewer.getTree().getItems().length);
		});
	}

	@Test
	public void testInitializeWithEditingDomain() {
		var editingDomain = injector.getInstance(EditingDomain.class);
		// use a resource that is physically present in the file system
		// i.e., something stored in the git repository
		var resourceSet = fixtures.setupResouceFactory(editingDomain.getResourceSet());
		resourceSet.getResource(URI.createURI(LOCAL_EMPTY_RESOURCE_URI), true);
		viewerFactory.initialize(treeViewer, editingDomain);
		syncExecVoid(() -> {
			assertEquals(1, treeViewer.getTree().getItems().length);
		});
	}

	@Test
	public void testInitializeWithObject() {
		viewerFactory.initialize(treeViewer, testContainer);
		syncExecVoid(() -> {
			assertEquals(numOfElements * 3, treeViewer.getTree().getItems().length);
		});
	}

	@Test
	public void testCreateTableViewer() {
		tableViewer = viewerFactory.createTableViewer(getShell(), SWT.BORDER, fixtures.getTestPackage().getClassWithName());
		tableViewer.setInput(testContainer);
		syncExecVoid(() -> {
			assertEquals(numOfElements, tableViewer.getTable().getItems().length);
		});
	}

	@Test
	public void testCreateTreeViewerWithColumns() {
		treeViewer = viewerFactory.createTreeViewerWithColumns(getShell(), fixtures.getTestPackage().getClassForControls(), testContainer);
		syncExecVoid(() -> {
			// the tree contains all the elements, independently from
			// the eclass for representing the table columns
			assertEquals(numOfElements * 3, treeViewer.getTree().getItemCount());
			// the first column is the tree so we skip it
			// the first feature of ClassForControls
			assertEquals("booleanFeature", treeViewer.getTree().getColumns()[1].getText());
			assertEquals("booleanObjectFeature", treeViewer.getTree().getColumns()[2].getText());
		});
	}

	@Test
	public void testInitialCellsInTreeWithColumns() {
		var resource = libraryResource();
		var library = (Library) resource.getContents().getFirst();
		var writer = library.getWriters().getFirst();
		syncExecVoid(() -> {
			var viewer = viewerFactory.createTreeViewerWithColumns(getShell(), EXTLibraryPackage.Literals.WRITER, resource);
			assertSame(resource, viewer.getInput());
			var tree = viewer.getTree();
			assertTrue(tree.getHeaderVisible());
			assertEquals(List.of("", "address", "firstName", "lastName", "name", "books"), columnHeaders(tree));
			var root = assertAndGetUniqueItemByData(tree.getItems(), library);
			assertFalse(root.getExpanded());
			assertCellText(root, "address", "Library's address");

			viewer.expandToLevel(library, 1);
			assertTrue(root.getExpanded());
			var child = assertAndGetUniqueItemByData(root.getItems(), writer);
			assertCellText(child, "name", "Lorenzo Bettini");
			assertCellText(child, "address", "writer's address");
		});
	}

	@Test
	public void testInitialLabelInTreeWithoutColumns() {
		var resource = libraryResource();
		var library = (Library) resource.getContents().getFirst();
		syncExecVoid(() -> {
			viewerFactory.initialize(treeViewer, resource);
			assertSame(resource, treeViewer.getInput());
			var tree = treeViewer.getTree();
			assertEquals(0, tree.getColumnCount());
			var root = assertAndGetUniqueItemByData(tree.getItems(), library);
			assertFalse(root.getExpanded());
			assertEquals("Library My Library", root.getText());

			treeViewer.expandToLevel(library, 1);
			assertTrue(root.getExpanded());
			var child = assertAndGetUniqueItemByData(root.getItems(), library.getWriters().getFirst());
			assertEquals("Writer Lorenzo Bettini", child.getText());
		});
	}

	@Test
	public void testCustomColumnBuilderReceivesInitializedViewer() {
		var resource = libraryResource();
		var library = (Library) resource.getContents().getFirst();
		var calls = new ArrayList<String>();
		var factory = new ViewerFactory() {
			@Override
			public void initialize(StructuredViewer viewer, Object input) {
				calls.add("initialize");
				assertSame(resource, input);
				super.initialize(viewer, input);
			}

			@Override
			public void buildColumns(TreeViewer viewer, EClass type) {
				calls.add("buildColumns");
				assertSame(resource, viewer.getInput());
				assertSame(EXTLibraryPackage.Literals.WRITER, type);
				assertAndGetUniqueItemByData(viewer.getTree().getItems(), library);
				super.buildColumns(viewer, type);
				var column = new TreeViewerColumn(viewer, SWT.NONE);
				column.getColumn().setText("custom");
				column.setLabelProvider(new ColumnLabelProvider() {
					@Override
					public String getText(Object element) {
						return element == library ? "Custom library" : "";
					}
				});
			}
		};
		injector.injectMembers(factory);
		syncExecVoid(() -> {
			var viewer = factory.createTreeViewerWithColumns(getShell(), EXTLibraryPackage.Literals.WRITER, resource);
			assertEquals(List.of("initialize", "buildColumns"), calls);
			assertSame(resource, viewer.getInput());
			var root = assertAndGetUniqueItemByData(viewer.getTree().getItems(), library);
			assertFalse(root.getExpanded());
			assertCellText(root, "custom", "Custom library");
		});
	}

	private Resource libraryResource() {
		var resource = fixtures.createResource();
		var library = fixtures.getLibrary();
		library.setName("My Library");
		library.setAddress("Library's address");
		var writer = library.getWriters().getFirst();
		writer.setFirstName("Lorenzo");
		writer.setLastName("Bettini");
		writer.setAddress("writer's address");
		resource.getContents().add(library);
		return resource;
	}

	@Test
	public void testBuildColumnsWithFeatures() {
		viewerFactory.buildColumns(
			treeViewer,
			Arrays.asList(fixtures.getTestPackage().getClassForControls_BooleanFeature(), fixtures.getTestPackage().getClassForControls_BooleanObjectFeature())
		);
		viewerFactory.initialize(treeViewer, fixtures.getTestPackage().getClassForControls());
		syncExecVoid(() -> {
			// the first column is the tree so we skip it
			// custom caption
			assertEquals("booleanFeature", treeViewer.getTree().getColumns()[1].getText());
			assertEquals("booleanObjectFeature", treeViewer.getTree().getColumns()[2].getText());
		});
	}

	/**
	 * Exposes Library writers as model objects, as the Library Edit bundle does in the workbench.
	 *
	 * @author Lorenzo Bettini
	 */
	public static class LibraryContentProvider extends ViewerContentProvider {
		@Override
		public Object[] getChildren(Object element) {
			if (element instanceof Library library) {
				return library.getWriters().toArray();
			}
			return super.getChildren(element);
		}
	}
}
