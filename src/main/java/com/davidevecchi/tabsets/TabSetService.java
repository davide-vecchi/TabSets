package com.davidevecchi.tabsets;

import com.intellij.ide.ui.UISettings;
import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
import com.intellij.openapi.fileEditor.FileEditorComposite;
import com.intellij.openapi.fileEditor.FileEditorManager;
import com.intellij.openapi.fileEditor.FileEditorOpenRequest;
import com.intellij.openapi.fileEditor.ex.FileEditorManagerEx;
import com.intellij.openapi.fileEditor.impl.EditorWindow;
import com.intellij.openapi.progress.ProgressIndicator;
import com.intellij.openapi.progress.ProgressManager;
import com.intellij.openapi.progress.Task;
import com.intellij.openapi.project.Project;
import com.intellij.openapi.project.ProjectUtil;
import com.intellij.openapi.ui.Messages;
import com.intellij.openapi.util.text.HtmlChunk;
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.tabs.TabInfo;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Captures the open files, restores saved tab sets and refreshes the editor tab tooltips listing the containing sets;
 * tab set membership is many-to-many, so add and remove operations affect only the chosen tab set.
 */
public final class TabSetService {

	/**
	 * Nests the result of capturing the currently open editors.
	 */
	public static final class CaptureResult {
	
		/**
		 * Ordered stored paths of the capturable open files.
		 */
		public final List<String> filePaths;
		
		/**
		 * Stored path of the selected file, or {@code null} when no capturable file was selected.
		 */
		public final String selectedFilePath;
		
		/**
		 * Number of open files that could not be stored (non-local or invalid files).
		 */
		public final int skippedFiles;
		
		/**
		 * Creates the capture result.
		 *
		 * @param filePaths {@link #filePaths}.<br>
		 *
		 * @param selectedFilePath {@link #selectedFilePath}.<br>
		 *
		 * @param skippedFiles {@link #skippedFiles}.
		 */
		public CaptureResult(List<String> filePaths, String selectedFilePath, int skippedFiles) {
		
			this.filePaths = new ArrayList<>(filePaths);
			
			this.selectedFilePath = selectedFilePath;
			
			this.skippedFiles = skippedFiles;
		}
		
	}
	
	/**
	 * Private constructor: the class is a static utility.
	 */
	private TabSetService() {
	
	}
	
	/**
	 * Captures the currently open files of the project as stored paths.
	 *
	 * @param project the project whose open editors are captured.
	 *
	 * @return the captured file paths, selected file path and skipped file count.
	 */
	public static CaptureResult capture(Project project) {
	
		final FileEditorManager manager = FileEditorManager.getInstance(project);
		
		final String basePath = getBasePath(project);
		
		final List<String> filePaths = new ArrayList<>();
		
		int skippedFiles = 0;
		
		for (VirtualFile file : manager.getOpenFiles()) {
		
			if (isStorable(file)) {
			
				filePaths.add(toStoredPath(basePath, file.getPath()));
			}
			else {
			
				skippedFiles++;
			}
		}
		String selectedFilePath = null;
		
		final VirtualFile[] selectedFiles = manager.getSelectedFiles();
		
		if (selectedFiles.length > 0 && isStorable(selectedFiles[0])) {
		
			selectedFilePath = toStoredPath(basePath, selectedFiles[0].getPath());
		}
		final CaptureResult result = new CaptureResult(filePaths, selectedFilePath, skippedFiles);
		
		return result;
	}
	
	/**
	 * Captures the given files as stored paths, independent of the currently open editors.
	 *
	 * @param project the project whose base dir is used for relative paths.<br>
	 *
	 * @param files the files to capture.
	 *
	 * @return the captured file paths and skipped file count.
	 */
	public static CaptureResult captureFiles(Project project, List<VirtualFile> files) {
	
		final String basePath = getBasePath(project);
		
		final List<String> filePaths = new ArrayList<>();
		
		int skippedFiles = 0;
		
		for (VirtualFile file : files) {
		
			if (isStorable(file)) {
			
				filePaths.add(toStoredPath(basePath, file.getPath()));
			}
			else {
			
				skippedFiles++;
			}
		}
		final CaptureResult result = new CaptureResult(filePaths, null, skippedFiles);
		
		return result;
	}
	
	/**
	 * Returns the files targeted by an editor tab context menu action: the files of a multi-file selection when
	 * present, otherwise the right-clicked tab, otherwise the selected editors.
	 *
	 * @param project the project in which the action runs.<br>
	 *
	 * @param dataContext the action data context.
	 *
	 * @return the targeted files, possibly empty.
	 */
	public static List<VirtualFile> getContextFiles(Project project, DataContext dataContext) {
	
		final List<VirtualFile> result = new ArrayList<>();
		
		final VirtualFile[] selectedFiles = CommonDataKeys.VIRTUAL_FILE_ARRAY.getData(dataContext);
		
		if (selectedFiles != null && selectedFiles.length > 0) {
		
			for (VirtualFile file : selectedFiles) {
			
				result.add(file);
			}
		}
		else {
		
			final EditorWindow window = EditorWindow.DATA_KEY.getData(dataContext);
			
			VirtualFile contextFile = CommonDataKeys.VIRTUAL_FILE.getData(dataContext);
			
			if (window != null) {
			
				final TabInfo targetInfo = window.getTabbedPane().getTabs().getTargetInfo();
				
				if (targetInfo != null && targetInfo.getObject() instanceof VirtualFile) {
				
					contextFile = (VirtualFile) targetInfo.getObject();
				}
			}
			if (contextFile != null) {
			
				result.add(contextFile);
			}
			else {
			
				for (VirtualFile file : FileEditorManager.getInstance(project).getSelectedFiles()) {
				
					result.add(file);
				}
			}
		}
		return result;
	}
	
