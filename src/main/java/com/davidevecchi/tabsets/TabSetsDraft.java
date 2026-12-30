package com.davidevecchi.tabsets;

import java.util.ArrayList;
import java.util.List;

/**
 * Editable working copy of a project's tab sets and last-used tab set name, used by the Settings page so that changes
 * are only committed on Apply/OK; membership is many-to-many, so every operation affects the edited set or metadata
 * only and never other sets or files.
 */
public final class TabSetsDraft {

	/**
	 * Working-copy tab sets in insertion order.
	 */
	private final List<TabSet> tabSets;
	
	/**
	 * Display name of the last used tab set in the working copy, or {@code null} when none is remembered.
	 */
	private String lastUsedTabSetName;
	
	/**
	 * Creates a working-copy draft.
	 *
	 * @param tabSets {@link #tabSets}.<br>
	 *
	 * @param lastUsedTabSetName {@link #lastUsedTabSetName}.
	 */
	private TabSetsDraft(List<TabSet> tabSets, String lastUsedTabSetName) {
	
		this.tabSets = new ArrayList<>(tabSets);
		
		this.lastUsedTabSetName = lastUsedTabSetName;
	}
	
	/**
	 * Creates a working-copy draft by deep-copying the given tab sets and resolving the last-used name against them.
	 *
	 * @param tabSets the tab sets to copy, may be {@code null}.<br>
	 *
	 * @param lastUsedTabSetName the display name of the last used tab set, may be {@code null}.
	 *
	 * @return a new draft with independent copies of the tab sets.
	 */
	public static TabSetsDraft copyOf(List<TabSet> tabSets, String lastUsedTabSetName) {
	
		final List<TabSet> copies = new ArrayList<>();
		
		if (tabSets != null) {
		
			for (TabSet tabSet : tabSets) {
			
				if (tabSet != null) {
				
					final TabSet copy = new TabSet();
					
					copy.name = tabSet.name == null ? "" : tabSet.name;
					
					copy.filePaths = tabSet.filePaths == null ? new ArrayList<>() : new ArrayList<>(tabSet.filePaths);
					
					copy.selectedFilePath = tabSet.selectedFilePath;
					
					copies.add(copy);
				}
			}
		}
		final TabSet lastUsedTabSet = lastUsedTabSetName == null ? null : findByName(copies, lastUsedTabSetName);
		
		final TabSetsDraft result = new TabSetsDraft(copies, lastUsedTabSet == null ? null : lastUsedTabSet.name);
		
		return result;
	}
	
	/**
	 * Returns the working-copy tab sets in insertion order; the returned list is a copy but its tab set objects are the
	 * working-copy instances to pass to the mutation methods.
	 *
	 * @return a new list of the working-copy tab sets.
	 */
	public List<TabSet> getTabSets() {
	
		final List<TabSet> result = new ArrayList<>(this.tabSets);
		
		return result;
	}
	
	/**
	 * Returns the display name of the working-copy last used tab set.
	 *
	 * @return the last used tab set name, or {@code null} when none is remembered.
	 */
	public String getLastUsedTabSetName() {
	
		final String result = this.lastUsedTabSetName;
		
		return result;
	}
	
	/**
	 * Returns the validation error for renaming a tab set, or {@code null} when the new name is valid.
	 *
	 * @param tabSet the tab set to rename.<br>
	 *
	 * @param newName the requested new name.
	 *
	 * @return the validation error message, or {@code null} when the name is non-blank and unique ignoring case.
	 */
	public String validateRename(TabSet tabSet, String newName) {
	
		final String trimmed = newName == null ? "" : newName.trim();
		
		final String result;
		
		if (trimmed.isEmpty()) {
		
			result = "Tab set name cannot be empty.";
		}
		else if (tabSet == null || ! this.tabSets.contains(tabSet)) {
		
			result = "The tab set no longer exists.";
		}
		else {
		
			final String normalized = TabSetsState.normalizeName(trimmed);
			
			TabSet duplicate = null;
			
			for (TabSet candidate : this.tabSets) {
			
				if (candidate != tabSet && candidate != null && normalized != null && normalized.equals(TabSetsState.normalizeName(candidate.name))) {
				
					duplicate = candidate;
					
					break;
				}
			}
			result = duplicate == null ? null : "A tab set named '" + duplicate.name + "' already exists.";
		}
		return result;
	}
	
