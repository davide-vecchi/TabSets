package com.davidevecchi.tabsets;

import com.intellij.openapi.components.PersistentStateComponent;
import com.intellij.openapi.components.State;
import com.intellij.openapi.components.Storage;
import com.intellij.openapi.project.Project;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Project-level persistent state of the TabSets plugin, stored in {@code .idea/tabsets.xml}. Tab set membership is
 * many-to-many: the same stored path may belong to several tab sets at once.
 */
@State(name = "TabSetsState", storages = @Storage("tabsets.xml"))
public final class TabSetsState implements PersistentStateComponent<TabSetsState.Data> {

	/**
	 * Project-level persistent data.
	 */
	private Data state = new Data();
	
	/**
	 * Returns the project service instance of the given project.
	 *
	 * @param project the project whose service is requested.
	 *
	 * @return the TabSets state service of the project.
	 */
	public static TabSetsState getInstance(Project project) {
	
		final TabSetsState result = project.getService(TabSetsState.class);
		
		return result;
	}
	
	/**
	 * Normalizes a tab set name for matching: trimmed and lower-cased.
	 *
	 * @param name the name to normalize, may be {@code null}.
	 *
	 * @return the normalized name, or {@code null} when the trimmed name is empty.
	 */
	public static String normalizeName(String name) {
	
		final String result;
		
		if (name == null) {
		
			result = null;
		}
		else {
		
			final String trimmed = name.trim();
			
			if (trimmed.isEmpty()) {
			
				result = null;
			}
			else {
			
				result = trimmed.toLowerCase(Locale.ROOT);
			}
		}
		return result;
	}
	
	/**
	 * Finds the tab set with the given name, matching trimmed and case-insensitively.
	 *
	 * @param name the name to look up.
	 *
	 * @return the matching tab set, or {@code null} when none exists.
	 */
	public TabSet findByName(String name) {
	
		final String normalizedName = normalizeName(name);
		
		TabSet result = null;
		
		if (normalizedName != null) {
		
			for (TabSet tabSet : this.state.tabSets) {
			
				if (tabSet != null && normalizedName.equals(normalizeName(tabSet.name))) {
				
					result = tabSet;
					
					break;
				}
			}
		}
		return result;
	}
	
	/**
	 * Returns the last used tab set (the set last updated, loaded, added to, removed from or created by adding a tab
	 * to a new set), or {@code null} when none is remembered or the remembered set no longer exists.
	 *
	 * @return the display name of the last used tab set, or {@code null}.
	 */
	public String getLastUsedTabSetName() {
	
		final TabSet tabSet = this.state.lastUsedTabSetName == null ? null : findByName(this.state.lastUsedTabSetName);
		
		final String result = tabSet == null ? null : tabSet.name;
		
		return result;
	}
	
	/**
	 * Remembers the tab set with the given name as the last used tab set, preselected in the dialog drop-downs.
	 *
	 * @param name the name of the tab set to remember, or {@code null} to clear the default.
	 */
	public void setLastUsedTabSetName(String name) {
	
		final TabSet tabSet = findByName(name);
		
		this.state.lastUsedTabSetName = tabSet == null ? null : tabSet.name;
	}
	
	/**
	 * Returns a copy of the list of saved tab sets in insertion order.
	 *
	 * @return a new list with the saved tab sets.
	 */
	public List<TabSet> getTabSets() {
	
		final List<TabSet> result = new ArrayList<>(this.state.tabSets);
		
		return result;
	}
	
	/**
	 * Returns the display names of the saved tab sets in insertion order.
	 *
	 * @return a new list with the display names.
	 */
	public List<String> getNames() {
	
		final List<String> result = new ArrayList<>();
		
		for (TabSet tabSet : this.state.tabSets) {
		
			if (tabSet != null) {
			
				result.add(tabSet.name);
			}
		}
		return result;
	}
	