	/**
	 * Returns the single active file of the project, used as the target by the Tools menu dialog entries.
	 *
	 * @param project the project whose active file is returned.
	 *
	 * @return a list with the active file, or an empty list when no file is active.
	 */
	public static List<VirtualFile> getActiveFiles(Project project) {
	
		final List<VirtualFile> result = new ArrayList<>();
		
		final VirtualFile[] selectedFiles = FileEditorManager.getInstance(project).getSelectedFiles();
		
		if (selectedFiles.length > 0) {
		
			result.add(selectedFiles[0]);
		}
		return result;
	}
	
	/**
	 * Returns all currently open files of the project, including non-local files.
	 *
	 * @param project the project whose open files are returned.
	 *
	 * @return a list with the open files.
	 */
	public static List<VirtualFile> getOpenFiles(Project project) {
	
		final List<VirtualFile> result = new ArrayList<>();
		
		for (VirtualFile file : FileEditorManager.getInstance(project).getOpenFiles()) {
		
			result.add(file);
		}
		return result;
	}
	
	/**
	 * Returns the stored path of a storable local file, relative to the project base dir when inside the project.
	 *
	 * @param project the project whose base dir is used for relative paths.<br>
	 *
	 * @param file the file to convert, may be {@code null}.
	 *
	 * @return the stored path, or {@code null} when the file is not a valid non-directory local file.
	 */
	public static String getStoredPath(Project project, VirtualFile file) {
	
		final String result;
		
		if (isStorable(file)) {
		
			result = toStoredPath(getBasePath(project), file.getPath());
		}
		else {
		
			result = null;
		}
		return result;
	}
	
	/**
	 * Returns every saved tab set, in insertion order, that contains at least one of the given files. Membership is
	 * many-to-many, so a file present in several tab sets yields each containing set.
	 *
	 * @param project the project owning the state.<br>
	 *
	 * @param files the files the action targets.
	 *
	 * @return a new list with every tab set containing any of the files, in insertion order; empty when none does.
	 */
	public static List<TabSet> findContainingTabSets(Project project, List<VirtualFile> files) {
	
		final TabSetsState state = TabSetsState.getInstance(project);
		
		final CaptureResult capture = captureFiles(project, files);
		
		final List<TabSet> result = state.findTabSetsContainingAny(capture.filePaths);
		
		return result;
	}
	
	/**
	 * Refreshes the editor tab caption and tooltip of every open file so the membership display (tooltip suffix and/or
	 * caption format, as chosen in the TabSets settings) reflects the current tab sets and membership display setting.
	 *
	 * @param project the project whose open files are refreshed.
	 */
	public static void refreshTabTooltips(Project project) {
	
		final FileEditorManagerEx manager = FileEditorManagerEx.getInstanceEx(project);
		
		for (EditorWindow window : manager.getWindows()) {
		
			for (TabInfo tab : window.getTabbedPane().getTabs().getTabs()) {
			
				final Object tabObject = tab.getObject();
				
				if (tabObject instanceof VirtualFile) {
				
					final VirtualFile file = (VirtualFile) tabObject;
					
					final HtmlChunk currentTooltip = tab.getTooltipHtmlText();
					
					if (currentTooltip != null) {
					
						tab.setTooltipText(TabSetTabTooltipProvider.refreshTooltip(project, file, currentTooltip));
					}
					manager.updateFileName(file);
				}
			}
		}
	}
	
	/**
	 * Adds the given files to the tab set, notifies the user and returns the target files that were actually added.
	 * Membership is many-to-many: the files are added only to this tab set and are never moved or removed from other
	 * tab sets; when an added file already belongs to other sets, the notification lists those sets.
	 *
	 * @param project the project owning the state.<br>
	 *
	 * @param tabSet the tab set to add the files to.<br>
	 *
	 * @param files the files to add.
	 *
	 * @return the target files whose stored paths were added to the tab set.
	 */
	public static List<VirtualFile> addTabsToSet(Project project, TabSet tabSet, List<VirtualFile> files) {
	
		final TabSetsState state = TabSetsState.getInstance(project);
		
		final CaptureResult capture = captureFiles(project, files);
		
		final List<String> addedPaths = state.addFilePaths(tabSet, capture.filePaths);
		
		final int addedCount = addedPaths.size();
		
		final List<VirtualFile> result = getAddedFiles(project, files, addedPaths);
		
		refreshTabTooltips(project);
		
		final String message;
		
		if (addedCount > 0) {
		
			final String addedText = addedCount == 1 ? "'" + tabName(addedPaths.get(0)) + "'" : addedCount + " tabs";
			
			final List<String> otherSetNames = findOtherSetNames(state, tabSet, addedPaths);
			
			message = "Added " + addedText + " to tab set '" + tabSet.name + "'" + otherMembershipsSuffix(otherSetNames) + skippedSuffix(capture.skippedFiles) + ".";
		}
		else if (capture.filePaths.isEmpty()) {
		
			message = "No storable tabs selected" + skippedSuffix(capture.skippedFiles) + ".";
		}
		else {
		
			final List<String> otherSetNames = findOtherSetNames(state, tabSet, capture.filePaths);
			
			message = "All selected tabs are already in tab set '" + tabSet.name + "'" + otherMembershipsSuffix(otherSetNames) + ".";
		}
		notify(project, message, NotificationType.INFORMATION);
		
		return result;
	}
	
