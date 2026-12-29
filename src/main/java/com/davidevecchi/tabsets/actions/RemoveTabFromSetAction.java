package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSet;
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
 * Submenu entry removing tabs from one named tab set: the context tabs in the editor tab submenu, or the active tab
 * only in the Tools menu submenu. Membership is many-to-many: the tabs are removed only from this tab set and stay in
 * every other tab set containing them.
 */
public final class RemoveTabFromSetAction extends AnAction {

	/**
	 * Display name of the tab set the tabs are removed from, or {@code null} for the disabled placeholder entry shown
	 * when no saved tab set contains the targets.
	 */
	private final String tabSetName;
	
	/**
	 * Whether the entry targets the active tab only (Tools menu) instead of the editor tab context tabs.
	 */
	private final boolean activeTabOnly;
	
	/**
	 * Creates the action targeting the given tab set with the editor tab context tabs, or the disabled placeholder when
	 * the name is {@code null}.
	 *
	 * @param tabSetName {@link #tabSetName}.
	 */
	public RemoveTabFromSetAction(String tabSetName) {
	
		this(tabSetName, false);
	}
	
	/**
	 * Creates the action targeting the given tab set, or the disabled placeholder when the name is {@code null}.
	 *
	 * @param tabSetName {@link #tabSetName}.<br>
	 *
	 * @param activeTabOnly {@link #activeTabOnly}.
	 */
	public RemoveTabFromSetAction(String tabSetName, boolean activeTabOnly) {
	
		super();
		
		this.tabSetName = tabSetName;
		
		this.activeTabOnly = activeTabOnly;
	}
	
	/**
	 * Returns the editor tab submenu entry text for the given tab set name: only the set display name, without quotes.
	 *
	 * @param tabSetName the display name of the tab set, or {@code null} for the disabled placeholder.
	 *
	 * @return the set display name, or {@code "Remove Tab from Set..."} when the name is {@code null}.
	 */
	public static String actionText(String tabSetName) {
	
		final String result = actionText(tabSetName, false);
		
		return result;
	}
	
	/**
	 * Returns the submenu entry text for the given tab set name: only the set display name, without quotes.
	 *
	 * @param tabSetName the display name of the tab set, or {@code null} for the disabled placeholder.<br>
	 *
	 * @param activeTabOnly whether the entry belongs to the active-tab Tools submenu, which uses the
	 * {@code "Remove Active Tab from Set..."} placeholder.
	 *
	 * @return the set display name, or {@code "Remove Tab from Set..."} when the name is {@code null} and
	 * {@code activeTabOnly} is {@code false}, or {@code "Remove Active Tab from Set..."} when it is {@code true}.
	 */
	public static String actionText(String tabSetName, boolean activeTabOnly) {
	
		final String result;
		
		if (tabSetName != null) {
		
			result = tabSetName;
		}
		else if (activeTabOnly) {
		
			result = "Remove Active Tab from Set...";
		}
		else {
		
			result = "Remove Tab from Set...";
		}
		return result;
	}
	
	/**
	 * Returns the dialog title for removing tabs from the given tab set.
	 *
	 * @param tabSetName the display name of the tab set.
	 *
	 * @return {@code "Remove Tab from Set '<name>'"}, without a trailing ellipsis.
	 */
	public static String dialogTitle(String tabSetName) {
	
		final String result = "Remove Tab from Set '" + tabSetName + "'";
		
		return result;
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
	 * Returns the files targeted by this entry: the active tab only in active-tab mode, otherwise the context tabs.
	 *
	 * @param project the project in which the action runs.<br>
	 *
	 * @param event the action event.
	 *
	 * @return the targeted files, possibly empty.
	 */
	private List<VirtualFile> getTargetFiles(Project project, AnActionEvent event) {
	
		final List<VirtualFile> result;
		
		if (this.activeTabOnly) {
		
			result = TabSetService.getActiveFiles(project);
		}
		else {
		
			result = TabSetService.getContextFiles(project, event.getDataContext());
		}
		return result;
	}
	
	/**
	 * Sets the entry text for its target tab set and enables the entry only when the target set still exists and the
	 * targeted files are not empty.
	 *
	 * @param event the action event.
	 */
	@Override
	public void update(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		event.getPresentation().setText(actionText(this.tabSetName, this.activeTabOnly));
		
		final boolean enabled;
		
		if (project == null || this.tabSetName == null) {
		
			enabled = false;
		}
		else {
		
			final List<VirtualFile> files = getTargetFiles(project, event);
			
			enabled = ! files.isEmpty() && TabSetsState.getInstance(project).findByName(this.tabSetName) != null;
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Opens the shared dialog on the Remove tab from set operation with the targeted tabs (context tabs or active tab)
	 * as target and the dialog fixed to this entry's tab set, so only the chosen set is affected and other memberships
	 * stay intact.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null && this.tabSetName != null) {
		
			final TabSet tabSet = TabSetsState.getInstance(project).findByName(this.tabSetName);
			
			final List<VirtualFile> files = getTargetFiles(project, event);
			
			if (tabSet != null && ! files.isEmpty()) {
			
				final TabSetsDialog dialog = new TabSetsDialog(project, Operation.REMOVE_FROM_EXISTING, files, EnumSet.of(Operation.REMOVE_FROM_EXISTING), dialogTitle(tabSet.name), tabSet.name, false);
				
				dialog.showAndGet();
			}
		}
	}
	
}
