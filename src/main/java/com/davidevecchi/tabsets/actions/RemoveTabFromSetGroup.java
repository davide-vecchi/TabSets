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

import java.util.ArrayList;
import java.util.List;

/**
 * Editor tab context submenu listing one removal entry for every saved tab set containing at least one of the context
 * tabs, in set insertion order. Membership is many-to-many, so the same tabs can appear under several containing sets;
 * when none contains them, the submenu shows a disabled placeholder entry.
 */
public final class RemoveTabFromSetGroup extends ActionGroup {

	/**
	 * Creates the dynamic submenu; its text and description come from the plugin registration.
	 */
	public RemoveTabFromSetGroup() {
	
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
	 * Returns one removal entry per containing tab set in insertion order, or a disabled placeholder entry when no
	 * saved tab set contains any target context file; the entries use the union of the sets containing any context tab.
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
			
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			
			final List<TabSet> containingSets = TabSetService.findContainingTabSets(project, files);
			
			result = buildRemovalEntries(containingSets, false);
		}
		return result;
	}
	
	/**
	 * Builds the removal submenu entries: one entry per containing tab set in insertion order, or a disabled
	 * placeholder entry when none contains the targets.
	 *
	 * @param containingSets the saved tab sets containing the targets, in insertion order.<br>
	 *
	 * @param activeTabOnly whether the entries target the active tab only (Tools menu) instead of the editor tab
	 * context tabs.
	 *
	 * @return the dynamic submenu children.
	 */
	static AnAction @NotNull [] buildRemovalEntries(List<TabSet> containingSets, boolean activeTabOnly) {
	
		final AnAction[] result;
		
		if (containingSets.isEmpty()) {
		
			result = new AnAction[]{new RemoveTabFromSetAction(null, activeTabOnly)};
		}
		else {
		
			final List<AnAction> actions = new ArrayList<>();
			
			for (TabSet tabSet : containingSets) {
			
				actions.add(new RemoveTabFromSetAction(tabSet.name, activeTabOnly));
			}
			result = actions.toArray(new AnAction[0]);
		}
		return result;
	}
	
}