	/**
	 * Adds all given open tabs to the tab set for the Add All Open Tabs to Set entry and notifies the user with the
	 * added, already-present and skipped counts. Membership is many-to-many: tabs already belonging to other sets gain
	 * the target set membership, tabs already in the target set stay unchanged and mixed source sets are not a
	 * conflict.
	 *
	 * @param project the project owning the state.<br>
	 *
	 * @param tabSet the tab set to add the tabs to.<br>
	 *
	 * @param files the open tabs to add.
	 *
	 * @return the target files whose stored paths were actually added to the tab set.
	 */
	public static List<VirtualFile> addAllOpenTabsToSet(Project project, TabSet tabSet, List<VirtualFile> files) {
	
		final TabSetsState state = TabSetsState.getInstance(project);
		
		final CaptureResult capture = captureFiles(project, files);
		
		final List<String> addedPaths = state.addFilePaths(tabSet, capture.filePaths);
		
		final int addedCount = addedPaths.size();
		
		final int alreadyPresentCount = capture.filePaths.size() - addedCount;
		
		final List<VirtualFile> result = getAddedFiles(project, files, addedPaths);
		
		refreshTabTooltips(project);
		
		final String message = addAllOpenTabsMessage(tabSet.name, addedCount, alreadyPresentCount, capture.skippedFiles);
		
		notify(project, message, NotificationType.INFORMATION);
		
		return result;
	}
	
	/**
	 * Returns the target files whose stored paths were actually added, in input order without duplicates.
	 *
	 * @param project the project whose base dir is used for relative paths.<br>
	 *
	 * @param files the target files in input order.<br>
	 *
	 * @param addedPaths the stored paths actually added.
	 *
	 * @return the target files that were added.
	 */
	private static List<VirtualFile> getAddedFiles(Project project, List<VirtualFile> files, List<String> addedPaths) {
	
		final List<VirtualFile> result = new ArrayList<>();
		
		final String basePath = getBasePath(project);
		
		for (VirtualFile file : files) {
		
			if (isStorable(file) && addedPaths.contains(toStoredPath(basePath, file.getPath())) && ! result.contains(file)) {
			
				result.add(file);
			}
		}
		return result;
	}
	
	/**
	 * Returns the display names of the tab sets other than the target set that contain any of the given stored paths,
	 * in insertion order.
	 *
	 * @param state the project state owning the tab sets.<br>
	 *
	 * @param target the target tab set to exclude.<br>
	 *
	 * @param storedPaths the stored paths to look for.
	 *
	 * @return the display names of the other containing tab sets.
	 */
	private static List<String> findOtherSetNames(TabSetsState state, TabSet target, List<String> storedPaths) {
	
		final List<String> result = new ArrayList<>();
		
		for (TabSet candidate : state.getTabSets()) {
		
			if (candidate != null && candidate != target && state.containsAnyPath(candidate, storedPaths)) {
			
				result.add(candidate.name);
			}
		}
		return result;
	}
	
	/**
	 * Returns the given files that can be stored in a tab set, in input order.
	 *
	 * @param files the files to filter.
	 *
	 * @return the storable files.
	 */
	public static List<VirtualFile> getStorableFiles(List<VirtualFile> files) {
	
		final List<VirtualFile> result = new ArrayList<>();
		
		for (VirtualFile file : files) {
		
			if (isStorable(file)) {
			
				result.add(file);
			}
		}
		return result;
	}
	
	/**
	 * Returns the currently open local files whose stored path belongs to the given tab set, matching case-insensitively;
	 * files open in split editor windows are included.
	 *
	 * @param project the project whose open files are checked.<br>
	 *
	 * @param tabSet the tab set whose stored paths are matched, may be {@code null}.
	 *
	 * @return the matching open files, empty when none matches.
	 */
	public static List<VirtualFile> getOpenFilesInTabSet(Project project, TabSet tabSet) {
	
		final List<VirtualFile> result = new ArrayList<>();
		
		if (tabSet != null && tabSet.filePaths != null) {
		
			final String basePath = getBasePath(project);
			
			for (VirtualFile file : getOpenFiles(project)) {
			
				if (isStorable(file) && matchesStoredPath(tabSet.filePaths, toStoredPath(basePath, file.getPath()))) {
				
					result.add(file);
				}
			}
		}
		return result;
	}
	
