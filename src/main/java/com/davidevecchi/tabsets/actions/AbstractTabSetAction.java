package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetsState;
import com.davidevecchi.tabsets.ui.TabSetsDialog;
import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Base class of the TabSets menu actions; each action opens the combined TabSets dialog on its own operation.
 */
public abstract class AbstractTabSetAction extends AnAction {

	/**
	 * The operation shown by the dialog when this action is invoked.
	 */
	private final Operation operation;
	
	/**
	 * Whether the action is enabled only when an active file is available.
	 */
	private final boolean requiresActiveFile;
	
	/**
	 * Whether the action is enabled only when at least one tab set is saved.
	 */
	private final boolean requiresTabSets;
	
	/**
	 * The dialog title, matching the menu entry that opened the dialog.
	 */
	private final String dialogTitle;
	
	/**
	 * The operations selectable in the dialog opened by this action.
	 */
	private final Set<Operation> allowedOperations;
	
	/**
	 * Creates the action, enabled whenever a project is available and opening the dialog with the whole-set operations
	 * allowed.
	 *
	 * @param operation {@link #operation}.<br>
	 *
	 * @param dialogTitle {@link #dialogTitle}.
	 */
	protected AbstractTabSetAction(Operation operation, String dialogTitle) {
	
		this(operation, dialogTitle, false, false, EnumSet.of(Operation.SAVE, Operation.UPDATE, Operation.LOAD));
	}
	
	/**
	 * Creates the action, optionally requiring an active file and saved tab sets and allowing the given operations in
	 * the dialog.
	 *
	 * @param operation {@link #operation}.<br>
	 *
	 * @param dialogTitle {@link #dialogTitle}.<br>
	 *
	 * @param requiresActiveFile {@link #requiresActiveFile}.<br>
	 *
	 * @param requiresTabSets {@link #requiresTabSets}.<br>
	 *
	 * @param allowedOperations {@link #allowedOperations}.
	 */
	protected AbstractTabSetAction(Operation operation, String dialogTitle, boolean requiresActiveFile, boolean requiresTabSets, Set<Operation> allowedOperations) {
	
		super();
		
		this.operation = operation;
		
		this.dialogTitle = dialogTitle;
		
		this.requiresActiveFile = requiresActiveFile;
		
		this.requiresTabSets = requiresTabSets;
		
		this.allowedOperations = EnumSet.copyOf(allowedOperations);
	}
	
	/**
	 * Returns the thread used by the platform to call {@link #update(AnActionEvent)}: background thread is safe here.
	 *
	 * @return {@link ActionUpdateThread#BGT}.
	 */
	@Override
	public @NotNull ActionUpdateThread getActionUpdateThread() {
	
		final ActionUpdateThread result = ActionUpdateThread.BGT;
		
		return result;
	}
	
	/**
	 * Enables the action when a project is available and the active-file and saved-tab-set requirements are met.
	 *
	 * @param event the action event.
	 */
	@Override
	public void update(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		final boolean enabled;
		
		if (project == null) {
		
			enabled = false;
		}
		else {
		
			final boolean activeFileAvailable = ! this.requiresActiveFile || ! TabSetService.getActiveFiles(project).isEmpty();
			
			final boolean tabSetsAvailable = ! this.requiresTabSets || ! TabSetsState.getInstance(project).getNames().isEmpty();
			
			enabled = activeFileAvailable && tabSetsAvailable;
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Opens the combined TabSets dialog on this action's initial operation with the active file as target.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null) {
		
			final List<VirtualFile> targetFiles = TabSetService.getActiveFiles(project);
			
			final Operation initialOperation = getInitialOperation(project);
			
			final TabSetsDialog dialog = new TabSetsDialog(project, initialOperation, targetFiles, this.allowedOperations, this.dialogTitle);
			
			dialog.showAndGet();
		}
	}
	
	/**
	 * Returns the operation selected initially in the dialog opened by this action.
	 *
	 * @param project the project in which the action runs.
	 *
	 * @return the initial operation, this action's own operation by default.
	 */
	protected Operation getInitialOperation(Project project) {
	
		final Operation result = this.operation;
		
		return result;
	}
	
}
