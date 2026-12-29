package com.davidevecchi.tabsets;

import com.davidevecchi.tabsets.TabSetsSettings.MembershipDisplay;
import com.intellij.openapi.fileEditor.impl.EditorTabTitleProvider;
import com.intellij.openapi.fileEditor.impl.UniqueNameEditorTabTitleProviderKt;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.util.io.FileUtil;
import com.intellij.openapi.util.text.HtmlChunk;
import com.intellij.openapi.vfs.VirtualFile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Editor tab tooltip provider appending the list of tab sets containing a file to its tooltip; membership is
 * many-to-many, so every containing tab set is listed in insertion order.
 */
public final class TabSetTabTooltipProvider implements EditorTabTitleProvider {

	/**
	 * Marker starting the membership suffix appended to an editor tab tooltip.
	 */
	private static final String SUFFIX_MARKER = " [Sets: ";
	
	/**
	 * Creates the provider; the platform instantiates it for the {@code com.intellij.editorTabTitleProvider} extension
	 * point.
	 */
	public TabSetTabTooltipProvider() {
	
		super();
	}
	
	/**
	 * Returns the custom editor tab caption when the membership display mode includes the caption and the file belongs
	 * to at least one tab set: the configured caption format with {@code {name}} replaced by the platform default tab
	 * title and {@code {sets}} replaced by the containing tab set names in insertion order.
	 *
	 * @param project the project owning the editor.<br>
	 *
	 * @param file the file whose tab title is requested.
	 *
	 * @return the formatted caption, or {@code null} to keep the platform tab title (tooltip-only mode or file in no
	 *         tab set).
	 */
	@Override
	public @Nullable String getEditorTabTitle(@NotNull Project project, @NotNull VirtualFile file) {
	
		final MembershipDisplay display = TabSetsSettings.getInstance().getMembershipDisplay();
		
		final String result;
		
		if (! isCaptionEnabled(display)) {
		
			result = null;
		}
		else {
		
			final String storedPath = project.isDisposed() ? null : TabSetService.getStoredPath(project, file);
			
			final List<String> names = storedPath == null ? new ArrayList<>() : getContainingSetNames(project, storedPath);
			
			if (names.isEmpty()) {
			
				result = null;
			}
			else {
			
				final String baseName = getDefaultTabTitle(project, file);
				
				result = formatCaption(TabSetsSettings.getInstance().getCaptionFormat(), baseName, names);
			}
		}
		return result;
	}
	
	/**
	 * Returns the tooltip of an editor tab when the membership display mode includes the tooltip and its file belongs
	 * to at least one tab set: the default file location followed by the {@code [Sets: A, B]} suffix listing every
	 * containing tab set in insertion order.
	 *
	 * @param project the project owning the editor.<br>
	 *
	 * @param file the file whose tab tooltip is requested.
	 *
	 * @return the tooltip HTML chunk, or {@code null} when the tooltip suffix is disabled or the file belongs to no tab
	 *         set so the platform default tooltip applies without a suffix.
	 */
	@Override
	public @Nullable HtmlChunk getEditorTabTooltipHtml(@NotNull Project project, @NotNull VirtualFile file) {
	
		final MembershipDisplay display = TabSetsSettings.getInstance().getMembershipDisplay();
		
		final HtmlChunk result;
		
		if (! isTooltipEnabled(display)) {
		
			result = null;
		}
		else {
		
			final String storedPath = project.isDisposed() ? null : TabSetService.getStoredPath(project, file);
			
			final List<String> names = storedPath == null ? new ArrayList<>() : getContainingSetNames(project, storedPath);
			
			if (names.isEmpty()) {
			
				result = null;
			}
			else {
			
				final String location = FileUtil.getLocationRelativeToUserHome(file.getPresentableUrl());
				
				result = HtmlChunk.text(location + TabSetService.membershipTooltipSuffix(names));
			}
		}
		return result;
	}
	
	/**
	 * Returns whether the given membership display mode shows the membership suffix in the editor tab tooltip.
	 *
	 * @param display the membership display mode, may be {@code null}.
	 *
	 * @return {@code true} for tooltip-only or both modes.
	 */
	public static boolean isTooltipEnabled(MembershipDisplay display) {
	
		final boolean result = display != MembershipDisplay.CAPTION_ONLY;
		
		return result;
	}
	
	/**
	 * Returns whether the given membership display mode shows the membership in the editor tab caption.
	 *
	 * @param display the membership display mode, may be {@code null}.
	 *
	 * @return {@code true} for caption-only or both modes.
	 */
	public static boolean isCaptionEnabled(MembershipDisplay display) {
	
		final boolean result = display == MembershipDisplay.CAPTION_ONLY || display == MembershipDisplay.BOTH;
		
		return result;
	}
	