	/**
	 * Returns whether a list of stored paths contains a path equal to the given one ignoring case.
	 *
	 * @param storedPaths the stored paths to search, may be {@code null}.<br>
	 *
	 * @param storedPath the stored path to look for, may be {@code null}.
	 *
	 * @return {@code true} when a matching stored path is found.
	 */
	public static boolean matchesStoredPath(List<String> storedPaths, String storedPath) {
	
		final boolean result = storedPaths != null && storedPath != null && containsPathIgnoreCase(storedPaths, storedPath);
		
		return result;
	}
	
	/**
	 * Closes the editor tabs of the given files using the platform close checks, preserving the IDE's normal
	 * unsaved-changes handling.
	 *
	 * @param project the project owning the editors.<br>
	 *
	 * @param files the files whose editor tabs are closed.
	 */
	public static void closeEditorFiles(Project project, List<VirtualFile> files) {
	
		final FileEditorManagerEx manager = FileEditorManagerEx.getInstanceEx(project);
		
		for (VirtualFile file : files) {
		
			for (EditorWindow window : manager.getWindows()) {
			
				if (window.getComposite(file) != null) {
				
					manager.closeFileWithChecks(file, window);
				}
			}
		}
	}
	
	/**
	 * Removes the given files from the tab set, notifies the user and returns the target files that were actually
	 * removed. Membership is many-to-many: only this tab set is affected and the memberships of the same files in
	 * other tab sets are left intact.
	 *
	 * @param project the project owning the state.<br>
	 *
	 * @param tabSet the tab set to remove the files from.<br>
	 *
	 * @param files the files to remove.
	 *
	 * @return the target files whose stored paths were removed from the tab set.
	 */
	public static List<VirtualFile> removeTabsFromSet(Project project, TabSet tabSet, List<VirtualFile> files) {
	
		final TabSetsState state = TabSetsState.getInstance(project);
		
		final CaptureResult capture = captureFiles(project, files);
		
		final List<String> removedPaths = state.removeFilePaths(tabSet, capture.filePaths);
		
		final int removedCount = removedPaths.size();
		
		final List<VirtualFile> result = new ArrayList<>();
		
		final String basePath = getBasePath(project);
		
		for (VirtualFile file : files) {
		
			final boolean removed = isStorable(file) && containsPathIgnoreCase(removedPaths, toStoredPath(basePath, file.getPath()));
			
			if (removed && ! result.contains(file)) {
			
				result.add(file);
			}
		}
		refreshTabTooltips(project);
		
		final String message;
		
		if (removedCount > 0) {
		
			final String removedText = removedCount == 1 ? "'" + tabName(removedPaths.get(0)) + "'" : removedCount + " tabs";
			
			message = "Removed " + removedText + " from tab set '" + tabSet.name + "'" + skippedSuffix(capture.skippedFiles) + ".";
		}
		else if (capture.filePaths.isEmpty()) {
		
			message = "No storable tabs selected" + skippedSuffix(capture.skippedFiles) + ".";
		}
		else {
		
			message = "None of the selected tabs are in tab set '" + tabSet.name + "'.";
		}
		notify(project, message, NotificationType.INFORMATION);
		
		return result;
	}
	
	/**
	 * Returns whether a list of stored paths contains a path equal ignoring case.
	 *
	 * @param paths the stored paths to search, never {@code null}.<br>
	 *
	 * @param path the stored path to look for.
	 *
	 * @return {@code true} when a matching path is found.
	 */
	private static boolean containsPathIgnoreCase(List<String> paths, String path) {
	
		boolean result = false;
		
		for (String candidate : paths) {
		
			if (candidate != null && candidate.equalsIgnoreCase(path)) {
			
				result = true;
				
				break;
			}
		}
		return result;
	}
	
	/**
	 * Returns a notification suffix reporting skipped non-local files.
	 *
	 * @param skippedFiles the number of skipped files.
	 *
	 * @return the suffix, or an empty string when no file was skipped.
	 */
	public static String skippedSuffix(int skippedFiles) {
	
		final String result = skippedFiles > 0 ? "; skipped " + skippedFiles + (skippedFiles == 1 ? " non-local file" : " non-local files") : "";
		
		return result;
	}
	
	/**
	 * Returns the display text for a number of files, singular or plural.
	 *
	 * @param files the number of files.
	 *
	 * @return the display text, e.g. {@code "1 file"} or {@code "3 files"}.
	 */
	public static String fileCountText(int files) {
	
		final String result = files + (files == 1 ? " file" : " files");
		
		return result;
	}
	
	/**
	 * Returns the display text for a number of tabs, singular or plural.
	 *
	 * @param tabs the number of tabs.
	 *
	 * @return the display text, e.g. {@code "1 tab"} or {@code "3 tabs"}.
	 */
	public static String tabCountText(int tabs) {
	
		final String result = tabs + (tabs == 1 ? " tab" : " tabs");
		
		return result;
	}
	
