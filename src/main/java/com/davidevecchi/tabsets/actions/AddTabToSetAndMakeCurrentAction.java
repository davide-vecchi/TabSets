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
 * Editor tab context menu action adding the selected tabs to a chosen existing tab set and making it current.
 */
public final class AddTabToSetAndMakeCurrentAction extends AnAction {

	/**
	 * Creates the action.
	 */
	public AddTabToSetAndMakeCurrentAction() {
	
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
	 * Enables the action when at least one tab set exists and the context targets at least one file.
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
			
			enabled = ! state.getNames().isEmpty() && ! files.isEmpty();
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Opens the shared dialog on the Add tab to existing tab set operation with the context tabs as target.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null) {
		
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			
			if (! files.isEmpty()) {
			
				final TabSetsDialog dialog = new TabSetsDialog(project, Operation.ADD_TO_EXISTING, files, EnumSet.of(Operation.ADD_TO_EXISTING, Operation.ADD_TO_NEW), "Add Tab to Set and Make Set Current");
				
				dialog.showAndGet();
			}
		}
	}
	
}
