package com.davidevecchi.tabsets;

import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import org.jetbrains.annotations.NotNull;

/**
 * Application-level settings of the TabSets plugin, remembered across projects and IDE restarts.
 */
@State(name = "TabSetsSettings", storages = @Storage("tabsets-settings.xml"))
public final class TabSetsSettings implements PersistentStateComponent<TabSetsSettings.Data> {

	/**
	 * Application-level persistent data.
	 */
	private Data state = new Data();
	
	/**
	 * Returns the application service instance.
	 *
	 * @return the TabSets settings service.
	 */
	public static TabSetsSettings getInstance() {
	
		final TabSetsSettings result = ApplicationManager.getApplication().getService(TabSetsSettings.class);
		
		return result;
	}
	
	/**
	 * Returns whether loading a tab set closes the currently open editors first (replacing mode).
	 *
	 * @return {@code true} for replacing mode, {@code false} for additive mode.
	 */
	public boolean isCloseEditorsOnLoad() {
	
		final boolean result = this.state.closeEditorsOnLoad;
		
		return result;
	}
	
	/**
	 * Sets whether loading a tab set closes the currently open editors first (replacing mode).
	 *
	 * @param closeEditorsOnLoad {@code true} for replacing mode, {@code false} for additive mode.
	 */
	public void setCloseEditorsOnLoad(boolean closeEditorsOnLoad) {
	
		this.state.closeEditorsOnLoad = closeEditorsOnLoad;
	}
	
	/**
	 * Returns the persistent state of the component.
	 *
	 * @return the live persistent state.
	 */
	@Override
	public Data getState() {
	
		final Data result = this.state;
		
		return result;
	}
	
	/**
	 * Loads the persistent state of the component.
	 *
	 * @param state the state read from the settings file, never {@code null}.
	 */
	@Override
	public void loadState(@NotNull Data state) {
	
		this.state = state == null ? new Data() : state;
	}
	
	/**
	 * Persistent application-level settings data.
	 */
	public static final class Data {
	
		/**
		 * Whether loading a tab set closes the currently open editors first; defaults to replacing mode.
		 */
		public boolean closeEditorsOnLoad = true;
		
	}
	
}