	/**
	 * Returns the tooltip suffix listing every tab set containing the file, in insertion order.
	 *
	 * @param tabSetNames the display names of the containing tab sets.
	 *
	 * @return {@code " [Sets: A, B]"}, or an empty string when the list is empty.
	 */
	public static String membershipTooltipSuffix(List<String> tabSetNames) {
	
		final String result;
		
		if (tabSetNames == null || tabSetNames.isEmpty()) {
		
			result = "";
		}
		else {
		
			result = " [Sets: " + String.join(", ", tabSetNames) + "]";
		}
		return result;
	}
	
	/**
	 * Returns the notification suffix listing the other tab sets containing the tab, singular or plural.
	 *
	 * @param otherSetNames the display names of the other containing tab sets.
	 *
	 * @return {@code " (also in tab set 'A')"} or {@code " (also in tab sets 'A', 'B')"}, or an empty string when the
	 *         list is empty.
	 */
	public static String otherMembershipsSuffix(List<String> otherSetNames) {
	
		final String result;
		
		if (otherSetNames == null || otherSetNames.isEmpty()) {
		
			result = "";
		}
		else {
		
			final List<String> quotedNames = new ArrayList<>();
			
			for (String name : otherSetNames) {
			
				quotedNames.add("'" + name + "'");
			}
			final String prefix = otherSetNames.size() == 1 ? " (also in tab set " : " (also in tab sets ";
			
			result = prefix + String.join(", ", quotedNames) + ")";
		}
		return result;
	}
	
	/**
	 * Returns the notification of the Add All Open Tabs to Set entry when adding to an existing set, reporting the
	 * added, already-present and skipped counts.
	 *
	 * @param tabSetName the display name of the target tab set.<br>
	 *
	 * @param added the number of tabs actually added.<br>
	 *
	 * @param alreadyPresent the number of storable open tabs already present in the target set.<br>
	 *
	 * @param skippedFiles the number of non-local files that were skipped.
	 *
	 * @return the notification message.
	 */
	public static String addAllOpenTabsMessage(String tabSetName, int added, int alreadyPresent, int skippedFiles) {
	
		final String result = "Added " + tabCountText(added) + " to tab set '" + tabSetName + "'; " + alreadyPresent + " already present" + skippedSuffix(skippedFiles) + ".";
		
		return result;
	}
	
	/**
	 * Returns the display name of a stored file: its last path segment.
	 *
	 * @param storedPath the stored path of the file.
	 *
	 * @return the file name shown in the editor tab.
	 */
	public static String tabName(String storedPath) {
	
		final String normalizedPath = storedPath.replace('\\', '/');
		
		final String result = normalizedPath.substring(normalizedPath.lastIndexOf('/') + 1);
		
		return result;
	}
	
	/**
	 * Opens a saved tab set: resolves its files in a background task and then opens them on the EDT.
	 *
	 * @param project the project in which the tab set is opened.<br>
	 *
	 * @param tabSet the tab set to open.<br>
	 *
	 * @param closeEditorsOnLoad {@code true} to close the open editors first (replacing mode), {@code false} to keep
	 *                            them (additive mode).
	 */
	public static void load(Project project, TabSet tabSet, boolean closeEditorsOnLoad) {
	
		final String basePath = getBasePath(project);
		
		final List<String> storedPaths = new ArrayList<>(tabSet.filePaths);
		
		final String selectedStoredPath = tabSet.selectedFilePath;
		
		final String tabSetName = tabSet.name;
		
		final Task.Backgroundable task = new Task.Backgroundable(project, "Opening Tab Set '" + tabSetName + "'", true) {
		
			@Override
			public void run(@NotNull ProgressIndicator indicator) {
			
				final List<VirtualFile> resolvedFiles = resolveFiles(basePath, storedPaths, indicator);
				
				final boolean canceled = indicator.isCanceled();
				
				final int skippedFiles = storedPaths.size() - resolvedFiles.size();
				
				final Runnable openRunnable = () -> openResolvedFiles(project, tabSetName, resolvedFiles, basePath, selectedStoredPath, skippedFiles, closeEditorsOnLoad, canceled);
				
				ApplicationManager.getApplication().invokeLater(openRunnable);
			}
			
		};
		
		ProgressManager.getInstance().run(task);
	}
	
	/**
	 * Converts an absolute path to the path stored in a tab set: relative to the base dir when the path is inside it,
	 * system-independent absolute path otherwise.
	 *
	 * @param basePath the project base dir path, may be {@code null}.<br>
	 *
	 * @param absolutePath the absolute path to convert.
	 *
	 * @return the path to store.
	 */
	public static String toStoredPath(String basePath, String absolutePath) {
	
		final String normalizedPath = absolutePath.replace('\\', '/');
		
		final String result;
		
		if (basePath == null || basePath.isEmpty()) {
		
			result = normalizedPath;
		}
		else {
		
			final String normalizedBase = basePath.replace('\\', '/');
			
			final String baseWithSlash = normalizedBase.endsWith("/") ? normalizedBase : normalizedBase + "/";
			
			if (normalizedPath.toLowerCase(Locale.ROOT).startsWith(baseWithSlash.toLowerCase(Locale.ROOT))) {
			
				result = normalizedPath.substring(baseWithSlash.length());
			}
			else {
			
				result = normalizedPath;
			}
		}
		return result;
	}
	
