package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;

import java.util.EnumSet;

/**
 * Action opening the TabSets dialog on the Update (overwrite) operation only.
 */
public final class UpdateTabSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action, allowing only the Update operation.
	 */
	public UpdateTabSetAction() {
	
		super(Operation.UPDATE, "Update Set", false, false, EnumSet.of(Operation.UPDATE));
	}
	
}
