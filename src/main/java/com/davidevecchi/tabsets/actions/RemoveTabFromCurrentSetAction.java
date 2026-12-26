package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSet;
import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetService.CaptureResult;
import com.davidevecchi.tabsets.TabSetsState;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Editor tab context menu action removing the selected tabs from the current tab set.
 */
public final class RemoveTabFromCurrentSetAction extends AnAction {

	/**
	 * Creates the action.
	 */
	public RemoveTabFromCurrentSetAction() {
	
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
	 * Enables the action when a current tab set exists and contains at least one of the context files.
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
			
			final TabSet current = state.getCurrentTabSet();
			
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			
			if (current != null && ! files.isEmpty()) {
			
				final CaptureResult capture = TabSetService.captureFiles(project, files);
				
				enabled = state.containsAnyPath(current, capture.filePaths);
			}
			else {
			
				enabled = false;
			}
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Removes the context tabs from the current tab set.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null) {
		
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			
			TabSetService.removeTabsFromCurrentSet(project, files);
		}
	}
	
}