	/**
	 * Converts a stored path back to an absolute path: relative stored paths are resolved against the base dir.
	 *
	 * @param basePath the project base dir path, may be {@code null}.<br>
	 *
	 * @param storedPath the stored path to resolve.
	 *
	 * @return the absolute path, or {@code null} when {@code storedPath} is {@code null}.
	 */
	public static String resolveStoredPath(String basePath, String storedPath) {
	
		final String result;
		
		if (storedPath == null) {
		
			result = null;
		}
		else if (basePath == null || basePath.isEmpty() || new File(storedPath).isAbsolute()) {
		
			result = storedPath.replace('\\', '/');
		}
		else {
		
			final String normalizedBase = basePath.replace('\\', '/');
			
			final String baseWithoutSlash = normalizedBase.endsWith("/") ? normalizedBase.substring(0, normalizedBase.length() - 1) : normalizedBase;
			
			result = baseWithoutSlash + "/" + storedPath;
		}
		return result;
	}
	
	/**
	 * Returns whether a stored path resolves to an existing regular file in the project.
	 *
	 * @param project the project whose base dir resolves relative stored paths.<br>
	 *
	 * @param storedPath the stored path to check, may be {@code null}.
	 *
	 * @return {@code true} when the resolved path is an existing regular file.
	 */
	public static boolean storedFileExists(Project project, String storedPath) {
	
		final boolean result = storedFileExists(getBasePath(project), storedPath);
		
		return result;
	}
	
	/**
	 * Returns whether a stored path resolves to an existing regular file relative to the given base dir.
	 *
	 * @param basePath the project base dir path, may be {@code null}.<br>
	 *
	 * @param storedPath the stored path to check, may be {@code null}.
	 *
	 * @return {@code true} when the resolved path is an existing regular file.
	 */
	public static boolean storedFileExists(String basePath, String storedPath) {
	
		final boolean result;
		
		if (storedPath == null) {
		
			result = false;
		}
		else {
		
			final String absolutePath = resolveStoredPath(basePath, storedPath);
			
			result = absolutePath != null && new File(absolutePath).isFile();
		}
		return result;
	}
	
	/**
	 * Returns the stored paths of the project tab set whose files no longer exist, in stored order.
	 *
	 * @param project the project whose base dir resolves relative stored paths.<br>
	 *
	 * @param storedPaths the stored paths to check, may be {@code null}.
	 *
	 * @return the missing stored paths, empty when all files exist.
	 */
	public static List<String> getMissingStoredPaths(Project project, List<String> storedPaths) {
	
		final List<String> result = getMissingStoredPaths(getBasePath(project), storedPaths);
		
		return result;
	}
	
	/**
	 * Returns the stored paths that do not resolve to existing regular files relative to the given base dir, in input
	 * order.
	 *
	 * @param basePath the project base dir path, may be {@code null}.<br>
	 *
	 * @param storedPaths the stored paths to check, may be {@code null}.
	 *
	 * @return the missing stored paths, empty when all files exist.
	 */
	public static List<String> getMissingStoredPaths(String basePath, List<String> storedPaths) {
	
		final List<String> result = new ArrayList<>();
		
		if (storedPaths != null) {
		
			for (String storedPath : storedPaths) {
			
				if (storedPath != null && ! storedFileExists(basePath, storedPath)) {
				
					result.add(storedPath);
				}
			}
		}
		return result;
	}
	
	/**
	 * Shows a TabSets notification in the IDE.
	 *
	 * @param project the project owning the notification, may be {@code null}.<br>
	 *
	 * @param message the notification content.<br>
	 *
	 * @param type the notification type.
	 */
	public static void notify(Project project, String message, NotificationType type) {
	
		NotificationGroupManager.getInstance().getNotificationGroup("TabSets").createNotification("TabSets", message, type).notify(project);
	}
	
	/**
	 * Returns the base dir path of the project.
	 *
	 * @param project the project.
	 *
	 * @return the VFS path of the project base dir, or {@code null} when it cannot be determined.
	 */
	private static String getBasePath(Project project) {
	
		final VirtualFile baseDir = ProjectUtil.guessProjectDir(project);
		
		final String result = baseDir == null ? null : baseDir.getPath();
		
		return result;
	}
	
	/**
	 * Returns whether an open file can be stored and later restored by path.
	 *
	 * @param file the file to check, may be {@code null}.
	 *
	 * @return {@code true} when the file is a valid non-directory local file.
	 */
	private static boolean isStorable(VirtualFile file) {
	
		final boolean result = file != null && file.isValid() && ! file.isDirectory() && file.isInLocalFileSystem();
		
		return result;
	}
	
