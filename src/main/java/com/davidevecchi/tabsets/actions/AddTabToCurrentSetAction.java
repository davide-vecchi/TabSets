package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetsState;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Editor tab context menu action adding the selected tabs to the current tab set.
 */
public final class AddTabToCurrentSetAction extends AnAction {

	/**
	 * Creates the action.
	 */
	public AddTabToCurrentSetAction() {
	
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
	 * Enables the action when a current tab set exists and the context targets at least one file.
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
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			enabled = state.getCurrentTabSet() != null && ! files.isEmpty();
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Adds the context tabs to the current tab set.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		if (project != null) {
		
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			TabSetService.addTabsToCurrentSet(project, files);
		}
	}
	
}
