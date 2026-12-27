package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;

/**
 * Action opening the TabSets dialog on the Open set operation.
 */
public final class LoadTabSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action.
	 */
	public LoadTabSetAction() {
	
		super(Operation.LOAD, "Open Set");
	}
	
}