	/**
	 * Resolves the stored paths to existing valid local files on a background thread.
	 *
	 * @param basePath the project base dir path, may be {@code null}.<br>
	 *
	 * @param storedPaths the stored paths to resolve.<br>
	 *
	 * @param indicator the progress indicator used to detect cancellation.
	 *
	 * @return the resolved valid files in the same order as {@code storedPaths}, missing files omitted.
	 */
	private static List<VirtualFile> resolveFiles(String basePath, List<String> storedPaths, ProgressIndicator indicator) {
	
		final List<VirtualFile> result = new ArrayList<>();
		
		final LocalFileSystem localFileSystem = LocalFileSystem.getInstance();
		
		for (String storedPath : storedPaths) {
		
			if (indicator.isCanceled()) {
			
				break;
			}
			final String absolutePath = resolveStoredPath(basePath, storedPath);
			
			final VirtualFile file = ReadAction.computeBlocking(() -> localFileSystem.findFileByPath(absolutePath));
			
			if (file != null && file.isValid() && ! file.isDirectory()) {
			
				result.add(file);
			}
		}
		return result;
	}
	
	/**
	 * Opens the resolved files on the EDT, optionally closing the open editors first, and notifies the user.
	 *
	 * @param project the project in which the files are opened.<br>
	 *
	 * @param tabSetName the tab set display name.<br>
	 *
	 * @param resolvedFiles the valid files to open, in stored order.<br>
	 *
	 * @param basePath the project base dir path, may be {@code null}.<br>
	 *
	 * @param selectedStoredPath the stored path of the file to select, may be {@code null}.<br>
	 *
	 * @param skippedFiles the number of stored paths that could not be resolved.<br>
	 *
	 * @param closeEditorsOnLoad {@code true} to close the open editors first (replacing mode).<br>
	 *
	 * @param canceled whether the background task was canceled.
	 */
	private static void openResolvedFiles(Project project, String tabSetName, List<VirtualFile> resolvedFiles, String basePath, String selectedStoredPath, int skippedFiles, boolean closeEditorsOnLoad, boolean canceled) {
	
		if (canceled) {
		
			notify(project, "Opening tab set '" + tabSetName + "' was canceled.", NotificationType.WARNING);
		}
		else if (project.isDisposed()) {
		
			// The project was closed while the files were being resolved.
		}
		else {
		
			final FileEditorManager manager = FileEditorManager.getInstance(project);
			
			final boolean hasResolvedFiles = ! resolvedFiles.isEmpty();
			
			boolean proceed = true;
			
			if (closeEditorsOnLoad && hasResolvedFiles && hasUnsavedOpenFiles(manager)) {
			
				proceed = confirmCloseUnsavedFiles(project);
			}
			if (! proceed) {
			
				notify(project, "Opening tab set '" + tabSetName + "' was canceled because of unsaved changes.", NotificationType.WARNING);
			}
			else {
			
				if (closeEditorsOnLoad && hasResolvedFiles) {
				
					final VirtualFile[] openFiles = manager.getOpenFiles();
					
					for (VirtualFile openFile : openFiles) {
					
						manager.closeFile(openFile);
					}
				}
				final String resolvedSelectedPath = resolveStoredPath(basePath, selectedStoredPath);
				
				final List<VirtualFile> validFiles = new ArrayList<>();
				
				VirtualFile selectedFile = null;
				
				for (VirtualFile file : resolvedFiles) {
				
					if (file.isValid()) {
					
						validFiles.add(file);
						
						if (selectedFile == null && resolvedSelectedPath != null && resolvedSelectedPath.equalsIgnoreCase(file.getPath())) {
						
							selectedFile = file;
						}
					}
				}
				final VirtualFile restoredSelectedFile = selectedFile;
				
				final int fileCount = resolvedFiles.size();
				
				openFilesSequentially(project, validFiles, 0, restoredSelectedFile, tabSetName, fileCount, skippedFiles);
			}
		}
	}
	
	/**
	 * Opens the restored files one at a time in stored order, awaiting each open request before the next one so the
	 * platform inserts the tabs in that order regardless of asynchronous editor loading; when the IDE does not append
	 * new tabs at the end, selects the last editor tab before each open so the next tab is appended in order; then
	 * selects the stored selected file and notifies the user.
	 *
	 * @param project the project in which the files are opened.<br>
	 *
	 * @param files the valid resolved files to open, in stored order.<br>
	 *
	 * @param index the index of the next file to open.<br>
	 *
	 * @param selectedFile the stored selected file to select after opening, may be {@code null}.<br>
	 *
	 * @param tabSetName the tab set display name used by the notification.<br>
	 *
	 * @param fileCount the number of resolved files reported by the notification.<br>
	 *
	 * @param skippedFiles the number of stored paths that could not be resolved.
	 */
	private static void openFilesSequentially(Project project, List<VirtualFile> files, int index, VirtualFile selectedFile, String tabSetName, int fileCount, int skippedFiles) {
	
		if (! project.isDisposed()) {
		
			if (index >= files.size()) {
			
				selectRestoredFileAndNotify(project, selectedFile, tabSetName, fileCount, skippedFiles);
			}
			else {
			
				if (! UISettings.getInstance().getOpenTabsAtTheEnd()) {
				
					selectLastEditorTab(project);
				}
				final FileEditorManager manager = FileEditorManager.getInstance(project);
				
				final FileEditorOpenRequest backgroundRequest = FileEditorOpenRequest.defaults().withSelectAsCurrent(false).withRequestFocus(false).withUsePreviewTab(false);
				
				final CompletableFuture<FileEditorComposite> future = manager.requestOpenFile(files.get(index), backgroundRequest);
				
				future.whenComplete((composite, error) -> scheduleNextRestoredFile(project, files, index + 1, selectedFile, tabSetName, fileCount, skippedFiles));
			}
		}
	}
	
