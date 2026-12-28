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

import javax.swing.Action;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;


// @formatter:off


/**
 * Combined dialog for saving, updating (overwriting), opening, adding tabs to and removing tabs from tab sets. Tab set
 * membership is many-to-many: add operations only add the target tabs to the chosen set without moving them, and the
 * remove operation removes the target tabs from the fixed chosen set only, leaving memberships in other sets intact.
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
		 * Opens an existing tab set selected from the drop-down list.
		 */
		LOAD,
		
		/**
		 * Adds the target tabs to an existing tab set selected from the drop-down list.
		 */
		ADD_TO_EXISTING,
		
		/**
		 * Creates a new tab set with the target tabs.
		 */
		ADD_TO_NEW,
		
		/**
		 * Removes the target tabs from the tab set containing them, shown in the disabled drop-down list.
		 */
		REMOVE_FROM_EXISTING
		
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
	 * Target files of the add-tab and remove-tab operations: the active file for Tools entries, the context tabs for
	 * editor tab entries, all open tabs for the Add All Open Tabs entry.
	 */
	private final List<VirtualFile> targetFiles;
	
	/**
	 * Header text naming the target tabs shown above the operations in an add dialog, or {@code null} for dialogs that
	 * do not add target tabs.
	 */
	private final String targetLabelText;
	
	/**
	 * Display name of the tab set the Remove tab from set operation removes the target tabs from, or {@code null} when
	 * the dialog was not opened to remove tabs from a specific set.
	 */
	private final String fixedRemoveTabSetName;
	
	/**
	 * Whether the dialog was opened by the Add All Open Tabs to Set entry, whose add-to-existing notification reports
	 * added, already-present and skipped counts instead of naming the added tabs.
	 */
	private final boolean addAllOpenTabsEntry;
	
	/**
	 * Name field used by the Save operation.
	 */
	private final JBTextField nameField = new JBTextField(30);
	
	/**
	 * Non-editable drop-down list of existing tab set names used by the Update operation.
	 */
	private final ComboBox<String> updateCombo;
	
	/**
	 * Non-editable drop-down list of existing tab set names used by the Open set operation.
	 */
	private final ComboBox<String> loadCombo;
	
	/**
	 * Non-editable drop-down list of existing tab set names used by the Add-to-existing operation.
	 */
	private final ComboBox<String> addExistingCombo;
	
	/**
	 * Disabled drop-down list showing the saved tab set that contains the target tabs of the Remove-from-set
	 * operation.
	 */
	private final ComboBox<String> removeCombo;
	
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
	private final JRadioButton updateRadio = new JRadioButton("Update existing set");
	
	/**
	 * Radio button selecting the Open set operation.
	 */
	private final JRadioButton loadRadio = new JRadioButton("Open set");
	
	/**
	 * Radio button selecting the Add-to-existing operation.
	 */
	private final JRadioButton addExistingRadio = new JRadioButton("Add tab to existing set");
	
	/**
	 * Radio button selecting the Add-to-new operation.
	 */
	private final JRadioButton addNewRadio = new JRadioButton("Add tab to new set");
	
	/**
	 * Radio button selecting the Remove-from-existing operation.
	 */
	private final JRadioButton removeRadio = new JRadioButton("Remove tab from set");
	
	/**
	 * Checkbox choosing replacing mode ({@code true}) or additive mode ({@code false}) for opening.
	 */
	private final JCheckBox closeEditorsCheckBox = new JCheckBox("Close editors not in the set before opening (replacing mode)");
	
	/**
	 * Card panel holding the operation-specific controls.
	 */
	private final JPanel cardsPanel = new JPanel(new CardLayout());
	
	/**
	 * Dialog action adding the target tabs and then closing their editor tabs, shown only for the add operations.
	 */
	private final Action addAndCloseAction;
	
	/**
	 * Dialog action removing the target tabs and then closing their editor tabs, shown only for the remove operation.
	 */
	private final Action removeAndCloseAction;
	
	/**
	 * Creates the dialog for an entry that does not remove from a fixed tab set and does not report Add All Open Tabs
	 * counts.
	 *
	 * @param project {@link #project}.<br>
	 *
	 * @param initialOperation the operation initially selected, replaced by {@link Operation#SAVE} when unavailable.<br>
	 *
	 * @param targetFiles {@link #targetFiles}.<br>
	 *
	 * @param allowedOperations the operations selectable in the dialog; the other radios are disabled.<br>
	 *
	 * @param dialogTitle the dialog title, matching the menu entry that opened the dialog.
	 */
	public TabSetsDialog(Project project, Operation initialOperation, List<VirtualFile> targetFiles, Set<Operation> allowedOperations, String dialogTitle) {
	
		this(project, initialOperation, targetFiles, allowedOperations, dialogTitle, null, false);
	}
	
	/**
	 * Creates the dialog showing the given initial operation.
	 *
	 * @param project {@link #project}.<br>
	 *
	 * @param initialOperation the operation initially selected, replaced by {@link Operation#SAVE} when unavailable.<br>
	 *
	 * @param targetFiles {@link #targetFiles}.<br>
	 *
	 * @param allowedOperations the operations selectable in the dialog; the other radios are disabled.<br>
	 *
	 * @param dialogTitle the dialog title, matching the menu entry that opened the dialog.<br>
	 *
	 * @param fixedRemoveTabSetName {@link #fixedRemoveTabSetName}.<br>
	 *
	 * @param addAllOpenTabsEntry {@link #addAllOpenTabsEntry}.
	 */
	public TabSetsDialog(Project project, Operation initialOperation, List<VirtualFile> targetFiles, Set<Operation> allowedOperations, String dialogTitle, String fixedRemoveTabSetName, boolean addAllOpenTabsEntry) {
	
		super(project, true);
		
		this.project = project;
		
		this.state = TabSetsState.getInstance(project);
		
		this.targetFiles = new ArrayList<>(targetFiles);
		
		this.fixedRemoveTabSetName = fixedRemoveTabSetName;
		
		this.addAllOpenTabsEntry = addAllOpenTabsEntry;
		
		this.addAndCloseAction = new DialogWrapperAction("Add and Close Tab") {
		
			@Override
			protected void doAction(ActionEvent event) {
			
				handleAddAndClose();
			}
			
		};
		
		this.removeAndCloseAction = new DialogWrapperAction("Remove and Close Tab") {
		
			@Override
			protected void doAction(ActionEvent event) {
			
				handleRemoveAndClose();
			}
			
		};
		
		final List<String> names = this.state.getNames();
		
		final String[] nameArray = names.toArray(new String[0]);
		
		this.updateCombo = new ComboBox<>(nameArray);
		
		this.updateCombo.setEditable(false);
		
		this.loadCombo = new ComboBox<>(nameArray);
		
		this.loadCombo.setEditable(false);
		
		this.addExistingCombo = new ComboBox<>(nameArray);
		
		this.addExistingCombo.setEditable(false);
		
		this.removeCombo = new ComboBox<>(nameArray);
		
		this.removeCombo.setEditable(false);
		
		this.removeCombo.setEnabled(false);
		
		final String lastUsedName = this.state.getLastUsedTabSetName();
		
		if (lastUsedName != null) {
		
			this.updateCombo.setSelectedItem(lastUsedName);
			
			this.loadCombo.setSelectedItem(lastUsedName);
			
			this.addExistingCombo.setSelectedItem(lastUsedName);
		}
		final TabSet removalTarget = this.fixedRemoveTabSetName == null ? null : this.state.findByName(this.fixedRemoveTabSetName);
		
		this.removeCombo.setSelectedItem(removalTarget == null ? null : removalTarget.name);
		
		this.closeEditorsCheckBox.setSelected(TabSetsSettings.getInstance().isCloseEditorsOnLoad());
		
		final ButtonGroup group = new ButtonGroup();
		
		group.add(this.saveRadio);
		
		group.add(this.updateRadio);
		
		group.add(this.loadRadio);
		
		group.add(this.addExistingRadio);
		
		group.add(this.addNewRadio);
		
		group.add(this.removeRadio);
		
		this.saveRadio.addActionListener(event -> showCard(Operation.SAVE));
		
		this.updateRadio.addActionListener(event -> showCard(Operation.UPDATE));
		
		this.loadRadio.addActionListener(event -> showCard(Operation.LOAD));
		
		this.addExistingRadio.addActionListener(event -> showAddCard(Operation.ADD_TO_EXISTING, this.addExistingCombo));
		
		this.addNewRadio.addActionListener(event -> showAddCard(Operation.ADD_TO_NEW, this.addNewNameField));
		
		this.removeRadio.addActionListener(event -> showCard(Operation.REMOVE_FROM_EXISTING));
		
		final boolean hasTabSets = ! names.isEmpty();
		
		final boolean hasTargetFiles = ! this.targetFiles.isEmpty();
		
		final Operation resolvedOperation = resolveInitialOperation(initialOperation, hasTabSets, hasTargetFiles);
		
		this.targetLabelText = isAddOperation(resolvedOperation) ? buildTargetLabel(this.targetFiles) : null;
		
		this.saveRadio.setEnabled(isOperationEnabled(Operation.SAVE, allowedOperations, hasTabSets, hasTargetFiles));
		
		this.updateRadio.setEnabled(isOperationEnabled(Operation.UPDATE, allowedOperations, hasTabSets, hasTargetFiles));
		
		this.loadRadio.setEnabled(isOperationEnabled(Operation.LOAD, allowedOperations, hasTabSets, hasTargetFiles));
		
		this.addExistingRadio.setEnabled(isOperationEnabled(Operation.ADD_TO_EXISTING, allowedOperations, hasTabSets, hasTargetFiles));
		
		this.addNewRadio.setEnabled(isOperationEnabled(Operation.ADD_TO_NEW, allowedOperations, hasTabSets, hasTargetFiles));
		
		this.removeRadio.setEnabled(isOperationEnabled(Operation.REMOVE_FROM_EXISTING, allowedOperations, hasTabSets, hasTargetFiles));
		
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
		else if (operation == Operation.ADD_TO_EXISTING || operation == Operation.REMOVE_FROM_EXISTING) {
		
			result = hasTabSets && hasTargetFiles;
		}
		else {
		
			result = hasTargetFiles;
		}
		return result;
	}
	
	/**
	 * Returns whether the given operation's radio button is enabled in the dialog: the operation must be available and
	 * must belong to the allowed operations of the entry point that opened the dialog.
	 *
	 * @param operation the operation to check.<br>
	 *
	 * @param allowedOperations the operations selectable in the dialog.<br>
	 *
	 * @param hasTabSets {@code true} when at least one tab set is saved.<br>
	 *
	 * @param hasTargetFiles {@code true} when at least one target tab is available.
	 *
	 * @return {@code true} when the operation's radio button is enabled.
	 */
	public static boolean isOperationEnabled(Operation operation, Set<Operation> allowedOperations, boolean hasTabSets, boolean hasTargetFiles) {
	
		final boolean available = isOperationAvailable(operation, hasTabSets, hasTargetFiles);
		
		final boolean result;
		
		if (! available) {
		
			result = false;
		}
		else {
		
			result = allowedOperations.contains(operation);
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
	 * Returns the operation selected by the unified add-tab entries: Add to existing when at least one tab set is
	 * saved, Add to new otherwise.
	 *
	 * @param hasTabSets {@code true} when at least one tab set is saved.
	 *
	 * @return {@link Operation#ADD_TO_EXISTING} when a saved set exists, {@link Operation#ADD_TO_NEW} otherwise.
	 */
	public static Operation resolveAddOperation(boolean hasTabSets) {
	
		final Operation result = hasTabSets ? Operation.ADD_TO_EXISTING : Operation.ADD_TO_NEW;
		
		return result;
	}
	
	/**
	 * Returns the header text naming the given target files of an add dialog.
	 *
	 * @param files the target files.
	 *
	 * @return {@code Tab "File.java"} for one target, {@code Tabs "File.java", "Other.java"} for several, or
	 *         {@code null} when no file is available.
	 */
	public static String buildTargetLabel(List<VirtualFile> files) {
	
		final List<String> names = new ArrayList<>();
		
		for (VirtualFile file : files) {
		
			if (file != null) {
			
				names.add(file.getName());
			}
		}
		final String result = targetLabel(names);
		
		return result;
	}
	
	/**
	 * Returns the header text naming the target tabs from their file names.
	 *
	 * @param fileNames the target file names.
	 *
	 * @return {@code Tab "File.java"} for one name, {@code Tabs "File.java", "Other.java"} for several, or {@code null}
	 *         when the list is null or empty.
	 */
	public static String targetLabel(List<String> fileNames) {
	
		final String result;
		
		if (fileNames == null || fileNames.isEmpty()) {
		
			result = null;
		}
		else {
		
			final List<String> quotedNames = new ArrayList<>();
			
			for (String name : fileNames) {
			
				quotedNames.add("\"" + name + "\"");
			}
			final String prefix = fileNames.size() == 1 ? "Tab " : "Tabs ";
			
			result = prefix + String.join(", ", quotedNames);
		}
		return result;
	}
	
	/**
	 * Returns whether the given operation adds tabs to a set and therefore offers the Add and Close Tab button.
	 *
	 * @param operation the operation to check.
	 *
	 * @return {@code true} for {@link Operation#ADD_TO_EXISTING} and {@link Operation#ADD_TO_NEW}, {@code false}
	 * otherwise.
	 */
	public static boolean isAddOperation(Operation operation) {
	
		final boolean result = operation == Operation.ADD_TO_EXISTING || operation == Operation.ADD_TO_NEW;
		
		return result;
	}
	
	/**
	 * Returns whether the given operation removes tabs from a saved tab set and therefore offers the Remove and Close
	 * Tab button.
	 *
	 * @param operation the operation to check.
	 *
	 * @return {@code true} for {@link Operation#REMOVE_FROM_EXISTING}, {@code false} otherwise.
	 */
	public static boolean isRemoveOperation(Operation operation) {
	
		final boolean result = operation == Operation.REMOVE_FROM_EXISTING;
		
		return result;
	}
	
	/**
	 * Creates the dialog buttons: OK, Add and Close Tab, Remove and Close Tab and Cancel.
	 *
	 * @return the dialog actions.
	 */
	@Override
	protected Action[] createActions() {
	
		final Action[] result = {getOKAction(), this.addAndCloseAction, this.removeAndCloseAction, getCancelAction()};
		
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
		
		final JPanel removePanel = new JPanel(new BorderLayout(8, 8));
		
		removePanel.add(new JLabel("Tab set:"), BorderLayout.WEST);
		
		removePanel.add(this.removeCombo, BorderLayout.CENTER);
		
		this.cardsPanel.add(savePanel, Operation.SAVE.name());
		
		this.cardsPanel.add(updatePanel, Operation.UPDATE.name());
		
		this.cardsPanel.add(loadPanel, Operation.LOAD.name());
		
		this.cardsPanel.add(addExistingPanel, Operation.ADD_TO_EXISTING.name());
		
		this.cardsPanel.add(addNewPanel, Operation.ADD_TO_NEW.name());
		
		this.cardsPanel.add(removePanel, Operation.REMOVE_FROM_EXISTING.name());
		
		final JPanel operationPanel = new JPanel(new GridLayout(0, 2, 8, 0));
		
		operationPanel.add(this.saveRadio);
		
		operationPanel.add(this.updateRadio);
		
		operationPanel.add(this.loadRadio);
		
		operationPanel.add(this.addExistingRadio);
		
		operationPanel.add(this.addNewRadio);
		
		operationPanel.add(this.removeRadio);
		
		final FormBuilder formBuilder = FormBuilder.createFormBuilder();
		
		if (this.targetLabelText != null) {
		
			formBuilder.addComponent(new JLabel(this.targetLabelText));
		}
		final JComponent result = formBuilder
			.addLabeledComponent("Operation:", operationPanel)
			.addComponent(this.cardsPanel, 8)
			.getPanel();
			
		return result;
	}
	
	/**
	 * Validates the selected operation, persists the load-mode setting when the Open set operation is selected and
	 * performs the operation when valid.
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
		
			success = handleAddToExisting() != null;
		}
		else if (selectedOperation == Operation.REMOVE_FROM_EXISTING) {
		
			success = handleRemoveFromExisting() != null;
		}
		else {
		
			success = handleAddToNew() != null;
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
		else if (this.removeRadio.isSelected()) {
		
			result = Operation.REMOVE_FROM_EXISTING;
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
					
					TabSetService.refreshTabTooltips(this.project);
					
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
				
				TabSetService.refreshTabTooltips(this.project);
				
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
			
			this.state.setLastUsedTabSetName(saved.name);
			
			TabSetService.refreshTabTooltips(this.project);
			
			notifySaved(saved, capture.skippedFiles, true);
			
			result = true;
		}
		return result;
	}
	
	/**
	 * Performs the Open set operation: starts opening the selected tab set with the chosen mode.
	 *
	 * @param closeEditorsOnLoad {@code true} for replacing mode, {@code false} for additive mode.
	 *
	 * @return {@code true} when the open was started, {@code false} when no tab set was selected.
	 */
	private boolean handleLoad(boolean closeEditorsOnLoad) {
	
		final String selectedName = (String) this.loadCombo.getSelectedItem();
		
		final TabSet tabSet = selectedName == null ? null : this.state.findByName(selectedName);
		
		final boolean result;
		
		if (tabSet == null) {
		
			setErrorText("There are no saved tab sets to open.");
			
			result = false;
		}
		else {
		
			this.state.setLastUsedTabSetName(tabSet.name);
			
			TabSetService.load(this.project, tabSet, closeEditorsOnLoad);
			
			result = true;
		}
		return result;
	}
	
	/**
	 * Performs the Add-to-existing operation: appends the target tabs to the selected existing tab set and keeps its
	 * selected file. Membership is many-to-many: the tabs are added only to this set, never moved or removed from other
	 * sets; when the dialog was opened by Add All Open Tabs to Set, the notification reports added, already-present and
	 * skipped counts instead of naming the tabs.
	 *
	 * @return the target files actually added, or {@code null} when validation failed.
	 */
	private List<VirtualFile> handleAddToExisting() {
	
		final String selectedName = (String) this.addExistingCombo.getSelectedItem();
		
		final TabSet tabSet = selectedName == null ? null : this.state.findByName(selectedName);
		
		final CaptureResult capture = TabSetService.captureFiles(this.project, this.targetFiles);
		
		final List<VirtualFile> result;
		
		if (tabSet == null) {
		
			setErrorText("There are no saved tab sets to add to.");
			
			result = null;
		}
		else if (capture.filePaths.isEmpty()) {
		
			setErrorText("Select a local file to add to the tab set.");
			
			result = null;
		}
		else {
		
			if (this.addAllOpenTabsEntry) {
			
				result = TabSetService.addAllOpenTabsToSet(this.project, tabSet, this.targetFiles);
			}
			else {
			
				result = TabSetService.addTabsToSet(this.project, tabSet, this.targetFiles);
			}
			this.state.setLastUsedTabSetName(tabSet.name);
		}
		return result;
	}
	
	/**
	 * Performs the Add-to-new operation: creates a new tab set with the target tabs, rejecting a name that already
	 * exists, and remembers the new tab set as the last used one.
	 *
	 * @return the target files added to the new tab set, or {@code null} when validation failed.
	 */
	private List<VirtualFile> handleAddToNew() {
	
		final String trimmedName = this.addNewNameField.getText().trim();
		
		final TabSet existing = trimmedName.isEmpty() ? null : this.state.findByName(trimmedName);
		
		final CaptureResult capture = TabSetService.captureFiles(this.project, this.targetFiles);
		
		final List<VirtualFile> result;
		
		if (trimmedName.isEmpty()) {
		
			setErrorText("Enter a name for the tab set.");
			
			result = null;
		}
		else if (existing != null) {
		
			setErrorText("A tab set named '" + existing.name + "' already exists. Choose another name.");
			
			result = null;
		}
		else if (capture.filePaths.isEmpty()) {
		
			setErrorText("Select a local file to add to the new tab set.");
			
			result = null;
		}
		else {
		
			final String selectedFilePath = capture.filePaths.get(0);
			
			final TabSet saved = this.state.putTabSet(trimmedName, capture.filePaths, selectedFilePath);
			
			this.state.setLastUsedTabSetName(saved.name);
			
			TabSetService.refreshTabTooltips(this.project);
			
			notifyCreated(saved, capture.skippedFiles);
			
			result = TabSetService.getStorableFiles(this.targetFiles);
		}
		return result;
	}
	
	/**
	 * Performs the selected add operation and, on success, closes the dialog and the editor tabs of the files that were
	 * actually added.
	 */
	private void handleAddAndClose() {
	
		final Operation selectedOperation = getSelectedOperation();
		
		final List<VirtualFile> addedFiles;
		
		if (selectedOperation == Operation.ADD_TO_EXISTING) {
		
			addedFiles = handleAddToExisting();
		}
		else if (selectedOperation == Operation.ADD_TO_NEW) {
		
			addedFiles = handleAddToNew();
		}
		else {
		
			addedFiles = null;
		}
		if (addedFiles != null) {
		
			close(OK_EXIT_CODE);
			
			TabSetService.closeEditorFiles(this.project, addedFiles);
		}
	}
	
	/**
	 * Performs the Remove-from-set operation: removes the target tabs from the fixed chosen tab set only. Membership is
	 * many-to-many, so the memberships of the same tabs in other tab sets are left intact.
	 *
	 * @return the target files actually removed, or {@code null} when validation failed.
	 */
	private List<VirtualFile> handleRemoveFromExisting() {
	
		final TabSet tabSet = this.fixedRemoveTabSetName == null ? null : this.state.findByName(this.fixedRemoveTabSetName);
		
		final CaptureResult capture = TabSetService.captureFiles(this.project, this.targetFiles);
		
		final List<VirtualFile> result;
		
		if (tabSet == null) {
		
			setErrorText("There are no saved tab sets to remove from.");
			
			result = null;
		}
		else if (capture.filePaths.isEmpty()) {
		
			setErrorText("Select a local file to remove from the tab set.");
			
			result = null;
		}
		else {
		
			result = TabSetService.removeTabsFromSet(this.project, tabSet, this.targetFiles);
			
			this.state.setLastUsedTabSetName(tabSet.name);
		}
		return result;
	}
	
	/**
	 * Performs the Remove-from-set operation and, on success, closes the dialog and the editor tabs of the files that
	 * were actually removed.
	 */
	private void handleRemoveAndClose() {
	
		final Operation selectedOperation = getSelectedOperation();
		
		if (selectedOperation == Operation.REMOVE_FROM_EXISTING) {
		
			final List<VirtualFile> removedFiles = handleRemoveFromExisting();
			
			if (removedFiles != null) {
			
				close(OK_EXIT_CODE);
				
				TabSetService.closeEditorFiles(this.project, removedFiles);
			}
		}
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
		
		final String message = action + " tab set '" + saved.name + "' (" + TabSetService.fileCountText(saved.filePaths.size()) + ")" + TabSetService.skippedSuffix(skippedFiles) + ".";
		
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
	
		final String message = "Created tab set '" + created.name + "' (" + TabSetService.fileCountText(created.filePaths.size()) + ")" + TabSetService.skippedSuffix(skippedFiles) + ".";
		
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
		else if (operation == Operation.ADD_TO_NEW) {
		
			this.addNewRadio.setSelected(true);
		}
		else {
		
			this.removeRadio.setSelected(true);
		}
	}
	
	/**
	 * Shows the card of the given add operation and moves the focus to its input control once the card is visible.
	 *
	 * @param operation the add operation whose card is shown.<br>
	 *
	 * @param focusComponent the text field or drop-down receiving the focus.
	 */
	private void showAddCard(Operation operation, JComponent focusComponent) {
	
		showCard(operation);
		
		SwingUtilities.invokeLater(() -> focusComponent.requestFocusInWindow());
	}
	
	/**
	 * Shows the card of the given operation, updates the Open set checkbox and Add and Close Tab / Remove and Close
	 * Tab button visibility and updates the OK button text accordingly.
	 *
	 * @param operation the operation whose card is shown.
	 */
	private void showCard(Operation operation) {
	
		final CardLayout layout = (CardLayout) this.cardsPanel.getLayout();
		
		layout.show(this.cardsPanel, operation.name());
		
		this.closeEditorsCheckBox.setVisible(operation == Operation.LOAD);
		
		final boolean addAndCloseVisible = isAddOperation(operation);
		
		this.addAndCloseAction.setEnabled(addAndCloseVisible);
		
		final JButton addAndCloseButton = getButton(this.addAndCloseAction);
		
		if (addAndCloseButton != null) {
		
			addAndCloseButton.setVisible(addAndCloseVisible);
		}
		final boolean removeAndCloseVisible = isRemoveOperation(operation);
		
		this.removeAndCloseAction.setEnabled(removeAndCloseVisible);
		
		final JButton removeAndCloseButton = getButton(this.removeAndCloseAction);
		
		if (removeAndCloseButton != null) {
		
			removeAndCloseButton.setVisible(removeAndCloseVisible);
		}
		final String okText;
		
		if (operation == Operation.SAVE) {
		
			okText = "Save";
		}
		else if (operation == Operation.UPDATE) {
		
			okText = "Overwrite";
		}
		else if (operation == Operation.LOAD) {
		
			okText = "Open";
		}
		else if (operation == Operation.REMOVE_FROM_EXISTING) {
		
			okText = "Remove";
		}
		else {
		
			okText = "Add";
		}
		setOKButtonText(okText);
	}
	
}