	/**
	 * Adds a new tab set or replaces the data of the existing tab set with the same normalized name, keeping the entry
	 * count unchanged. Other tab sets are untouched: because membership is many-to-many, a path may still belong to
	 * other tab sets after this call.
	 *
	 * @param name the name of the tab set, trimmed before use.<br>
	 *
	 * @param filePaths the ordered stored paths of the files.<br>
	 *
	 * @param selectedFilePath the stored path of the selected file, or {@code null} when none was selected.
	 *
	 * @return the added or updated tab set.
	 */
	public TabSet putTabSet(String name, List<String> filePaths, String selectedFilePath) {
	
		final String trimmedName = name == null ? "" : name.trim();
		
		final TabSet existing = findByName(trimmedName);
		
		final TabSet result;
		
		if (existing == null) {
		
			final TabSet newTabSet = new TabSet();
			
			newTabSet.name = trimmedName;
			
			newTabSet.filePaths = new ArrayList<>(filePaths);
			
			newTabSet.selectedFilePath = selectedFilePath;
			
			this.state.tabSets.add(newTabSet);
			
			result = newTabSet;
		}
		else {
		
			existing.filePaths = new ArrayList<>(filePaths);
			
			existing.selectedFilePath = selectedFilePath;
			
			result = existing;
		}
		return result;
	}
	
	/**
	 * Appends the given stored paths to the tab set, skipping paths already present (matched case-insensitively).
	 * Membership is many-to-many: paths are added only to this tab set and are never removed from other tab sets.
	 *
	 * @param tabSet the tab set to add the paths to.<br>
	 *
	 * @param storedPaths the stored paths to append.
	 *
	 * @return the stored paths actually added, in input order.
	 */
	public List<String> addFilePaths(TabSet tabSet, List<String> storedPaths) {
	
		final List<String> result = new ArrayList<>();
		
		if (tabSet.filePaths == null) {
		
			tabSet.filePaths = new ArrayList<>();
		}
		for (String storedPath : storedPaths) {
		
			if (storedPath != null && ! containsPath(tabSet.filePaths, storedPath)) {
			
				tabSet.filePaths.add(storedPath);
				
				result.add(storedPath);
			}
		}
		return result;
	}
	
	/**
	 * Removes the given stored paths from the tab set, matching case-insensitively; when the selected file is removed,
	 * {@code selectedFilePath} becomes {@code null}. An empty result keeps the tab set. Membership is many-to-many:
	 * memberships of the same paths in other tab sets are left intact.
	 *
	 * @param tabSet the tab set to remove the paths from.<br>
	 *
	 * @param storedPaths the stored paths to remove.
	 *
	 * @return the stored paths actually removed, in tab set order.
	 */
	public List<String> removeFilePaths(TabSet tabSet, List<String> storedPaths) {
	
		final List<String> result = new ArrayList<>();
		
		if (tabSet.filePaths != null) {
		
			final List<String> remaining = new ArrayList<>();
			
			for (String existingPath : tabSet.filePaths) {
			
				if (containsPath(storedPaths, existingPath)) {
				
					result.add(existingPath);
					
					if (tabSet.selectedFilePath != null && samePath(tabSet.selectedFilePath, existingPath)) {
					
						tabSet.selectedFilePath = null;
					}
				}
				else {
				
					remaining.add(existingPath);
				}
			}
			tabSet.filePaths = remaining;
		}
		return result;
	}
	
	/**
	 * Returns whether any of the given stored paths is present in the tab set.
	 *
	 * @param tabSet the tab set to inspect.<br>
	 *
	 * @param storedPaths the stored paths to look for.
	 *
	 * @return {@code true} when at least one path is present in the tab set.
	 */
	public boolean containsAnyPath(TabSet tabSet, List<String> storedPaths) {
	
		boolean result = false;
		
		if (tabSet.filePaths != null) {
		
			for (String storedPath : storedPaths) {
			
				if (containsPath(tabSet.filePaths, storedPath)) {
				
					result = true;
					
					break;
				}
			}
		}
		return result;
	}
	
	/**
	 * Returns all saved tab sets, in insertion order, that contain the given stored path (matched case-insensitively).
	 * Membership is many-to-many, so the path may be returned in several tab sets at once.
	 *
	 * @param storedPath the stored path to look for.
	 *
	 * @return a new list with every tab set containing the path, in insertion order; empty when none does.
	 */
	public List<TabSet> findTabSetsContaining(String storedPath) {
	
		final List<TabSet> result = new ArrayList<>();
		
		for (TabSet tabSet : this.state.tabSets) {
		
			if (tabSet != null && tabSet.filePaths != null && containsPath(tabSet.filePaths, storedPath)) {
			
				result.add(tabSet);
			}
		}
		return result;
	}
	
