package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSet;
import com.davidevecchi.tabsets.TabSetService;
import com.intellij.openapi.actionSystem.ActionGroup;
import com.intellij.openapi.actionSystem.ActionUpdateThread;
import com.intellij.openapi.actionSystem.AnAction;
import com.intellij.openapi.actionSystem.AnActionEvent;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Tools menu submenu listing one removal entry for every saved tab set containing the active tab, in set insertion
 * order. Membership is many-to-many, so the active tab can appear under several containing sets; when none contains it,
 * the submenu shows a disabled placeholder entry.
 */
public final class RemoveActiveTabFromSetGroup extends ActionGroup {

	/**
	 * Creates the dynamic submenu; its text and description come from the plugin registration.
	 */
	public RemoveActiveTabFromSetGroup() {
	
		super();
	}
	
	/**
	 * Returns the thread used by the platform to build and update the submenu.
	 *
	 * @return {@link ActionUpdateThread#EDT}.
	 */
	@Override
	public @NotNull ActionUpdateThread getActionUpdateThread() {
	
		final ActionUpdateThread result = ActionUpdateThread.EDT;
		
		return result;
	}
	
	/**
	 * Returns one removal entry per saved tab set containing the active tab in insertion order, targeting the active
	 * tab only, or a disabled placeholder entry when no saved tab set contains it or no file is active.
	 *
	 * @param event the action event, may be {@code null}.
	 *
	 * @return the dynamic submenu children.
	 */
	@Override
	public AnAction @NotNull [] getChildren(@Nullable AnActionEvent event) {
	
		final AnAction[] result;
		
		if (event == null || event.getProject() == null) {
		
			result = new AnAction[0];
		}
		else {
		
			final Project project = event.getProject();
			
			final List<VirtualFile> files = TabSetService.getActiveFiles(project);
			
			final List<TabSet> containingSets = TabSetService.findContainingTabSets(project, files);
			
			result = RemoveTabFromSetGroup.buildRemovalEntries(containingSets, true);
		}
		return result;
	}
	
}