	/**
	 * Renames a working-copy tab set, keeping its position, files and selected file and updating the last-used name
	 * when the renamed set was the last used one; tab set names are trimmed and unique ignoring case.
	 *
	 * @param tabSet the tab set to rename.<br>
	 *
	 * @param newName the requested new name.
	 *
	 * @return {@code true} when the tab set was renamed (or the name is unchanged and valid).
	 */
	public boolean renameTabSet(TabSet tabSet, String newName) {
	
		final boolean valid = validateRename(tabSet, newName) == null;
		
		final boolean result;
		
		if (valid) {
		
			final String trimmed = newName.trim();
			
			final String oldName = tabSet.name;
			
			tabSet.name = trimmed;
			
			if (this.lastUsedTabSetName != null && sameName(oldName, this.lastUsedTabSetName)) {
			
				this.lastUsedTabSetName = trimmed;
			}
			result = true;
		}
		else {
		
			result = false;
		}
		return result;
	}
	
	/**
	 * Deletes a working-copy tab set, clearing the last-used name when it pointed to the deleted set; files and other
	 * tab sets are untouched (many-to-many membership).
	 *
	 * @param tabSet the tab set to delete.
	 *
	 * @return {@code true} when the tab set was removed from the draft.
	 */
	public boolean deleteTabSet(TabSet tabSet) {
	
		final boolean removed = this.tabSets.remove(tabSet);
		
		final boolean result;
		
		if (removed) {
		
			if (this.lastUsedTabSetName != null && tabSet != null && sameName(tabSet.name, this.lastUsedTabSetName)) {
			
				this.lastUsedTabSetName = null;
			}
			result = true;
		}
		else {
		
			result = false;
		}
		return result;
	}
	
	/**
	 * Removes the given stored paths from a working-copy tab set, matching case-insensitively; when the selected file
	 * is removed the working-copy selected file becomes {@code null}. Membership is many-to-many: other tab sets are
	 * untouched and an empty set is kept.
	 *
	 * @param tabSet the tab set to remove the paths from.<br>
	 *
	 * @param storedPaths the stored paths to remove.
	 *
	 * @return the stored paths actually removed, in tab set order.
	 */
	public List<String> removeFilePaths(TabSet tabSet, List<String> storedPaths) {
	
		final List<String> removed = new ArrayList<>();
		
		if (tabSet != null && storedPaths != null) {
		
			final List<String> remaining = new ArrayList<>();
			
			if (tabSet.filePaths != null) {
			
				for (String existingPath : tabSet.filePaths) {
				
					if (containsPathIgnoreCase(storedPaths, existingPath)) {
					
						removed.add(existingPath);
						
						if (tabSet.selectedFilePath != null && tabSet.selectedFilePath.equalsIgnoreCase(existingPath)) {
						
							tabSet.selectedFilePath = null;
						}
					}
					else {
					
						remaining.add(existingPath);
					}
				}
			}
			tabSet.filePaths = remaining;
		}
		return removed;
	}
	
	/**
	 * Moves the selected stored paths of a working-copy tab set one position up or down as a block, preserving their
	 * relative order and clamping at the edges; when the selection is non-contiguous its items are gathered into one
	 * block that moves past the nearest unselected item in the requested direction.
	 *
	 * @param tabSet the tab set to reorder.<br>
	 *
	 * @param selectedPaths the stored paths of the tabs to move.<br>
	 *
	 * @param moveUp {@code true} to move up, {@code false} to move down.
	 *
	 * @return {@code true} when the order changed.
	 */
	public boolean moveFilePaths(TabSet tabSet, List<String> selectedPaths, boolean moveUp) {
	
		final boolean result;
		
		if (tabSet == null || tabSet.filePaths == null || selectedPaths == null || selectedPaths.isEmpty()) {
		
			result = false;
		}
		else {
		
			final List<String> block = new ArrayList<>();
			
			final List<String> remaining = new ArrayList<>();
			
			final List<Boolean> selected = new ArrayList<>();
			
			for (String path : tabSet.filePaths) {
			
				final boolean isSelected = containsPathIgnoreCase(selectedPaths, path);
				
				selected.add(isSelected);
				
				if (isSelected) {
				
					block.add(path);
				}
				else {
				
					remaining.add(path);
				}
			}
			final int firstSelectedIndex = selected.indexOf(Boolean.TRUE);
			
			final int lastSelectedIndex = selected.lastIndexOf(Boolean.TRUE);
			
			final boolean moved;
			
			if (firstSelectedIndex < 0) {
			
				moved = false;
			}
			else {
			
				final int unselectedBefore = firstSelectedIndex;
				
				final int insertionIndex = moveUp ? unselectedBefore - 1 : unselectedBefore + 1;
				
				final boolean canMove = moveUp ? unselectedBefore > 0 : lastSelectedIndex < selected.size() - 1;
				
				if (canMove) {
				
					final List<String> reordered = new ArrayList<>(remaining);
					
					reordered.addAll(insertionIndex, block);
					
					tabSet.filePaths = reordered;
					
					moved = true;
				}
				else {
				
					moved = false;
				}
			}
			result = moved;
		}
		return result;
	}
	