	/**
	 * Returns all saved tab sets, in insertion order, that contain at least one of the given stored paths. Membership is
	 * many-to-many, so a path present in several tab sets causes every containing set to be returned.
	 *
	 * @param storedPaths the stored paths to look for.
	 *
	 * @return a new list with every tab set containing any of the paths, in insertion order; empty when none does.
	 */
	public List<TabSet> findTabSetsContainingAny(List<String> storedPaths) {
	
		final List<TabSet> result = new ArrayList<>();
		
		for (TabSet tabSet : this.state.tabSets) {
		
			if (tabSet != null && containsAnyPath(tabSet, storedPaths)) {
			
				result.add(tabSet);
			}
		}
		return result;
	}
	
	/**
	 * Replaces the saved tab sets and the last-used tab set with deep copies of the given working-copy sets, validating
	 * the last-used name against the new sets; membership stays many-to-many and each copied set keeps its order,
	 * paths and selected file.
	 *
	 * @param tabSets the tab sets to store in order.<br>
	 *
	 * @param lastUsedTabSetName the display name of the last used tab set, or {@code null} to clear it.
	 */
	public void applyTabSets(List<TabSet> tabSets, String lastUsedTabSetName) {
	
		final List<TabSet> copiedTabSets = new ArrayList<>();
		
		if (tabSets != null) {
		
			for (TabSet tabSet : tabSets) {
			
				if (tabSet != null) {
				
					final TabSet copy = new TabSet();
					
					copy.name = tabSet.name == null ? "" : tabSet.name;
					
					copy.filePaths = tabSet.filePaths == null ? new ArrayList<>() : new ArrayList<>(tabSet.filePaths);
					
					copy.selectedFilePath = tabSet.selectedFilePath;
					
					copiedTabSets.add(copy);
				}
			}
		}
		this.state.tabSets = copiedTabSets;
		
		this.state.lastUsedTabSetName = null;
		
		if (lastUsedTabSetName != null) {
		
			final TabSet lastUsedTabSet = findByName(lastUsedTabSetName);
			
			this.state.lastUsedTabSetName = lastUsedTabSet == null ? null : lastUsedTabSet.name;
		}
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
	 * @param state the state read from {@code .idea/tabsets.xml}, never {@code null}.
	 */
	@Override
	public void loadState(@NotNull Data state) {
	
		this.state = state == null ? new Data() : state;
		
		if (this.state.tabSets == null) {
		
			this.state.tabSets = new ArrayList<>();
		}
		for (TabSet tabSet : this.state.tabSets) {
		
			if (tabSet != null && tabSet.filePaths == null) {
			
				tabSet.filePaths = new ArrayList<>();
			}
		}
		if (this.state.lastUsedTabSetName != null && findByName(this.state.lastUsedTabSetName) == null) {
		
			this.state.lastUsedTabSetName = null;
		}
	}
	
	/**
	 * Returns whether the two stored paths are equal, ignoring case.
	 *
	 * @param firstPath the first path, may be {@code null}.<br>
	 *
	 * @param secondPath the second path, may be {@code null}.
	 *
	 * @return {@code true} when both paths are non-null and equal ignoring case.
	 */
	private static boolean samePath(String firstPath, String secondPath) {
	
		final boolean result = firstPath != null && secondPath != null && firstPath.equalsIgnoreCase(secondPath);
		
		return result;
	}
	
	/**
	 * Returns whether a list of paths contains a path equal ignoring case.
	 *
	 * @param paths the paths to search, never {@code null}.<br>
	 *
	 * @param path the path to look for, may be {@code null}.
	 *
	 * @return {@code true} when a matching path is found.
	 */
	private static boolean containsPath(List<String> paths, String path) {
	
		boolean result = false;
		
		for (String candidate : paths) {
		
			if (samePath(candidate, path)) {
			
				result = true;
				
				break;
			}
		}
		return result;
	}
	
	/**
	 * Persistent project-level state data.
	 */
	public static final class Data {
	
		/**
		 * Saved tab sets in insertion order.
		 */
		public List<TabSet> tabSets = new ArrayList<>();
		
		/**
		 * Display name of the last used tab set, preselected in the dialog drop-downs, or {@code null}.
		 */
		public String lastUsedTabSetName = null;
		
	}
	
}
