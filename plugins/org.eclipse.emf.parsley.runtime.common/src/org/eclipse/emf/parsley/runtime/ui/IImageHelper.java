/*******************************************************************************
 * Copyright (c) 2008, 2013, 2026 itemis AG (http://www.itemis.eu) and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 * itemis AG - Initial contribution and API
 * Lorenzo Bettini - added convertToImage
 *******************************************************************************/
package org.eclipse.emf.parsley.runtime.ui;

import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.graphics.Image;

import com.google.inject.ImplementedBy;

/**
 * IImageHelper defines the signatures of getImage methods for retrieving {@link Image} given their
 * name or {@link ImageDescriptor}.
 * @author Sebastian Zarnekow
 * @author Michael Clay
 * @author Lorenzo Bettini - added convertToImage
 */
@ImplementedBy(IImageHelper.NullImageHelper.class)
public interface IImageHelper {

	Image getImage(String name);

	Image getImage(ImageDescriptor imageDescriptor);

	/**
	 * @param imageSpecification
	 *            a {@link String}, an {@link ImageDescriptor} or an
	 *            {@link Image}
	 * @return the {@link Image} associated with the description or
	 *         <code>null</code>
	 */
	Image convertToImage(Object imageSpecification);

	class NullImageHelper implements IImageHelper {

		@Override
		public Image getImage(String name) {
			return null;
		}

		@Override
		public Image getImage(ImageDescriptor imageDescriptor) {
			return null;
		}

		@Override
		public Image convertToImage(Object imageDescription) {
			return null;
		}

	}

}