	/**
	 * Formats a tab caption from the caption format by replacing the {@code {name}} placeholder with the base tab title
	 * and the {@code {sets}} placeholder with the containing tab set names joined by a comma; blank formats fall back to
	 * the default caption format.
	 *
	 * @param format the caption format, may be {@code null}.<br>
	 *
	 * @param baseName the platform default tab title of the file, may be {@code null}.<br>
	 *
	 * @param setNames the display names of the containing tab sets in insertion order, may be {@code null}.
	 *
	 * @return the formatted caption text.
	 */
	public static String formatCaption(String format, String baseName, List<String> setNames) {
	
		final String normalizedFormat = TabSetsSettings.normalizeCaptionFormat(format);
		
		final String baseText = baseName == null ? "" : baseName;
		
		final String setsText = setNames == null ? "" : String.join(", ", setNames);
		
		final String result = normalizedFormat.replace(TabSetsSettings.CAPTION_NAME_PLACEHOLDER, baseText).replace(TabSetsSettings.CAPTION_SETS_PLACEHOLDER, setsText);
		
		return result;
	}
	
	/**
	 * Refreshes an existing editor tab tooltip by replacing its membership suffix with the current list of containing
	 * tab sets (omitted when the file belongs to none), preserving the platform base tooltip such as the preview hint.
	 *
	 * @param project the project owning the tab sets.<br>
	 *
	 * @param file the file whose tooltip is refreshed.<br>
	 *
	 * @param currentTooltip the current tooltip HTML chunk of the tab.
	 *
	 * @return the refreshed tooltip HTML chunk.
	 */
	public static HtmlChunk refreshTooltip(Project project, VirtualFile file, HtmlChunk currentTooltip) {
	
		final String currentText = currentTooltip == null ? "" : currentTooltip.toString();
		
		final String baseText = stripMembershipSuffix(currentText);
		
		final MembershipDisplay display = TabSetsSettings.getInstance().getMembershipDisplay();
		
		final String suffixHtml;
		
		if (isTooltipEnabled(display)) {
		
			final String storedPath = project.isDisposed() ? null : TabSetService.getStoredPath(project, file);
			
			final List<String> names = storedPath == null ? new ArrayList<>() : getContainingSetNames(project, storedPath);
			
			suffixHtml = HtmlChunk.text(TabSetService.membershipTooltipSuffix(names)).toString();
		}
		else {
		
			suffixHtml = "";
		}
		final HtmlChunk result = HtmlChunk.raw(baseText + suffixHtml);
		
		return result;
	}
	
	/**
	 * Removes a previously appended membership suffix from a tooltip text.
	 *
	 * @param tooltipText the tooltip text, may be empty.
	 *
	 * @return the tooltip text without the {@code [Sets: ...]} suffix.
	 */
	public static String stripMembershipSuffix(String tooltipText) {
	
		final String result;
		
		final int markerIndex = tooltipText == null ? -1 : tooltipText.lastIndexOf(SUFFIX_MARKER);
		
		if (markerIndex >= 0 && tooltipText.endsWith("]")) {
		
			result = tooltipText.substring(0, markerIndex);
		}
		else {
		
			result = tooltipText == null ? "" : tooltipText;
		}
		return result;
	}
	
	/**
	 * Returns the platform default tab title of a file: the platform unique-name editor tab title when available,
	 * otherwise the file presentable name; it does not re-enter this provider.
	 *
	 * @param project the project owning the editor.<br>
	 *
	 * @param file the file whose default tab title is requested.
	 *
	 * @return the default tab title of the file.
	 */
	private static String getDefaultTabTitle(Project project, VirtualFile file) {
	
		String title = UniqueNameEditorTabTitleProviderKt.doGetUniqueNameEditorTabTitle(project, file);
		
		if (title == null) {
		
			title = file.getPresentableName();
		}
		final String result = title;
		
		return result;
	}
	
	/**
	 * Returns the display names of every tab set containing the given stored path, in insertion order.
	 *
	 * @param project the project owning the tab sets.<br>
	 *
	 * @param storedPath the stored path to look for.
	 *
	 * @return the containing tab set display names; empty when none contains the path.
	 */
	private static List<String> getContainingSetNames(Project project, String storedPath) {
	
		final List<String> result = new ArrayList<>();
		
		for (TabSet tabSet : TabSetsState.getInstance(project).findTabSetsContaining(storedPath)) {
		
			result.add(tabSet.name);
		}
		return result;
	}
	
}
