/*******************************************************************************
 * Copyright (c) 2027 Lorenzo Bettini and others.
 * All rights reserved. This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which is available at
 * https://www.eclipse.org/legal/epl-2.0
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.emf.parsley.junit4.tests;

import static org.eclipse.emf.parsley.junit4.ui.util.ContentAssistTestUtils.acceptProposal;
import static org.eclipse.emf.parsley.junit4.ui.util.ContentAssistTestUtils.openContentAssist;
import static org.eclipse.emf.parsley.junit4.ui.util.ContentAssistTestUtils.proposalLabels;
import static org.eclipse.emf.parsley.junit4.ui.util.SwtControlActions.sendKeyDown;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.eclipse.emf.parsley.junit4.AbstractEmfParsleyShellBasedTest;
import org.eclipse.jface.bindings.keys.KeyStroke;
import org.eclipse.jface.fieldassist.ContentProposal;
import org.eclipse.jface.fieldassist.ContentProposalAdapter;
import org.eclipse.jface.fieldassist.IContentProposal;
import org.eclipse.jface.fieldassist.TextContentAdapter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.Test;

/**
 * Exercises the content assist operations on a live JFace popup.
 *
 * @author Lorenzo Bettini
 */
public class ContentAssistTestUtilsTest extends AbstractEmfParsleyShellBasedTest {

	@Test
	public void acceptsProposalByExactLabelBesideAnotherChildShell() {
		syncExecVoid(() -> {
			var otherShell = new Shell(getShell());
			var text = new Text(getShell(), SWT.SINGLE);
			var accepted = new ArrayList<String>();
			installContentAssist(text, "Book", "Book on tape")
					.addContentProposalListener(proposal -> accepted.add(proposal.getLabel()));

			var popup = openContentAssist(text);
			assertNotSame(otherShell, popup);
			assertEquals(List.of("Book", "Book on tape"), proposalLabels(popup));
			acceptProposal(popup, "Book on tape");

			assertEquals(List.of("Book on tape"), accepted);
			assertEquals("content of Book on tape", text.getText());
			assertTrue(popup.isDisposed());
			assertFalse(otherShell.isDisposed());
		});
	}

	@Test
	public void rejectsMissingAndAmbiguousLabelsWithoutAccepting() {
		syncExecVoid(() -> {
			var text = new Text(getShell(), SWT.SINGLE);
			installContentAssist(text, "Book", "Book", "Book on tape");
			var popup = openContentAssist(text);

			assertThrows(AssertionError.class, () -> acceptProposal(popup, "on tape"));
			assertThrows(AssertionError.class, () -> acceptProposal(popup, "Book"));

			assertFalse(popup.isDisposed());
			assertEquals("", text.getText());
			popup.close();
			assertThrows(AssertionError.class, () -> proposalLabels(popup));
		});
	}

	@Test
	public void requiresNewPopup() {
		syncExecVoid(() -> {
			new Shell(getShell());
			var text = new Text(getShell(), SWT.SINGLE);

			assertThrows(AssertionError.class, () -> openContentAssist(text));
		});
	}

	@Test
	public void deliversKeyDownWithModifiers() {
		syncExecVoid(() -> {
			var text = new Text(getShell(), SWT.SINGLE);
			var received = new ArrayList<List<Integer>>();
			text.addListener(SWT.KeyDown,
					event -> received.add(List.of(event.stateMask, event.keyCode, (int) event.character)));

			sendKeyDown(text, SWT.CTRL, ' ');
			sendKeyDown(text, SWT.NONE, SWT.ESC);

			assertEquals(List.of(List.of(SWT.CTRL, (int) ' ', (int) ' '),
					List.of(SWT.NONE, (int) SWT.ESC, (int) SWT.ESC)), received);
			text.dispose();
			assertThrows(AssertionError.class, () -> sendKeyDown(text, SWT.NONE, SWT.ESC));
		});
	}

	private static ContentProposalAdapter installContentAssist(Text text, String... labels) {
		var proposals = Arrays.stream(labels)
				.map(label -> new ContentProposal("content of " + label, label, null))
				.toArray(IContentProposal[]::new);
		var adapter = new ContentProposalAdapter(text, new TextContentAdapter(), (contents, position) -> proposals,
				KeyStroke.getInstance(SWT.CTRL, ' '), null);
		adapter.setProposalAcceptanceStyle(ContentProposalAdapter.PROPOSAL_REPLACE);
		return adapter;
	}
}
