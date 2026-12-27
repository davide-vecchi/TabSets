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
 * Editor tab context submenu entry removing the context tabs from one named tab set. Membership is many-to-many: the
 * tabs are removed only from this tab set and stay in every other tab set containing them.
 */
public final class RemoveTabFromSetAction extends AnAction {

	/**
	 * Display name of the tab set the context tabs are removed from, or {@code null} for the disabled placeholder entry
	 * shown when no saved tab set contains the context tabs.
	 */
	private final String tabSetName;
	
	/**
	 * Creates the action targeting the given tab set, or the disabled placeholder when the name is {@code null}.
	 *
	 * @param tabSetName {@link #tabSetName}.
	 */
	public RemoveTabFromSetAction(String tabSetName) {
	
		super();
		
		this.tabSetName = tabSetName;
	}
	
	/**
	 * Returns the menu text of the removal entry for the given tab set name.
	 *
	 * @param tabSetName the display name of the tab set, or {@code null} for the disabled placeholder.
	 *
	 * @return {@code "Remove Tab from Set '<name>'..."}, or {@code "Remove Tab from Set..."} when the name is
	 *         {@code null}.
	 */
	public static String actionText(String tabSetName) {
	
		final String result = tabSetName == null ? "Remove Tab from Set..." : "Remove Tab from Set '" + tabSetName + "'...";
		
		return result;
	}
	
	/**
	 * Returns the dialog title matching the menu text of the removal entry for the given tab set name.
	 *
	 * @param tabSetName the display name of the tab set.
	 *
	 * @return {@code "Remove Tab from Set '<name>'"}, without the trailing ellipsis.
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
	 * Sets the entry text for its target tab set and enables the entry only when the target set still exists and the
	 * context targets at least one file.
	 *
	 * @param event the action event.
	 */
	@Override
	public void update(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		event.getPresentation().setText(actionText(this.tabSetName));
		
		final boolean enabled;
		
		if (project == null || this.tabSetName == null) {
		
			enabled = false;
		}
		else {
		
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			
			enabled = ! files.isEmpty() && TabSetsState.getInstance(project).findByName(this.tabSetName) != null;
		}
		event.getPresentation().setEnabled(enabled);
	}
	
	/**
	 * Opens the shared dialog on the Remove tab from set operation with the context tabs as target and the dialog fixed
	 * to this entry's tab set, so only the chosen set is affected and other memberships stay intact.
	 *
	 * @param event the action event.
	 */
	@Override
	public void actionPerformed(@NotNull AnActionEvent event) {
	
		final Project project = event.getProject();
		
		if (project != null && this.tabSetName != null) {
		
			final TabSet tabSet = TabSetsState.getInstance(project).findByName(this.tabSetName);
			
			final List<VirtualFile> files = TabSetService.getContextFiles(project, event.getDataContext());
			
			if (tabSet != null && ! files.isEmpty()) {
			
				final TabSetsDialog dialog = new TabSetsDialog(project, Operation.REMOVE_FROM_EXISTING, files, EnumSet.of(Operation.REMOVE_FROM_EXISTING), dialogTitle(tabSet.name), tabSet.name, false);
				
				dialog.showAndGet();
			}
		}
	}
	
}
