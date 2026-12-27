package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.TabSetsState;
import com.davidevecchi.tabsets.ui.TabSetsDialog;
import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;
import com.intellij.openapi.project.Project;

import java.util.EnumSet;

/**
 * Action opening the TabSets dialog on the Add tab operation with the active tab as target.
 */
public final class AddActiveTabToSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action, enabled when an active file is available and allowing both add operations.
	 */
	public AddActiveTabToSetAction() {
	
		super(Operation.ADD_TO_EXISTING, "Add Active Tab to Set", true, false, EnumSet.of(Operation.ADD_TO_EXISTING, Operation.ADD_TO_NEW));
	}
	
	/**
	 * Returns the initial operation: Add to existing when a saved set exists, Add to new otherwise.
	 *
	 * @param project the project in which the action runs.
	 *
	 * @return {@link TabSetsDialog#resolveAddOperation(boolean)} for the saved sets of the project.
	 */
	@Override
	protected Operation getInitialOperation(Project project) {
	
		final boolean hasTabSets = ! TabSetsState.getInstance(project).getNames().isEmpty();
		
		final Operation result = TabSetsDialog.resolveAddOperation(hasTabSets);
		
		return result;
	}
	
}
