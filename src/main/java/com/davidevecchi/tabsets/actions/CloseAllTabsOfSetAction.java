package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSet;
import com.davidevecchi.tabsets.TabSetService;
import com.davidevecchi.tabsets.TabSetsState;
import com.davidevecchi.tabsets.ui.CloseAllTabsOfSetDialog;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.util.List;

/**
 * Action closing all currently open editor tabs belonging to a chosen saved tab set.
 */
public final class CloseAllTabsOfSetAction extends AnAction {

	/**
	 * Creates the action.
	 */
	public CloseAllTabsOfSetAction() {
	
		super();
	}
	
	/**
	 * Returns the thread used by the platform to call {@link #update(AnActionEvent)}.
	 *
	 * @return {@link ActionUpdateThread#BGT}.
	 */
	@Override
	public @NotNull ActionUpdateThread getActionUpdateThread() {
	
		final ActionUpdateThread result = ActionUpdateThread.BGT;
		
		return result;
	}
	
	/**
	 * Enables the action when at least one tab set is saved.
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
		
			enabled = ! TabSetsState.getInstance(project).getNames().isEmpty();
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Asks for the tab set to close (the dialog is the confirmation), then closes every currently open editor tab
	 * belonging to that set, leaving the saved tab sets unchanged.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null) {
		
			final TabSetsState state = TabSetsState.getInstance(project);
			
			final List<String> names = state.getNames();
			
			if (! names.isEmpty()) {
			
				final String chosenName = CloseAllTabsOfSetDialog.chooseTabSet(project, names, state.getLastUsedTabSetName());
				
				final TabSet tabSet = chosenName == null ? null : state.findByName(chosenName);
				
				if (tabSet != null) {
				
					TabSetService.closeEditorFiles(project, TabSetService.getOpenFilesInTabSet(project, tabSet));
				}
			}
		}
	}
	
}
