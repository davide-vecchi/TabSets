package com.davidevecchi.tabsets.actions;

import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;

import java.util.EnumSet;

/**
 * Action opening the TabSets dialog on the Open set operation only.
 */
public final class LoadTabSetAction extends AbstractTabSetAction {

	/**
	 * Creates the action, allowing only the Open set operation.
	 */
	public LoadTabSetAction() {
	
		super(Operation.LOAD, "Open Set", false, false, EnumSet.of(Operation.LOAD));
	}
	
}
