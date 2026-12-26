package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;

/**
 * Action opening the TabSets dialog on the Save operation.
 */
public final class SaveTabSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action.
	 */
	public SaveTabSetAction() {
	
		super(Operation.SAVE, "Save Tab Set");
	}
	
}
