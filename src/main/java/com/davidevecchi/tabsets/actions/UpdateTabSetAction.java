package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;

/**
 * Action opening the TabSets dialog on the Update (overwrite) operation.
 */
public final class UpdateTabSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action.
	 */
	public UpdateTabSetAction() {
	
		super(Operation.UPDATE, "Update Tab Set");
	}
	
}
