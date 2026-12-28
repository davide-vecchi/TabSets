package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;

import java.util.EnumSet;

/**
 * Action opening the TabSets dialog on the Save operation only.
 */
public final class SaveTabSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action, allowing only the Save operation.
	 */
	public SaveTabSetAction() {
	
		super(Operation.SAVE, "Save Set", false, false, EnumSet.of(Operation.SAVE));
	}
	
}
