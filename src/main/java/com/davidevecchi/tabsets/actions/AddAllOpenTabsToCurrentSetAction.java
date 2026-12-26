package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetsState;
import com.davidevecchi.tabsets.ui.TabSetsDialog;
import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;

import java.util.EnumSet;
import java.util.List;

/**
 * Action adding all currently open tabs to the current tab set, or opening the shared dialog on Save when no current
 * tab set exists; shown in the Tools menu and the editor tab menu.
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
	 * Enables the action when at least one editor tab is open.
	 *
	 * @param event The action event.
	 */
	@Override
	public void update(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		final boolean enabled;
		
		if (project == null) {
		
			enabled = false;
		}
		else {
		
			enabled = FileEditorManager.getInstance(project).getOpenFiles().length > 0;
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Adds all currently open tabs to the current tab set, or opens the shared dialog on Save when no current tab set
	 * exists.
	 *
	 * @param event The action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null) {
		
			final TabSetsState state = TabSetsState.getInstance(project);
			
			if (state.getCurrentTabSet() == null) {
			
				final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
				
				final TabSetsDialog dialog = new TabSetsDialog(project, Operation.SAVE, files, EnumSet.of(Operation.SAVE), "Add All Open Tabs to Current Set");
				
				dialog.showAndGet();
			}
			else {
			
				TabSetService.addAllOpenTabsToCurrentSet(project);
			}
		}
	}
	
}
