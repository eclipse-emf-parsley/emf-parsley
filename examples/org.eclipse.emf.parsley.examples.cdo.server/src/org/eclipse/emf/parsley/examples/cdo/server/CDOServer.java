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
 * Francesco Guidieri - initial API and implementation
 *******************************************************************************/
package org.eclipse.emf.parsley.examples.cdo.server;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.eclipse.emf.cdo.server.CDOServerUtil;
import org.eclipse.emf.cdo.server.IRepository;
import org.eclipse.emf.cdo.server.IStore;
import org.eclipse.emf.cdo.server.mem.MEMStoreUtil;
import org.eclipse.net4j.util.container.IManagedContainer;
import org.eclipse.net4j.util.om.OMPlatform;
import org.eclipse.net4j.util.om.log.PrintLogHandler;

/**
 * This class is intended to be used as a CDO server in Memory for tests
 * 
 * @author Francesco Guidieri
 *
 */
public class CDOServer {
	
	private static final String DEFAULT_PORT = "2036";

	public static void startMemoryRepository(String repoName){
		startMemoryRepository(repoName, DEFAULT_PORT);
	}
	
	public static void startMemoryRepository(String repoName, String port) {
		OMPlatform.INSTANCE.addLogHandler(PrintLogHandler.CONSOLE);
		OMPlatform.INSTANCE.setDebugging(true);
		IStore store = MEMStoreUtil.createMEMStore();

		Map<String, String> props = new HashMap<String, String>();
		props.put(IRepository.Props.OVERRIDE_UUID, repoName);

		IRepository repository = CDOServerUtil.createRepository(repoName, store,	props);
		try {
			CDOServerUtil.addRepository(IManagedContainer.INSTANCE, repository);
		} catch (Throwable e) {
			System.err.println(e);
		}

		IManagedContainer.INSTANCE.getElement("org.eclipse.net4j.acceptors",	"tcp", "0.0.0.0:"+port);
		
		System.out.println(repository + " started!");
	}

	public static void main(String[] args) {
		startMemoryRepository("demo", "2037");
		try {
			TimeUnit.DAYS.sleep(1);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
	}

}
