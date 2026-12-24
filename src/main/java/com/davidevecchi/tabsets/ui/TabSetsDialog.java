package com.davidevecchi.tabsets.ui;

import com.davidevecchi.tabsets.TabSet;
import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetService.CaptureResult;
import com.davidevecchi.tabsets.TabSetsSettings;
import com.davidevecchi.tabsets.TabSetsState;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.ui.ComboBox;
import com.intellij.openapi.ui.DialogWrapper;
import com.intellij.openapi.ui.Messages;
import com.intellij.ui.components.JBTextField;
import com.intellij.util.ui.FormBuilder;
import org.jetbrains.annotations.NotNull;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.util.List;


// @formatter:off


/**
 * Combined dialog for saving, updating (overwriting) and loading tab sets.
 */
public final class TabSetsDialog extends DialogWrapper {

	/**
	 * Operations available in the dialog.
	 */
	public enum Operation {
	
		/**
		 * Saves the current open tabs as a new tab set or overwrites an existing one after confirmation.
		 */
		SAVE,
		
		/**
		 * Updates (overwrites) an existing tab set selected from the drop-down list.
		 */
		UPDATE,
		
		/**
		 * Loads an existing tab set selected from the drop-down list.
		 */
		LOAD
		
	}
	
	/**
	 * The project owning the dialog.
	 */
	private final Project project;
	
	/**
	 * Project-level persistent state of the plugin.
	 */
	private final TabSetsState state;
	
	/**
	 * Name field used by the Save operation.
	 */
	private final JBTextField nameField = new JBTextField(30);
	
	/**
	 * Non-editable drop-down list of existing tab set names used by the Update operation.
	 */
	private final ComboBox<String> updateCombo;
	
	/**
	 * Non-editable drop-down list of existing tab set names used by the Load operation.
	 */
	private final ComboBox<String> loadCombo;
	
	/**
	 * Radio button selecting the Save operation.
	 */
	private final JRadioButton saveRadio = new JRadioButton("Save current tabs");
	
	/**
	 * Radio button selecting the Update operation.
	 */
	private final JRadioButton updateRadio = new JRadioButton("Update existing tab set");
	
	/**
	 * Radio button selecting the Load operation.
	 */
	private final JRadioButton loadRadio = new JRadioButton("Load tab set");
	
	/**
	 * Checkbox choosing replacing mode ({@code true}) or additive mode ({@code false}) for loading.
	 */
	private final JCheckBox closeEditorsCheckBox = new JCheckBox("Close editors not in the set before loading (replacing mode)");
	
	/**
	 * Card panel holding the operation-specific controls.
	 */
	private final JPanel cardsPanel = new JPanel(new CardLayout());
	
	/**
	 * Creates the dialog showing the given initial operation.
	 *
	 * @param project {@link #project}.<br>
	 *
	 * @param initialOperation the operation initially selected.
	 */
	public TabSetsDialog(Project project, Operation initialOperation) {
	
		super(project, true);
		this.project = project;
		this.state = TabSetsState.getInstance(project);
		final List<String> names = this.state.getNames();
		final String[] nameArray = names.toArray(new String[0]);
		this.updateCombo = new ComboBox<>(nameArray);
		this.updateCombo.setEditable(false);
		this.loadCombo = new ComboBox<>(nameArray);
		this.loadCombo.setEditable(false);
		this.closeEditorsCheckBox.setSelected(TabSetsSettings.getInstance().isCloseEditorsOnLoad());
		final ButtonGroup group = new ButtonGroup();
		group.add(this.saveRadio);
		group.add(this.updateRadio);
		group.add(this.loadRadio);
		this.saveRadio.addActionListener(event -> showCard(Operation.SAVE));
		this.updateRadio.addActionListener(event -> showCard(Operation.UPDATE));
		this.loadRadio.addActionListener(event -> showCard(Operation.LOAD));
		if (initialOperation == Operation.SAVE) {
		
			this.saveRadio.setSelected(true);
		}
		else if (initialOperation == Operation.UPDATE) {
		
			this.updateRadio.setSelected(true);
		}
		else {
		
			this.loadRadio.setSelected(true);
		}
		setTitle("TabSets");
		init();
		showCard(initialOperation);
	}
	
	/**
	 * Creates the center panel with the operation radio buttons, the operation-specific cards and the load mode
	 * checkbox.
	 *
	 * @return the center panel of the dialog.
	 */
	@Override
	protected JComponent createCenterPanel() {
	
		final JPanel savePanel = new JPanel(new BorderLayout(8, 8));
		savePanel.add(new JLabel("Name:"), BorderLayout.WEST);
		savePanel.add(this.nameField, BorderLayout.CENTER);
		final JPanel updatePanel = new JPanel(new BorderLayout(8, 8));
		updatePanel.add(new JLabel("Tab set:"), BorderLayout.WEST);
		updatePanel.add(this.updateCombo, BorderLayout.CENTER);
		final JPanel loadPanel = new JPanel(new BorderLayout(8, 8));
		loadPanel.add(new JLabel("Tab set:"), BorderLayout.WEST);
		loadPanel.add(this.loadCombo, BorderLayout.CENTER);
		this.cardsPanel.add(savePanel, Operation.SAVE.name());
		this.cardsPanel.add(updatePanel, Operation.UPDATE.name());
		this.cardsPanel.add(loadPanel, Operation.LOAD.name());
		final JPanel operationPanel = new JPanel(new GridLayout(1, 3, 8, 0));
		operationPanel.add(this.saveRadio);
		operationPanel.add(this.updateRadio);
		operationPanel.add(this.loadRadio);
		final JComponent result = FormBuilder.createFormBuilder()
			.addLabeledComponent("Operation:", operationPanel)
			.addComponent(this.cardsPanel, 8)
			.addComponent(this.closeEditorsCheckBox, 8)
			.getPanel();
		return result;
	}
	
