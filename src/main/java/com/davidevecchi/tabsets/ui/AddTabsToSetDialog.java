package com.davidevecchi.tabsets.ui;

import com.davidevecchi.tabsets.TabSet;
import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetsState;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.List;


// @formatter:off


/**
 * Drop-down dialog that adds the selected editor tabs to an existing tab set and makes that set current.
 */
public final class AddTabsToSetDialog extends DialogWrapper {

	/**
	 * The project owning the dialog.
	 */
	private final Project project;
	
	/**
	 * The files to add to the chosen tab set.
	 */
	private final List<VirtualFile> files;
	
	/**
	 * Project-level persistent state of the plugin.
	 */
	private final TabSetsState state;
	
	/**
	 * Non-editable drop-down list of existing tab set names.
	 */
	private final ComboBox<String> setCombo;
	
	/**
	 * Creates the dialog with the existing tab set names, preselecting the current tab set when one exists.
	 *
	 * @param project {@link #project}.<br>
	 *
	 * @param files {@link #files}.
	 */
	public AddTabsToSetDialog(Project project, List<VirtualFile> files) {
	
		super(project, true);
		this.project = project;
		this.files = files;
		this.state = TabSetsState.getInstance(project);
		final String[] names = this.state.getNames().toArray(new String[0]);
		this.setCombo = new ComboBox<>(names);
		this.setCombo.setEditable(false);
		final TabSet current = this.state.getCurrentTabSet();
		if (current != null) {
		
			this.setCombo.setSelectedItem(current.name);
		}
		setTitle("Add Tab to Set");
		init();
		setOKButtonText("Add and Make Current");
	}
	
	/**
	 * Creates the center panel with the tab set drop-down.
	 *
	 * @return the center panel of the dialog.
	 */
	@Override
	protected JComponent createCenterPanel() {
	
		final JPanel panel = new JPanel(new BorderLayout(8, 8));
		panel.add(new JLabel("Tab set:"), BorderLayout.WEST);
		panel.add(this.setCombo, BorderLayout.CENTER);
		final JComponent result = panel;
		return result;
	}
	
	/**
	 * Adds the files to the selected tab set and makes it current, or reports a missing selection.
	 */
	@Override
	protected void doOKAction() {
	
		final String selectedName = (String) this.setCombo.getSelectedItem();
		final TabSet tabSet = selectedName == null ? null : this.state.findByName(selectedName);
		if (tabSet == null) {
		
			setErrorText("Select a tab set.");
		}
		else {
		
			TabSetService.addTabsToSet(this.project, tabSet, this.files, true);
			super.doOKAction();
		}
	}
	
}
