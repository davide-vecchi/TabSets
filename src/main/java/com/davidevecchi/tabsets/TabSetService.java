package com.davidevecchi.tabsets;

import com.intellij.notification.NotificationGroupManager;
import com.intellij.notification.NotificationType;
import com.intellij.openapi.actionSystem.CommonDataKeys;
import com.intellij.openapi.actionSystem.DataContext;
import com.intellij.openapi.application.ApplicationManager;
import com.intellij.openapi.application.ReadAction;
import com.intellij.openapi.editor.Document;
import com.intellij.openapi.fileEditor.FileDocumentManager;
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
import com.intellij.openapi.vfs.LocalFileSystem;
import com.intellij.openapi.vfs.VirtualFile;
import com.intellij.ui.tabs.TabInfo;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Captures the open files and restores saved tab sets; the path-conversion helpers are independent of the platform.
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
	 * Returns the saved tab set to remove the given files from: the first saved tab set, in insertion order, that
	 * contains at least one of the files, or {@code null} when none does.
	 *
	 * @param project the project owning the state.<br>
	 *
	 * @param files the files the action targets.
	 *
	 * @return the tab set containing any of the files, or {@code null}.
	 */
	public static TabSet findTabSetForRemoval(Project project, List<VirtualFile> files) {
	
		final TabSetsState state = TabSetsState.getInstance(project);
		
		final CaptureResult capture = captureFiles(project, files);
		
		final TabSet result = state.findTabSetContainingAny(capture.filePaths);
		
		return result;
	}
	
	/**
	 * Adds the given files to the tab set, notifies the user and returns the target files that were actually added.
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
		
		final List<VirtualFile> result = new ArrayList<>();
		
		final String basePath = getBasePath(project);
		
		for (VirtualFile file : files) {
		
			if (isStorable(file) && addedPaths.contains(toStoredPath(basePath, file.getPath())) && ! result.contains(file)) {
			
				result.add(file);
			}
		}
		final String message;
		
		if (addedCount > 0) {
		
			final String addedText = addedCount == 1 ? "'" + tabName(addedPaths.get(0)) + "'" : addedCount + " tabs";
			
			message = "Added " + addedText + " to tab set '" + tabSet.name + "'" + skippedSuffix(capture.skippedFiles) + ".";
		}
		else if (capture.filePaths.isEmpty()) {
		
			message = "No storable tabs selected" + skippedSuffix(capture.skippedFiles) + ".";
		}
		else {
		
			message = "All selected tabs are already in tab set '" + tabSet.name + "'.";
		}
		notify(project, message, NotificationType.INFORMATION);
		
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
	 * removed.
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
				
				final FileEditorOpenRequest backgroundRequest = FileEditorOpenRequest.defaults().withSelectAsCurrent(false).withRequestFocus(false).withUsePreviewTab(false);
				
				final FileEditorOpenRequest selectedRequest = FileEditorOpenRequest.defaults().withSelectAsCurrent(true).withRequestFocus(true).withUsePreviewTab(false);
				
				VirtualFile selectedFile = null;
				
				for (VirtualFile file : resolvedFiles) {
				
					if (file.isValid()) {
					
						manager.requestOpenFile(file, backgroundRequest);
						
						if (selectedFile == null && resolvedSelectedPath != null && resolvedSelectedPath.equalsIgnoreCase(file.getPath())) {
						
							selectedFile = file;
						}
					}
				}
				if (selectedFile != null) {
				
					manager.requestOpenFile(selectedFile, selectedRequest);
				}
				final String message;
				
				if (skippedFiles > 0) {
				
					final String skippedText = skippedFiles == 1 ? " missing or non-local file" : " missing or non-local files";
					
					message = "Opened tab set '" + tabSetName + "' (" + fileCountText(resolvedFiles.size()) + "); skipped " + skippedFiles + skippedText + ".";
				}
				else {
				
					message = "Opened tab set '" + tabSetName + "' (" + fileCountText(resolvedFiles.size()) + ").";
				}
				notify(project, message, NotificationType.INFORMATION);
			}
		}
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
