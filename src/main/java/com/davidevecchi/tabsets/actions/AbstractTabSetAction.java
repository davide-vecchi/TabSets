package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog;
import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

/**
 * Base class of the TabSets menu actions; each action opens the combined TabSets dialog on its own operation.
 */
public abstract class AbstractTabSetAction extends AnAction {

	/**
	 * The operation shown by the dialog when this action is invoked.
	 */
	private final Operation operation;
	
	/**
	 * Creates the action.
	 *
	 * @param operation {@link #operation}.
	 */
	protected AbstractTabSetAction(Operation operation) {
	
		super();
		this.operation = operation;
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
	 * Enables the action when a project is available.
	 *
	 * @param event the action event.
	 */
	@Override
	public void update(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		event.getPresentation().setEnabled(project != null);
	}
	
	/**
	 * Opens the combined TabSets dialog on this action's operation.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		if (project != null) {
		
			final TabSetsDialog dialog = new TabSetsDialog(project, this.operation);
			dialog.showAndGet();
		}
	}
	
}
