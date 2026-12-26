package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;

import java.util.EnumSet;

/**
 * Action opening the TabSets dialog on the Add tab to existing tab set operation with the active tab as target.
 */
public final class AddActiveTabToExistingTabSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action.
	 */
	public AddActiveTabToExistingTabSetAction() {
	
		super(Operation.ADD_TO_EXISTING, "Add Active Tab to Existing Tab Set", true, true, EnumSet.of(Operation.ADD_TO_EXISTING, Operation.ADD_TO_NEW));
	}
	
}
