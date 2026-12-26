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
import com.intellij.openapi.vfs.VirtualFile;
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
import java.util.ArrayList;
import java.util.List;


// @formatter:off


/**
 * Combined dialog for saving, updating (overwriting), loading and adding tabs to tab sets.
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
		LOAD,
		
		/**
		 * Adds the target tabs to an existing tab set selected from the drop-down list and makes it current.
		 */
		ADD_TO_EXISTING,
		
		/**
		 * Creates a new tab set with the target tabs and makes it current.
		 */
		ADD_TO_NEW
		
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
	 * Target files of the two add-tab operations: the active file for Tools entries, the context tabs for editor tab
	 * entries.
	 */
	private final List<VirtualFile> targetFiles;
	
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
	 * Non-editable drop-down list of existing tab set names used by the Add-to-existing operation.
	 */
	private final ComboBox<String> addExistingCombo;
	
	/**
	 * Name field used by the Add-to-new operation.
	 */
	private final JBTextField addNewNameField = new JBTextField(30);
	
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
	 * Radio button selecting the Add-to-existing operation.
	 */
	private final JRadioButton addExistingRadio = new JRadioButton("Add tab to existing tab set");
	
	/**
	 * Radio button selecting the Add-to-new operation.
	 */
	private final JRadioButton addNewRadio = new JRadioButton("Add tab to new tab set");
	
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
	 * @param initialOperation the operation initially selected, replaced by {@link Operation#SAVE} when unavailable.<br>
	 *
	 * @param targetFiles {@link #targetFiles}.<br>
	 *
	 * @param lockedOperation the only selectable operation, or {@code null} when all available operations are selectable.<br>
	 *
	 * @param dialogTitle the dialog title, matching the menu entry that opened the dialog.
	 */
	public TabSetsDialog(Project project, Operation initialOperation, List<VirtualFile> targetFiles, Operation lockedOperation, String dialogTitle) {
	
		super(project, true);
		
		this.project = project;
		
		this.state = TabSetsState.getInstance(project);
		
		this.targetFiles = new ArrayList<>(targetFiles);
		
		final List<String> names = this.state.getNames();
		
		final String[] nameArray = names.toArray(new String[0]);
		
		this.updateCombo = new ComboBox<>(nameArray);
		
		this.updateCombo.setEditable(false);
		
		this.loadCombo = new ComboBox<>(nameArray);
		
		this.loadCombo.setEditable(false);
		
		this.addExistingCombo = new ComboBox<>(nameArray);
		
		this.addExistingCombo.setEditable(false);
		
		final TabSet current = this.state.getCurrentTabSet();
		
		if (current != null) {
		
			this.addExistingCombo.setSelectedItem(current.name);
		}
		this.closeEditorsCheckBox.setSelected(TabSetsSettings.getInstance().isCloseEditorsOnLoad());
		
		final ButtonGroup group = new ButtonGroup();
		
		group.add(this.saveRadio);
		
		group.add(this.updateRadio);
		
		group.add(this.loadRadio);
		
		group.add(this.addExistingRadio);
		
		group.add(this.addNewRadio);
		
		this.saveRadio.addActionListener(event -> showCard(Operation.SAVE));
		
		this.updateRadio.addActionListener(event -> showCard(Operation.UPDATE));
		
		this.loadRadio.addActionListener(event -> showCard(Operation.LOAD));
		
		this.addExistingRadio.addActionListener(event -> showCard(Operation.ADD_TO_EXISTING));
		
		this.addNewRadio.addActionListener(event -> showCard(Operation.ADD_TO_NEW));
		
		final boolean hasTabSets = ! names.isEmpty();
		
		final boolean hasTargetFiles = ! this.targetFiles.isEmpty();
		
		final Operation requestedOperation = lockedOperation == null ? initialOperation : lockedOperation;
		
		final Operation resolvedOperation = resolveInitialOperation(requestedOperation, hasTabSets, hasTargetFiles);
		
		final Operation effectiveLock = lockedOperation == null ? null : resolvedOperation;
		
		this.saveRadio.setEnabled(isOperationEnabled(Operation.SAVE, effectiveLock, hasTabSets, hasTargetFiles));
		
		this.updateRadio.setEnabled(isOperationEnabled(Operation.UPDATE, effectiveLock, hasTabSets, hasTargetFiles));
		
		this.loadRadio.setEnabled(isOperationEnabled(Operation.LOAD, effectiveLock, hasTabSets, hasTargetFiles));
		
		this.addExistingRadio.setEnabled(isOperationEnabled(Operation.ADD_TO_EXISTING, effectiveLock, hasTabSets, hasTargetFiles));
		
		this.addNewRadio.setEnabled(isOperationEnabled(Operation.ADD_TO_NEW, effectiveLock, hasTabSets, hasTargetFiles));
		
		selectOperation(resolvedOperation);
		
		setTitle(dialogTitle);
		
		init();
		
		showCard(resolvedOperation);
	}
	
	/**
	 * Returns whether the given operation is available for the given saved-tab-sets and target-files state.
	 *
	 * @param operation the operation to check.<br>
	 *
	 * @param hasTabSets {@code true} when at least one tab set is saved.<br>
	 *
	 * @param hasTargetFiles {@code true} when at least one target tab is available.
	 *
	 * @return {@code true} when the operation is available.
	 */
	public static boolean isOperationAvailable(Operation operation, boolean hasTabSets, boolean hasTargetFiles) {
	
		final boolean result;
		
		if (operation == Operation.SAVE) {
		
			result = true;
		}
		else if (operation == Operation.UPDATE || operation == Operation.LOAD) {
		
			result = hasTabSets;
		}
		else if (operation == Operation.ADD_TO_EXISTING) {
		
			result = hasTabSets && hasTargetFiles;
		}
		else {
		
			result = hasTargetFiles;
		}
		return result;
	}
	
	/**
	 * Returns whether the given operation's radio button is enabled in the dialog: the operation must be available and,
	 * when the dialog is locked to an operation, it must be the locked operation.
	 *
	 * @param operation the operation to check.<br>
	 *
	 * @param lockedOperation the only selectable operation, or {@code null} when the dialog is not locked.<br>
	 *
	 * @param hasTabSets {@code true} when at least one tab set is saved.<br>
	 *
	 * @param hasTargetFiles {@code true} when at least one target tab is available.
	 *
	 * @return {@code true} when the operation's radio button is enabled.
	 */
	public static boolean isOperationEnabled(Operation operation, Operation lockedOperation, boolean hasTabSets, boolean hasTargetFiles) {
	
		final boolean available = isOperationAvailable(operation, hasTabSets, hasTargetFiles);
		
		final boolean result;
		
		if (! available) {
		
			result = false;
		}
		else if (lockedOperation != null) {
		
			result = operation == lockedOperation;
		}
		else {
		
			result = true;
		}
		return result;
	}
	
	/**
	 * Resolves the operation the dialog opens on: the requested operation when available, {@link Operation#SAVE}
	 * otherwise.
	 *
	 * @param requestedOperation the operation requested by the entry point.<br>
	 *
	 * @param hasTabSets {@code true} when at least one tab set is saved.<br>
	 *
	 * @param hasTargetFiles {@code true} when at least one target tab is available.
	 *
	 * @return the operation selected initially.
	 */
	public static Operation resolveInitialOperation(Operation requestedOperation, boolean hasTabSets, boolean hasTargetFiles) {
	
		final Operation result;
		
		if (isOperationAvailable(requestedOperation, hasTabSets, hasTargetFiles)) {
		
			result = requestedOperation;
		}
		else {
		
			result = Operation.SAVE;
		}
		return result;
	}
	
	/**
	 * Creates the center panel with the operation radio buttons in a two-column grid and the operation-specific cards.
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
		
		loadPanel.add(this.closeEditorsCheckBox, BorderLayout.SOUTH);
		
		final JPanel addExistingPanel = new JPanel(new BorderLayout(8, 8));
		
		addExistingPanel.add(new JLabel("Tab set:"), BorderLayout.WEST);
		
		addExistingPanel.add(this.addExistingCombo, BorderLayout.CENTER);
		
		final JPanel addNewPanel = new JPanel(new BorderLayout(8, 8));
		
		addNewPanel.add(new JLabel("Name:"), BorderLayout.WEST);
		
		addNewPanel.add(this.addNewNameField, BorderLayout.CENTER);
		
		this.cardsPanel.add(savePanel, Operation.SAVE.name());
		
		this.cardsPanel.add(updatePanel, Operation.UPDATE.name());
		
		this.cardsPanel.add(loadPanel, Operation.LOAD.name());
		
		this.cardsPanel.add(addExistingPanel, Operation.ADD_TO_EXISTING.name());
		
		this.cardsPanel.add(addNewPanel, Operation.ADD_TO_NEW.name());
		
		final JPanel operationPanel = new JPanel(new GridLayout(0, 2, 8, 0));
		
		operationPanel.add(this.saveRadio);
		
		operationPanel.add(this.updateRadio);
		
		operationPanel.add(this.loadRadio);
		
		operationPanel.add(this.addExistingRadio);
		
		operationPanel.add(this.addNewRadio);
		
		final JComponent result = FormBuilder.createFormBuilder()
			.addLabeledComponent("Operation:", operationPanel)
			.addComponent(this.cardsPanel, 8)
			.getPanel();
			
		return result;
	}
	
	/**
	 * Validates the selected operation, persists the load mode setting when Load is selected and performs the
	 * operation when valid.
	 */
	@Override
	protected void doOKAction() {
	
		final boolean closeEditorsOnLoad = this.closeEditorsCheckBox.isSelected();
		
		final Operation selectedOperation = getSelectedOperation();
		
		final boolean success;
		
		if (selectedOperation == Operation.SAVE) {
		
			success = handleSave();
		}
		else if (selectedOperation == Operation.UPDATE) {
		
			success = handleUpdate();
		}
		else if (selectedOperation == Operation.LOAD) {
		
			TabSetsSettings.getInstance().setCloseEditorsOnLoad(closeEditorsOnLoad);
			
			success = handleLoad(closeEditorsOnLoad);
		}
		else if (selectedOperation == Operation.ADD_TO_EXISTING) {
		
			success = handleAddToExisting();
		}
		else {
		
			success = handleAddToNew();
		}
		if (success) {
		
			super.doOKAction();
		}
	}
	
	/**
	 * Returns the operation currently selected in the dialog.
	 *
	 * @return the selected operation.
	 */
	private Operation getSelectedOperation() {
	
		final Operation result;
		
		if (this.updateRadio.isSelected()) {
		
			result = Operation.UPDATE;
		}
		else if (this.loadRadio.isSelected()) {
		
			result = Operation.LOAD;
		}
		else if (this.addExistingRadio.isSelected()) {
		
			result = Operation.ADD_TO_EXISTING;
		}
		else if (this.addNewRadio.isSelected()) {
		
			result = Operation.ADD_TO_NEW;
		}
		else {
		
			result = Operation.SAVE;
		}
		return result;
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
	 * Performs the Add-to-existing operation: appends the target tabs to the selected existing tab set, keeps its
	 * selected file and makes it current.
	 *
	 * @return {@code true} when the tabs were processed, {@code false} when validation failed.
	 */
	private boolean handleAddToExisting() {
	
		final String selectedName = (String) this.addExistingCombo.getSelectedItem();
		
		final TabSet tabSet = selectedName == null ? null : this.state.findByName(selectedName);
		
		final CaptureResult capture = TabSetService.captureFiles(this.project, this.targetFiles);
		
		final boolean result;
		
		if (tabSet == null) {
		
			setErrorText("There are no saved tab sets to add to.");
			
			result = false;
		}
		else if (capture.filePaths.isEmpty()) {
		
			setErrorText("Select a local file to add to the tab set.");
			
			result = false;
		}
		else {
		
			TabSetService.addTabsToSet(this.project, tabSet, this.targetFiles, true);
			
			result = true;
		}
		return result;
	}
	
	/**
	 * Performs the Add-to-new operation: creates a new tab set with the target tabs, rejecting a name that already
	 * exists, and makes it current.
	 *
	 * @return {@code true} when the tab set was created, {@code false} when validation failed.
	 */
	private boolean handleAddToNew() {
	
		final String trimmedName = this.addNewNameField.getText().trim();
		
		final TabSet existing = trimmedName.isEmpty() ? null : this.state.findByName(trimmedName);
		
		final CaptureResult capture = TabSetService.captureFiles(this.project, this.targetFiles);
		
		final boolean result;
		
		if (trimmedName.isEmpty()) {
		
			setErrorText("Enter a name for the tab set.");
			
			result = false;
		}
		else if (existing != null) {
		
			setErrorText("A tab set named '" + existing.name + "' already exists. Choose another name.");
			
			result = false;
		}
		else if (capture.filePaths.isEmpty()) {
		
			setErrorText("Select a local file to add to the new tab set.");
			
			result = false;
		}
		else {
		
			final String selectedFilePath = capture.filePaths.get(0);
			
			final TabSet saved = this.state.putTabSet(trimmedName, capture.filePaths, selectedFilePath);
			
			notifyCreated(saved, capture.skippedFiles);
			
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
	 * Shows a notification about a newly created tab set, including the number of skipped non-local files.
	 *
	 * @param created the created tab set.<br>
	 *
	 * @param skippedFiles the number of non-local files that were not added.
	 */
	private void notifyCreated(TabSet created, int skippedFiles) {
	
		final String skippedSuffix;
		
		if (skippedFiles > 0) {
		
			skippedSuffix = "; skipped " + skippedFiles + (skippedFiles == 1 ? " non-local file" : " non-local files");
		}
		else {
		
			skippedSuffix = "";
		}
		final String message = "Created tab set '" + created.name + "' (" + created.filePaths.size() + " files)" + skippedSuffix + ".";
		
		TabSetService.notify(this.project, message, NotificationType.INFORMATION);
	}
	
	/**
	 * Selects the radio button of the given operation.
	 *
	 * @param operation the operation whose radio button is selected.
	 */
	private void selectOperation(Operation operation) {
	
		if (operation == Operation.SAVE) {
		
			this.saveRadio.setSelected(true);
		}
		else if (operation == Operation.UPDATE) {
		
			this.updateRadio.setSelected(true);
		}
		else if (operation == Operation.LOAD) {
		
			this.loadRadio.setSelected(true);
		}
		else if (operation == Operation.ADD_TO_EXISTING) {
		
			this.addExistingRadio.setSelected(true);
		}
		else {
		
			this.addNewRadio.setSelected(true);
		}
	}
	
	/**
	 * Shows the card of the given operation, updates the Load checkbox visibility and updates the OK button text
	 * accordingly.
	 *
	 * @param operation the operation whose card is shown.
	 */
	private void showCard(Operation operation) {
	
		final CardLayout layout = (CardLayout) this.cardsPanel.getLayout();
		
		layout.show(this.cardsPanel, operation.name());
		
		this.closeEditorsCheckBox.setVisible(operation == Operation.LOAD);
		
		final String okText;
		
		if (operation == Operation.SAVE) {
		
			okText = "Save";
		}
		else if (operation == Operation.UPDATE) {
		
			okText = "Overwrite";
		}
		else if (operation == Operation.LOAD) {
		
			okText = "Load";
		}
		else if (operation == Operation.ADD_TO_EXISTING) {
		
			okText = "Add and Make Current";
		}
		else {
		
			okText = "Add";
		}
		setOKButtonText(okText);
	}
	
}