	/**
	 * Validates the selected operation, persists the load mode setting and performs the operation when valid.
	 */
	@Override
	protected void doOKAction() {
	
		final boolean closeEditorsOnLoad = this.closeEditorsCheckBox.isSelected();
		TabSetsSettings.getInstance().setCloseEditorsOnLoad(closeEditorsOnLoad);
		final boolean success;
		if (this.saveRadio.isSelected()) {
		
			success = handleSave();
		}
		else if (this.updateRadio.isSelected()) {
		
			success = handleUpdate();
		}
		else {
		
			success = handleLoad(closeEditorsOnLoad);
		}
		if (success) {
		
			super.doOKAction();
		}
	}
	
	/**
	 * Performs the Save operation: captures the current open tabs, asks for overwrite confirmation when the name
	 * exists, then adds or overwrites the tab set.
	 *
	 * @return {@code true} when the tab set was saved, {@code false} when validation failed or overwrite was declined.
	 */
	private boolean handleSave() {
	
		final CaptureResult capture = TabSetService.capture(this.project);
		final String name = TabSetsState.normalizeName(this.nameField.getText());
		final boolean result;
		if (name == null) {
		
			setErrorText("Enter a name for the tab set.");
			result = false;
		}
		else {
		
			final TabSet existing = this.state.findByName(name);
			if (existing != null) {
			
				final int answer = Messages.showYesNoDialog(this.project, "A tab set named '" + existing.name + "' already exists. Overwrite it?", "Overwrite Tab Set", Messages.getQuestionIcon());
				if (answer == Messages.YES) {
				
					final TabSet saved = this.state.putTabSet(name, capture.filePaths, capture.selectedFilePath);
					notifySaved(saved, capture.skippedFiles, true);
					result = true;
				}
				else {
				
					setErrorText("Overwrite cancelled. Choose another name or confirm the overwrite.");
					result = false;
				}
			}
			else {
			
				final TabSet saved = this.state.putTabSet(name, capture.filePaths, capture.selectedFilePath);
				notifySaved(saved, capture.skippedFiles, false);
				result = true;
			}
		}
		return result;
	}
	
	/**
	 * Performs the Update operation: replaces the file list of the selected existing tab set in place.
	 *
	 * @return {@code true} when the tab set was updated, {@code false} when no tab set was selected.
	 */
	private boolean handleUpdate() {
	
		final String selectedName = (String) this.updateCombo.getSelectedItem();
		final boolean result;
		if (selectedName == null) {
		
			setErrorText("There are no saved tab sets to update.");
			result = false;
		}
		else {
		
			final CaptureResult capture = TabSetService.capture(this.project);
			final TabSet saved = this.state.putTabSet(selectedName, capture.filePaths, capture.selectedFilePath);
			notifySaved(saved, capture.skippedFiles, true);
			result = true;
		}
		return result;
	}
	
	/**
	 * Performs the Load operation: starts loading the selected tab set with the chosen load mode.
	 *
	 * @param closeEditorsOnLoad {@code true} for replacing mode, {@code false} for additive mode.
	 *
	 * @return {@code true} when the load was started, {@code false} when no tab set was selected.
	 */
	private boolean handleLoad(boolean closeEditorsOnLoad) {
	
		final String selectedName = (String) this.loadCombo.getSelectedItem();
		final TabSet tabSet = selectedName == null ? null : this.state.findByName(selectedName);
		final boolean result;
		if (tabSet == null) {
		
			setErrorText("There are no saved tab sets to load.");
			result = false;
		}
		else {
		
			this.state.setCurrentTabSet(tabSet.name);
			TabSetService.load(this.project, tabSet, closeEditorsOnLoad);
			result = true;
		}
		return result;
	}
	
	/**
	 * Shows a notification about a saved or updated tab set, including the number of skipped non-local files.
	 *
	 * @param saved the saved or updated tab set.<br>
	 *
	 * @param skippedFiles the number of non-local files that were not saved.<br>
	 *
	 * @param overwritten {@code true} when an existing tab set was overwritten, {@code false} when a new one was added.
	 */
	private void notifySaved(TabSet saved, int skippedFiles, boolean overwritten) {
	
		final String action = overwritten ? "Updated" : "Saved";
		final String message;
		if (skippedFiles > 0) {
		
			message = action + " tab set '" + saved.name + "' (" + saved.filePaths.size() + " files); skipped " + skippedFiles + " non-local files.";
		}
		else {
		
			message = action + " tab set '" + saved.name + "' (" + saved.filePaths.size() + " files).";
		}
		TabSetService.notify(this.project, message, NotificationType.INFORMATION);
	}
	
	/**
	 * Shows the card of the given operation and updates the OK button text accordingly.
	 *
	 * @param operation the operation whose card is shown.
	 */
	private void showCard(Operation operation) {
	
		final CardLayout layout = (CardLayout) this.cardsPanel.getLayout();
		layout.show(this.cardsPanel, operation.name());
		final String okText;
		if (operation == Operation.SAVE) {
		
			okText = "Save";
		}
		else if (operation == Operation.UPDATE) {
		
			okText = "Overwrite";
		}
		else {
		
			okText = "Load";
		}
		setOKButtonText(okText);
	}
	
}
