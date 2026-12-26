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

/**
 * Editor tab context menu action adding the selected tabs to the current tab set, or opening the shared dialog when
 * no current tab set exists.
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
	 * Enables the action when the context targets at least one file.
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
		
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			
			enabled = ! files.isEmpty();
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Adds the context tabs to the current tab set, or opens the shared dialog on the available add-tab operation when
	 * no current tab set exists.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null) {
		
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			
			if (! files.isEmpty()) {
			
				final TabSetsState state = TabSetsState.getInstance(project);
				
				if (state.getCurrentTabSet() == null) {
				
					final Operation initialOperation = state.getNames().isEmpty() ? Operation.ADD_TO_NEW : Operation.ADD_TO_EXISTING;
					
					final TabSetsDialog dialog = new TabSetsDialog(project, initialOperation, files, EnumSet.of(Operation.ADD_TO_EXISTING, Operation.ADD_TO_NEW), "Add Tab to Current Set");
					
					dialog.showAndGet();
				}
				else {
				
					TabSetService.addTabsToCurrentSet(project, files);
				}
			}
		}
	}
	
}
