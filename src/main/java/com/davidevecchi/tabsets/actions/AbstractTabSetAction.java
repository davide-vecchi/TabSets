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

import java.util.List;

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
	 * Creates the action, enabled whenever a project is available.
	 *
	 * @param operation {@link #operation}.
	 */
	protected AbstractTabSetAction(Operation operation) {
	
		this(operation, false, false);
	}
	
	/**
	 * Creates the action, optionally requiring an active file and saved tab sets.
	 *
	 * @param operation {@link #operation}.<br>
	 *
	 * @param requiresActiveFile {@link #requiresActiveFile}.<br>
	 *
	 * @param requiresTabSets {@link #requiresTabSets}.
	 */
	protected AbstractTabSetAction(Operation operation, boolean requiresActiveFile, boolean requiresTabSets) {
	
		super();
		this.operation = operation;
		this.requiresActiveFile = requiresActiveFile;
		this.requiresTabSets = requiresTabSets;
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
	 * Opens the combined TabSets dialog on this action's operation with the active file as target.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		if (project != null) {
		
			final List<VirtualFile> targetFiles = TabSetService.getActiveFiles(project);
			final TabSetsDialog dialog = new TabSetsDialog(project, this.operation, targetFiles);
			dialog.showAndGet();
		}
	}
	
}
