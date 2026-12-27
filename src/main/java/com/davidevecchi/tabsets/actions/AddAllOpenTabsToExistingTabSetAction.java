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
 * Action adding all currently open tabs to a chosen existing tab set; shown in the Tools menu and the editor tab menu.
 */
public final class AddAllOpenTabsToExistingTabSetAction extends AnAction {

	/**
	 * Creates the action.
	 */
	public AddAllOpenTabsToExistingTabSetAction() {
	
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
	 * Enables the action when at least one tab set exists and at least one editor tab is open.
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
			
			final List<VirtualFile> files = TabSetService.getOpenFiles(project);
			
			enabled = ! state.getNames().isEmpty() && ! files.isEmpty();
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Opens the shared dialog on the Add tab to existing tab set operation with all currently open tabs as target.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null) {
		
			final TabSetsState state = TabSetsState.getInstance(project);
			
			final List<VirtualFile> files = TabSetService.getOpenFiles(project);
			
			if (! state.getNames().isEmpty() && ! files.isEmpty()) {
			
				final TabSetsDialog dialog = new TabSetsDialog(project, Operation.ADD_TO_EXISTING, files, EnumSet.of(Operation.ADD_TO_EXISTING, Operation.ADD_TO_NEW), "Add All Open Tabs to Existing Tab Set");
				
				dialog.showAndGet();
			}
		}
	}
	
}