	/**
	 * Moves the selected stored paths of a working-copy tab set to the given insertion index as a block, used for
	 * drag-and-drop reordering; selected paths keep their relative order.
	 *
	 * @param tabSet the tab set to reorder.<br>
	 *
	 * @param selectedPaths the stored paths of the tabs to move.<br>
	 *
	 * @param insertionIndex the insertion index in the original list, from {@code 0} to the list size.
	 *
	 * @return {@code true} when the order changed.
	 */
	public boolean moveFilePathsTo(TabSet tabSet, List<String> selectedPaths, int insertionIndex) {
	
		final boolean result;
		
		if (tabSet == null || tabSet.filePaths == null || selectedPaths == null || selectedPaths.isEmpty()) {
		
			result = false;
		}
		else {
		
			final List<String> block = new ArrayList<>();
			
			final List<String> remaining = new ArrayList<>();
			
			int unselectedBeforeInsertion = 0;
			
			final int boundedIndex = Math.max(0, Math.min(insertionIndex, tabSet.filePaths.size()));
			
			for (int index = 0; index < tabSet.filePaths.size(); index++) {
			
				final String path = tabSet.filePaths.get(index);
				
				if (containsPathIgnoreCase(selectedPaths, path)) {
				
					block.add(path);
				}
				else {
				
					remaining.add(path);
					
					if (index < boundedIndex) {
					
						unselectedBeforeInsertion++;
					}
				}
			}
			final boolean moved;
			
			if (block.isEmpty()) {
			
				moved = false;
			}
			else {
			
				final List<String> reordered = new ArrayList<>(remaining);
				
				reordered.addAll(unselectedBeforeInsertion, block);
				
				final boolean changed = ! reordered.equals(tabSet.filePaths);
				
				if (changed) {
				
					tabSet.filePaths = reordered;
				}
				moved = changed;
			}
			result = moved;
		}
		return result;
	}
	
	/**
	 * Sets the selected-on-open file of a working-copy tab set to a path it contains, matched case-insensitively.
	 *
	 * @param tabSet the tab set to update.<br>
	 *
	 * @param storedPath the stored path to mark as selected file, or {@code null} to clear it.
	 *
	 * @return {@code true} when the path belongs to the tab set (or is {@code null}) and was stored.
	 */
	public boolean setSelectedFilePath(TabSet tabSet, String storedPath) {
	
		final boolean result;
		
		if (tabSet == null) {
		
			result = false;
		}
		else if (storedPath == null) {
		
			tabSet.selectedFilePath = null;
			
			result = true;
		}
		else {
		
			String matchedPath = null;
			
			if (tabSet.filePaths != null) {
			
				for (String path : tabSet.filePaths) {
				
					if (path != null && path.equalsIgnoreCase(storedPath)) {
					
						matchedPath = path;
						
						break;
					}
				}
			}
			if (matchedPath != null) {
			
				tabSet.selectedFilePath = matchedPath;
				
				result = true;
			}
			else {
			
				result = false;
			}
		}
		return result;
	}
	
	/**
	 * Returns the display names of the working-copy tab sets other than the given set that contain the given stored
	 * path, in insertion order; membership is many-to-many, so a path may be reported in several other sets.
	 *
	 * @param storedPath the stored path to look for.<br>
	 *
	 * @param excludedTabSet the tab set to exclude from the result.
	 *
	 * @return the display names of the other containing tab sets, empty when none contains the path.
	 */
	public List<String> getOtherContainingSetNames(String storedPath, TabSet excludedTabSet) {
	
		final List<String> result = new ArrayList<>();
		
		if (storedPath != null) {
		
			for (TabSet candidate : this.tabSets) {
			
				if (candidate != null && candidate != excludedTabSet && candidate.filePaths != null && containsPathIgnoreCase(candidate.filePaths, storedPath)) {
				
					result.add(candidate.name);
				}
			}
		}
		return result;
	}
	
