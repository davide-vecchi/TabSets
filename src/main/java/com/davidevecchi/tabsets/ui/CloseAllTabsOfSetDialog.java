package com.davidevecchi.tabsets.ui;

import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.DialogWrapper;
import org.jetbrains.annotations.Nullable;

import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.List;

/**
 * Confirmation dialog for closing all currently open editor tabs of a chosen saved tab set.
 */
public final class CloseAllTabsOfSetDialog extends DialogWrapper {

	/**
	 * Non-editable drop-down list of saved tab set names.
	 */
	private final ComboBox<String> tabSetCombo;
	
	/**
	 * Creates the dialog with the saved tab set names and the preselected name.
	 *
	 * @param project the project owning the dialog.<br>
	 *
	 * @param tabSetNames the saved tab set names to offer in the drop-down list.<br>
	 *
	 * @param preselectedName the name to preselect when present, may be {@code null}.
	 */
	private CloseAllTabsOfSetDialog(Project project, List<String> tabSetNames, String preselectedName) {
	
		super(project, true);
		
		final String[] nameArray = tabSetNames.toArray(new String[0]);
		
		this.tabSetCombo = new ComboBox<>(nameArray);
		
		this.tabSetCombo.setEditable(false);
		
		if (preselectedName != null) {
		
			this.tabSetCombo.setSelectedItem(preselectedName);
		}
		init();
		
		setTitle("Close All Tabs of a Set");
		
		getOKAction().putValue(Action.NAME, "Close");
	}
	
	/**
	 * Shows the confirmation dialog and returns the chosen tab set name.
	 *
	 * @param project the project owning the dialog.<br>
	 *
	 * @param tabSetNames the saved tab set names to offer in the drop-down list.<br>
	 *
	 * @param preselectedName the name to preselect when present, may be {@code null}.
	 *
	 * @return the chosen display name, or {@code null} when the dialog was canceled.
	 */
	public static String chooseTabSet(Project project, List<String> tabSetNames, String preselectedName) {
	
		final CloseAllTabsOfSetDialog dialog = new CloseAllTabsOfSetDialog(project, tabSetNames, preselectedName);
		
		final String result;
		
		if (dialog.showAndGet()) {
		
			result = (String) dialog.tabSetCombo.getSelectedItem();
		}
		else {
		
			result = null;
		}
		return result;
	}
	
	/**
	 * Builds the dialog content with the tab set drop-down list.
	 *
	 * @return the center panel of the dialog.
	 */
	@Override
	protected @Nullable JComponent createCenterPanel() {
	
		final JPanel panel = new JPanel(new BorderLayout(8, 8));
		
		panel.add(new JLabel("Tab set:"), BorderLayout.WEST);
		
		panel.add(this.tabSetCombo, BorderLayout.CENTER);
		
		final JComponent result = panel;
		
		return result;
	}
	
}
