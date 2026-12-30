package com.davidevecchi.tabsets.ui;

import com.davidevecchi.tabsets.TabSetService;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.DialogWrapper;
import org.jetbrains.annotations.Nullable;

import javax.swing.Action;
import javax.swing.DefaultListModel;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

/**
 * Confirmation dialog listing the missing files that would be removed from a tab set.
 */
final class RemoveMissingFilesDialog extends DialogWrapper {

	/**
	 * Minimum number of visible rows of the missing-files list.
	 */
	private static final int MINIMUM_VISIBLE_ROWS = 3;
	
	/**
	 * Maximum number of visible rows of the missing-files list before it scrolls.
	 */
	private static final int MAXIMUM_VISIBLE_ROWS = 10;
	
	/**
	 * Preferred width of the scrollable missing-files list.
	 */
	private static final int LIST_WIDTH = 560;
	
	/**
	 * Preferred height of the scrollable missing-files list.
	 */
	private static final int LIST_HEIGHT = 180;
	
	/**
	 * Display name of the tab set whose missing files would be removed.
	 */
	private final String tabSetName;
	
	/**
	 * Missing stored paths listed in the dialog, in tab set order.
	 */
	private final List<String> missingPaths;
	
	/**
	 * Creates the confirmation dialog.
	 *
	 * @param project the project owning the dialog.<br>
	 *
	 * @param tabSetName {@link #tabSetName}.<br>
	 *
	 * @param missingPaths {@link #missingPaths}.
	 */
	private RemoveMissingFilesDialog(Project project, String tabSetName, List<String> missingPaths) {
	
		super(project, true);
		
		this.tabSetName = tabSetName;
		
		this.missingPaths = missingPaths == null ? new ArrayList<>() : new ArrayList<>(missingPaths);
		
		init();
		
		setTitle("Remove Missing Files from Set");
		
		getOKAction().putValue(Action.NAME, "Remove");
	}
	
	/**
	 * Shows the confirmation dialog and returns whether the user confirmed the removal.
	 *
	 * @param project the project owning the dialog.<br>
	 *
	 * @param tabSetName the display name of the tab set whose missing files would be removed.<br>
	 *
	 * @param missingPaths the stored paths of the missing files to list.
	 *
	 * @return {@code true} when the user confirmed the removal.
	 */
	public static boolean confirm(Project project, String tabSetName, List<String> missingPaths) {
	
		final RemoveMissingFilesDialog dialog = new RemoveMissingFilesDialog(project, tabSetName, missingPaths);
		
		final boolean result = dialog.showAndGet();
		
		return result;
	}
	
	/**
	 * Builds the dialog content with the explanation and the scrollable list of missing files.
	 *
	 * @return the center panel of the dialog.
	 */
	@Override
	protected @Nullable JComponent createCenterPanel() {
	
		final DefaultListModel<String> model = new DefaultListModel<>();
		
		for (String path : this.missingPaths) {
		
			model.addElement(TabSetService.tabName(path) + " \u2014 " + path);
		}
		final JList<String> list = new JList<>(model);
		
		list.setVisibleRowCount(Math.min(MAXIMUM_VISIBLE_ROWS, Math.max(MINIMUM_VISIBLE_ROWS, this.missingPaths.size())));
		
		final JScrollPane scrollPane = new JScrollPane(list);
		
		scrollPane.setPreferredSize(new Dimension(LIST_WIDTH, LIST_HEIGHT));
		
		final StringBuilder messageBuilder = new StringBuilder();
		
		messageBuilder.append("The following ");
		
		messageBuilder.append(TabSetService.fileCountText(this.missingPaths.size()));
		
		if (this.missingPaths.size() == 1) {
		
			messageBuilder.append(" no longer exists");
		}
		else {
		
			messageBuilder.append(" no longer exist");
		}
		messageBuilder.append(" and will be removed from tab set '");
		
		messageBuilder.append(this.tabSetName);
		
		messageBuilder.append("':");
		
		final JLabel messageLabel = new JLabel(messageBuilder.toString());
		
		final JPanel panel = new JPanel(new BorderLayout(0, 8));
		
		panel.add(messageLabel, BorderLayout.NORTH);
		
		panel.add(scrollPane, BorderLayout.CENTER);
		
		final JComponent result = panel;
		
		return result;
	}
	
}
