package com.davidevecchi.tabsets;

import com.intellij.openapi.fileEditor.impl.EditorTabTitleProvider;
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
	 * Returns no custom editor tab title.
	 *
	 * @param project the project owning the editor.<br>
	 *
	 * @param file the file whose tab title is requested.
	 *
	 * @return always {@code null}, keeping the platform tab title.
	 */
	@Override
	public @Nullable String getEditorTabTitle(@NotNull Project project, @NotNull VirtualFile file) {
	
		final String result = null;
		
		return result;
	}
	
	/**
	 * Returns the tooltip of an editor tab when its file belongs to at least one tab set: the default file location
	 * followed by the {@code [Sets: A, B]} suffix listing every containing tab set in insertion order.
	 *
	 * @param project the project owning the editor.<br>
	 *
	 * @param file the file whose tab tooltip is requested.
	 *
	 * @return the tooltip HTML chunk, or {@code null} when the file belongs to no tab set so the platform default
	 *         tooltip applies without a suffix.
	 */
	@Override
	public @Nullable HtmlChunk getEditorTabTooltipHtml(@NotNull Project project, @NotNull VirtualFile file) {
	
		final HtmlChunk result;
		
		final String storedPath = project.isDisposed() ? null : TabSetService.getStoredPath(project, file);
		
		final List<String> names = storedPath == null ? new ArrayList<>() : getContainingSetNames(project, storedPath);
		
		if (names.isEmpty()) {
		
			result = null;
		}
		else {
		
			final String location = FileUtil.getLocationRelativeToUserHome(file.getPresentableUrl());
			
			result = HtmlChunk.text(location + TabSetService.membershipTooltipSuffix(names));
		}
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
		
		final String storedPath = project.isDisposed() ? null : TabSetService.getStoredPath(project, file);
		
		final List<String> names = storedPath == null ? new ArrayList<>() : getContainingSetNames(project, storedPath);
		
		final String suffixHtml = HtmlChunk.text(TabSetService.membershipTooltipSuffix(names)).toString();
		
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