	/**
	 * Returns whether the working copy differs from the given live tab sets and last-used name.
	 *
	 * @param liveTabSets the live tab sets to compare with.<br>
	 *
	 * @param liveLastUsedTabSetName the live last-used tab set name to compare with, may be {@code null}.
	 *
	 * @return {@code true} when names, file paths, selected files or the last-used name differ.
	 */
	public boolean isModified(List<TabSet> liveTabSets, String liveLastUsedTabSetName) {
	
		boolean modified = ! sameLastUsedName(this.lastUsedTabSetName, liveLastUsedTabSetName);
		
		if (! modified) {
		
			final List<TabSet> liveSets = liveTabSets == null ? new ArrayList<>() : liveTabSets;
			
			if (liveSets.size() != this.tabSets.size()) {
			
				modified = true;
			}
			else {
			
				for (int index = 0; index < this.tabSets.size(); index++) {
				
					final TabSet draftSet = this.tabSets.get(index);
					
					final TabSet liveSet = liveSets.get(index);
					
					if (draftSet == null || liveSet == null) {
					
						if (draftSet != liveSet) {
						
							modified = true;
							
							break;
						}
					}
					else if (! equalsNullable(draftSet.name, liveSet.name) || ! equalsNullableList(draftSet.filePaths, liveSet.filePaths) || ! equalsNullable(draftSet.selectedFilePath, liveSet.selectedFilePath)) {
					
						modified = true;
						
						break;
					}
				}
			}
		}
		return modified;
	}
	
	/**
	 * Returns whether two nullable strings are equal.
	 *
	 * @param first the first string, may be {@code null}.<br>
	 *
	 * @param second the second string, may be {@code null}.
	 *
	 * @return {@code true} when both are {@code null} or equal.
	 */
	private static boolean equalsNullable(String first, String second) {
	
		final boolean result = first == null ? second == null : first.equals(second);
		
		return result;
	}
	
	/**
	 * Returns whether two nullable lists of strings are equal.
	 *
	 * @param first the first list, may be {@code null}.<br>
	 *
	 * @param second the second list, may be {@code null}.
	 *
	 * @return {@code true} when both are {@code null} or contain equal elements in the same order.
	 */
	private static boolean equalsNullableList(List<String> first, List<String> second) {
	
		final boolean result;
		
		if (first == null || second == null) {
		
			result = first == second;
		}
		else {
		
			result = first.equals(second);
		}
		return result;
	}
	
	/**
	 * Returns whether two tab set names match ignoring case after normalization.
	 *
	 * @param firstName the first name, may be {@code null}.<br>
	 *
	 * @param secondName the second name, may be {@code null}.
	 *
	 * @return {@code true} when both names are non-blank and equal ignoring case.
	 */
	private static boolean sameName(String firstName, String secondName) {
	
		final String normalizedFirst = TabSetsState.normalizeName(firstName);
		
		final String normalizedSecond = TabSetsState.normalizeName(secondName);
		
		final boolean result = normalizedFirst != null && normalizedFirst.equals(normalizedSecond);
		
		return result;
	}
	
	/**
	 * Returns whether two nullable last-used tab set names are equivalent.
	 *
	 * @param firstName the first name, may be {@code null}.<br>
	 *
	 * @param secondName the second name, may be {@code null}.
	 *
	 * @return {@code true} when both are {@code null} or match ignoring case.
	 */
	private static boolean sameLastUsedName(String firstName, String secondName) {
	
		final boolean result;
		
		if (firstName == null || secondName == null) {
		
			result = firstName == secondName;
		}
		else {
		
			result = sameName(firstName, secondName);
		}
		return result;
	}
	
	/**
	 * Returns the tab set with the given name in the list, matching trimmed and case-insensitively.
	 *
	 * @param tabSets the tab sets to search.<br>
	 *
	 * @param name the display name to find, may be {@code null}.
	 *
	 * @return the matching tab set, or {@code null} when none exists.
	 */
	private static TabSet findByName(List<TabSet> tabSets, String name) {
	
		TabSet found = null;
		
		if (name != null) {
		
			for (TabSet tabSet : tabSets) {
			
				if (tabSet != null && sameName(tabSet.name, name)) {
				
					found = tabSet;
					
					break;
				}
			}
		}
		final TabSet result = found;
		
		return result;
	}
	
	/**
	 * Returns whether a list of paths contains a path equal ignoring case.
	 *
	 * @param paths the paths to search.<br>
	 *
	 * @param path the path to look for.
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
	
}