	/**
	 * Schedules the opening of the next restored file on the EDT after the previous open request completed.
	 *
	 * @param project the project in which the files are opened.<br>
	 *
	 * @param files the valid resolved files to open, in stored order.<br>
	 *
	 * @param nextIndex the index of the next file to open.<br>
	 *
	 * @param selectedFile the stored selected file to select after opening, may be {@code null}.<br>
	 *
	 * @param tabSetName the tab set display name used by the notification.<br>
	 *
	 * @param fileCount the number of resolved files reported by the notification.<br>
	 *
	 * @param skippedFiles the number of stored paths that could not be resolved.
	 */
	private static void scheduleNextRestoredFile(Project project, List<VirtualFile> files, int nextIndex, VirtualFile selectedFile, String tabSetName, int fileCount, int skippedFiles) {
	
		ApplicationManager.getApplication().invokeLater(() -> openFilesSequentially(project, files, nextIndex, selectedFile, tabSetName, fileCount, skippedFiles));
	}
	
	/**
	 * Selects the last editor tab of the current editor window, so the next opened file is appended after it.
	 *
	 * @param project the project whose current editor window is used.
	 */
	private static void selectLastEditorTab(Project project) {
	
		final FileEditorManagerEx manager = FileEditorManagerEx.getInstanceEx(project);
		
		final EditorWindow window = manager.getCurrentWindow();
		
		if (window != null && window.getTabCount() > 0) {
		
			window.getTabbedPane().setSelectedIndex(window.getTabCount() - 1);
		}
	}
	
	/**
	 * Selects the stored selected file of the restored tab set and notifies the user that the tab set was opened.
	 *
	 * @param project the project in which the tab set was opened.<br>
	 *
	 * @param selectedFile the stored selected file to select, may be {@code null}.<br>
	 *
	 * @param tabSetName the tab set display name.<br>
	 *
	 * @param fileCount the number of resolved files.<br>
	 *
	 * @param skippedFiles the number of stored paths that could not be resolved.
	 */
	private static void selectRestoredFileAndNotify(Project project, VirtualFile selectedFile, String tabSetName, int fileCount, int skippedFiles) {
	
		if (selectedFile != null) {
		
			final FileEditorManager manager = FileEditorManager.getInstance(project);
			
			final FileEditorOpenRequest selectedRequest = FileEditorOpenRequest.defaults().withSelectAsCurrent(true).withRequestFocus(true).withUsePreviewTab(false);
			
			manager.requestOpenFile(selectedFile, selectedRequest);
		}
		final String message;
		
		if (skippedFiles > 0) {
		
			final String skippedText = skippedFiles == 1 ? " missing or non-local file" : " missing or non-local files";
			
			message = "Opened tab set '" + tabSetName + "' (" + fileCountText(fileCount) + "); skipped " + skippedFiles + skippedText + ".";
		}
		else {
		
			message = "Opened tab set '" + tabSetName + "' (" + fileCountText(fileCount) + ").";
		}
		notify(project, message, NotificationType.INFORMATION);
	}
	
	/**
	 * Returns whether any of the currently open local files has unsaved changes.
	 *
	 * @param manager the file editor manager of the project.
	 *
	 * @return {@code true} when at least one open file has unsaved changes.
	 */
	private static boolean hasUnsavedOpenFiles(FileEditorManager manager) {
	
		final FileDocumentManager documentManager = FileDocumentManager.getInstance();
		
		boolean result = false;
		
		for (VirtualFile openFile : manager.getOpenFiles()) {
		
			final Document document = documentManager.getDocument(openFile);
			
			if (document != null && documentManager.isDocumentUnsaved(document)) {
			
				result = true;
				
				break;
			}
		}
		return result;
	}
	
	/**
	 * Asks the user whether to save, discard or cancel when opening would close files with unsaved changes.
	 *
	 * @param project the project in which the confirmation dialog is shown.
	 *
	 * @return {@code true} to save or discard and continue, {@code false} to cancel the open.
	 */
	private static boolean confirmCloseUnsavedFiles(Project project) {
	
		final int choice = Messages.showYesNoCancelDialog(project, "Some open files have unsaved changes. Save them before opening the tab set?", "Unsaved Changes", "Save All", "Discard", "Cancel", Messages.getQuestionIcon());
		
		final boolean result;
		
		if (choice == Messages.YES) {
		
			FileDocumentManager.getInstance().saveAllDocuments();
			
			result = true;
		}
		else if (choice == Messages.NO) {
		
			result = true;
		}
		else {
		
			result = false;
		}
		return result;
	}
	
}
