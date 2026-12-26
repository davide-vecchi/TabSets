package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;

/**
 * Action opening the TabSets dialog on the Add tab to new tab set operation with the active tab as target.
 */
public final class AddActiveTabToNewTabSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action.
	 */
	public AddActiveTabToNewTabSetAction() {
	
		super(Operation.ADD_TO_NEW, "Add Active Tab to New Tab Set", true, false, true);
	}
	
}
