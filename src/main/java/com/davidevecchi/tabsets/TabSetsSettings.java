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
	 * Default caption format: the platform tab title followed by the containing tab set names in square brackets.
	 */
	public static final String DEFAULT_CAPTION_FORMAT = "{name} [{sets}]";
	
	/**
	 * Caption format placeholder replaced with the platform default tab title of the file.
	 */
	public static final String CAPTION_NAME_PLACEHOLDER = "{name}";
	
	/**
	 * Caption format placeholder replaced with the containing tab set names in insertion order, joined by a comma.
	 */
	public static final String CAPTION_SETS_PLACEHOLDER = "{sets}";
	
	/**
	 * How the tab sets containing an editor tab are displayed.
	 */
	public enum MembershipDisplay {
	
		/**
		 * The membership is listed in the editor tab tooltip only; the tab caption is the platform default.
		 */
		TOOLTIP_ONLY,
		
		/**
		 * The membership is shown in the tab caption using the configured caption format; the tooltip is the platform
		 * default.
		 */
		CAPTION_ONLY,
		
		/**
		 * The membership is shown both in the tab caption using the caption format and in the editor tab tooltip.
		 */
		BOTH
		
	}
	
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
	 * Returns how the membership of editor tabs in tab sets is displayed.
	 *
	 * @return the membership display mode, never {@code null}.
	 */
	public MembershipDisplay getMembershipDisplay() {
	
		final MembershipDisplay result = this.state.membershipDisplay == null ? MembershipDisplay.TOOLTIP_ONLY : this.state.membershipDisplay;
		
		return result;
	}
	
	/**
	 * Sets how the membership of editor tabs in tab sets is displayed.
	 *
	 * @param membershipDisplay the membership display mode, {@code null} resets it to tooltip only.
	 */
	public void setMembershipDisplay(MembershipDisplay membershipDisplay) {
	
		this.state.membershipDisplay = membershipDisplay == null ? MembershipDisplay.TOOLTIP_ONLY : membershipDisplay;
	}
	
	/**
	 * Returns the caption format used when the membership is shown in the tab caption.
	 *
	 * @return the normalized caption format, never blank.
	 */
	public String getCaptionFormat() {
	
		final String result = normalizeCaptionFormat(this.state.captionFormat);
		
		return result;
	}
	
	/**
	 * Sets the caption format used when the membership is shown in the tab caption.
	 *
	 * @param captionFormat the caption format, blank or {@code null} restores the default format.
	 */
	public void setCaptionFormat(String captionFormat) {
	
		this.state.captionFormat = normalizeCaptionFormat(captionFormat);
	}
	
	/**
	 * Returns the normalized caption format: trimmed, falling back to the default format when blank.
	 *
	 * @param captionFormat the caption format to normalize, may be {@code null}.
	 *
	 * @return the normalized caption format, never blank.
	 */
	public static String normalizeCaptionFormat(String captionFormat) {
	
		final String result;
		
		if (captionFormat == null || captionFormat.trim().isEmpty()) {
		
			result = DEFAULT_CAPTION_FORMAT;
		}
		else {
		
			result = captionFormat.trim();
		}
		return result;
	}
	
	/**
	 * Returns the display name of the project tab set last selected in the Settings page when Apply or OK was
	 * clicked, used to preselect it when the page is opened again.
	 *
	 * @return the remembered display name, or {@code null} when none is remembered.
	 */
	public String getLastSettingsSelectedTabSetName() {
	
		final String result = this.state.lastSettingsSelectedTabSetName;
		
		return result;
	}
	
	/**
	 * Sets the display name of the project tab set last selected in the Settings page when Apply or OK is clicked.
	 *
	 * @param lastSettingsSelectedTabSetName the display name to remember, or {@code null} or blank to clear it.
	 */
	public void setLastSettingsSelectedTabSetName(String lastSettingsSelectedTabSetName) {
	
		this.state.lastSettingsSelectedTabSetName = lastSettingsSelectedTabSetName == null || lastSettingsSelectedTabSetName.trim().isEmpty() ? null : lastSettingsSelectedTabSetName.trim();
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
		
		if (this.state.membershipDisplay == null) {
		
			this.state.membershipDisplay = MembershipDisplay.TOOLTIP_ONLY;
		}
		this.state.captionFormat = normalizeCaptionFormat(this.state.captionFormat);
	}
	
	/**
	 * Persistent application-level settings data.
	 */
	public static final class Data {
	
		/**
		 * Whether loading a tab set closes the currently open editors first; defaults to replacing mode.
		 */
		public boolean closeEditorsOnLoad = true;
		
		/**
		 * How the membership of editor tabs in tab sets is displayed; defaults to tooltip only.
		 */
		public MembershipDisplay membershipDisplay = MembershipDisplay.TOOLTIP_ONLY;
		
		/**
		 * Caption format used when the membership is shown in the tab caption; defaults to {@value #DEFAULT_CAPTION_FORMAT}.
		 */
		public String captionFormat = DEFAULT_CAPTION_FORMAT;
		
		/**
		 * Display name of the project tab set last selected in the Settings page when Apply or OK was clicked, or
		 * {@code null} when none is remembered.
		 */
		public String lastSettingsSelectedTabSetName = null;
		
	}
	
}
