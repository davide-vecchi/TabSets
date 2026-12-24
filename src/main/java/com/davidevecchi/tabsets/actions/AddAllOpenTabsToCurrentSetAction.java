package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetsState;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

/**
 * Action adding all currently open tabs to the current tab set; shown in the Tools menu and the editor tab menu.
 */
public final class AddAllOpenTabsToCurrentSetAction extends AnAction {

	/**
	 * Creates the action.
	 */
	public AddAllOpenTabsToCurrentSetAction() {
	
		super();
	}
	
	/**
	 * Returns the thread used by the platform to call {@link #update(AnActionEvent)}.
	 *
	 * @return {@link ActionUpdateThread#EDT}.
	 */
	@Override
	public @NotNull ActionUpdateThread getActionUpdateThread() {
	
		final ActionUpdateThread result = ActionUpdateThread.EDT;
		return result;
	}
	
	/**
	 * Enables the action when a current tab set exists and at least one editor tab is open.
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
		
			final TabSetsState state = TabSetsState.getInstance(project);
			enabled = state.getCurrentTabSet() != null && FileEditorManager.getInstance(project).getOpenFiles().length > 0;
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Adds all currently open tabs to the current tab set.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		if (project != null) {
		
			TabSetService.addAllOpenTabsToCurrentSet(project);
		}
	}
	
}
