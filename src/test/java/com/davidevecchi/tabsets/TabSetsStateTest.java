package com.davidevecchi.tabsets;

import com.davidevecchi.tabsets.actions.RemoveTabFromSetAction;
import com.davidevecchi.tabsets.ui.TabSetsDialog;
import com.davidevecchi.tabsets.ui.TabSetsDialog.Operation;
import com.intellij.util.xmlb.XmlSerializer;
import org.jdom.Element;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Unit tests of the tab set state logic and stored-path conversion.
 */
public final class TabSetsStateTest {

	/**
	 * Verifies normalization: trimming and case-insensitive matching, with {@code null} for empty or blank names.
	 */
	@Test
	public void normalizeNameTrimsAndLowercases() {
	
		assertNull(TabSetsState.normalizeName(null));
		
		assertNull(TabSetsState.normalizeName("   "));
		
		assertEquals("work", TabSetsState.normalizeName("  Work  "));
	}
	
	/**
	 * Verifies that a new tab set is found by a trimmed, case-insensitive name and keeps the first display name.
	 */
	@Test
	public void saveKeepsDisplayNameAndFindsCaseInsensitively() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSet saved = state.putTabSet("  Work  ", Arrays.asList("src/A.java", "src/B.java"), "src/B.java");
		
		final TabSet found = state.findByName("WORK");
		
		assertNotNull(found);
		
		assertEquals(saved, found);
		
		assertEquals("Work", found.name);
		
		assertEquals(Arrays.asList("src/A.java", "src/B.java"), found.filePaths);
		
		assertEquals("src/B.java", found.selectedFilePath);
	}
	
	/**
	 * Verifies that saving under an existing normalized name overwrites the entry without adding a duplicate.
	 */
	@Test
	public void overwriteReplacesInPlaceWithoutDuplicates() {
	
		final TabSetsState state = new TabSetsState();
		
		state.putTabSet("Work", Collections.singletonList("src/A.java"), "src/A.java");
		
		state.putTabSet("  work  ", Arrays.asList("src/C.java", "src/D.java"), "src/D.java");
		
		assertEquals(1, state.getTabSets().size());
		
		final TabSet found = state.findByName("WORK");
		
		assertNotNull(found);
		
		assertEquals("Work", found.name);
		
		assertEquals(Arrays.asList("src/C.java", "src/D.java"), found.filePaths);
		
		assertEquals("src/D.java", found.selectedFilePath);
		
		assertEquals(Collections.singletonList("Work"), state.getNames());
	}
	
	/**
	 * Verifies last-used tracking: explicit selection matches by name, saving does not change it, and missing names
	 * clear it.
	 */
	@Test
	public void lastUsedTabSetFollowsExplicitSelectionOnly() {
	
		final TabSetsState state = new TabSetsState();
		
		assertNull(state.getLastUsedTabSetName());
		
		state.putTabSet("First", Collections.singletonList("src/A.java"), null);
		
		assertNull(state.getLastUsedTabSetName());
		
		state.putTabSet("Second", Collections.singletonList("src/B.java"), null);
		
		assertNull(state.getLastUsedTabSetName());
		
		state.setLastUsedTabSetName("  first  ");
		
		assertEquals("First", state.getLastUsedTabSetName());
		
		state.putTabSet("Third", Collections.singletonList("src/C.java"), null);
		
		assertEquals("First", state.getLastUsedTabSetName());
		
		state.setLastUsedTabSetName("missing");
		
		assertNull(state.getLastUsedTabSetName());
	}
	
	/**
	 * Verifies adding paths: missing paths are appended, existing ones are skipped case-insensitively.
	 */
	@Test
	public void addFilePathsAppendsMissingAndSkipsExisting() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSet tabSet = state.putTabSet("Work", Collections.singletonList("src/A.java"), "src/A.java");
		
		final List<String> added = state.addFilePaths(tabSet, Arrays.asList("SRC/a.java", "src/B.java", null));
		
		assertEquals(Collections.singletonList("src/B.java"), added);
		
		assertEquals(Arrays.asList("src/A.java", "src/B.java"), tabSet.filePaths);
		
		assertEquals("src/A.java", tabSet.selectedFilePath);
	}
	
	/**
	 * Verifies removing paths: matching paths are removed, the selected file is cleared, and an empty set is kept.
	 */
	@Test
	public void removeFilePathsClearsSelectedAndKeepsEmptySet() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSet tabSet = state.putTabSet("Work", Arrays.asList("src/A.java", "src/B.java"), "src/B.java");
		
		final List<String> firstRemoved = state.removeFilePaths(tabSet, Collections.singletonList("SRC/b.java"));
		
		assertEquals(Collections.singletonList("src/B.java"), firstRemoved);
		
		assertEquals(Collections.singletonList("src/A.java"), tabSet.filePaths);
		
		assertNull(tabSet.selectedFilePath);
		
		final List<String> secondRemoved = state.removeFilePaths(tabSet, Collections.singletonList("src/A.java"));
		
		assertEquals(Collections.singletonList("src/A.java"), secondRemoved);
		
		assertTrue(tabSet.filePaths.isEmpty());
		
		assertEquals(1, state.getTabSets().size());
	}
	
	/**
	 * Verifies that loading a state with a {@code null} tab set list produces an empty valid state.
	 */
	@Test
	public void loadStateWithNullListProducesEmptyList() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSetsState.Data data = new TabSetsState.Data();
		
		data.tabSets = null;
		
		state.loadState(data);
		
		assertTrue(state.getTabSets().isEmpty());
	}
	
	/**
	 * Verifies that the state data survives XML serialization and deserialization unchanged.
	 */
	@Test
	public void stateSerializesAndDeserializesThroughXml() {
	
		final TabSetsState state = new TabSetsState();
		
		state.putTabSet("Work", Arrays.asList("src/A.java", "src/B.java"), "src/B.java");
		
		state.setLastUsedTabSetName("Work");
		
		final Element element = XmlSerializer.serialize(state.getState());
		
		final TabSetsState.Data restoredData = XmlSerializer.deserialize(element, TabSetsState.Data.class);
		
		final TabSetsState restored = new TabSetsState();
		
		restored.loadState(restoredData);
		
		assertEquals(1, restored.getTabSets().size());
		
		final TabSet found = restored.findByName("work");
		
		assertNotNull(found);
		
		assertEquals("Work", found.name);
		
		assertEquals(Arrays.asList("src/A.java", "src/B.java"), found.filePaths);
		
		assertEquals("src/B.java", found.selectedFilePath);
		
		assertEquals("Work", restored.getLastUsedTabSetName());
	}
	
	/**
	 * Verifies that a missing remembered tab set name is cleared when loading state.
	 */
	@Test
	public void loadStateClearsMissingLastUsedTabSet() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSetsState.Data data = new TabSetsState.Data();
		
		data.lastUsedTabSetName = "Missing";
		
		state.loadState(data);
		
		assertNull(state.getState().lastUsedTabSetName);
	}
	
	/**
	 * Verifies stored-path conversion: project-relative paths inside the base dir, absolute paths outside.
	 */
	@Test
	public void pathsAreStoredRelativeInsideProjectAndAbsoluteOutside() {
	
		final String basePath = "H:/Work/Project";
		
		assertEquals("src/A.java", TabSetService.toStoredPath(basePath, "H:/Work/Project/src/A.java"));
		
		assertEquals("H:/Other/B.java", TabSetService.toStoredPath(basePath, "H:/Other/B.java"));
		
		assertEquals("src/A.java", TabSetService.toStoredPath("H:\\Work\\Project", "H:\\Work\\Project\\src\\A.java"));
	}
	
	/**
	 * Verifies resolution of stored paths back to absolute paths.
	 */
	@Test
	public void storedPathsResolveAgainstProjectBase() {
	
		final String basePath = "H:/Work/Project";
		
		assertEquals("H:/Work/Project/src/A.java", TabSetService.resolveStoredPath(basePath, "src/A.java"));
		
		assertEquals("H:/Other/B.java", TabSetService.resolveStoredPath(basePath, "H:/Other/B.java"));
		
		assertNull(TabSetService.resolveStoredPath(basePath, null));
	}
	
	/**
	 * Verifies the dialog operation availability rules for saved tab sets and target files.
	 */
	@Test
	public void dialogOperationAvailabilityDependsOnSetsAndTargetFiles() {
	
		assertTrue(TabSetsDialog.isOperationAvailable(Operation.SAVE, false, false));
		
		assertFalse(TabSetsDialog.isOperationAvailable(Operation.UPDATE, false, true));
		
		assertTrue(TabSetsDialog.isOperationAvailable(Operation.UPDATE, true, false));
		
		assertTrue(TabSetsDialog.isOperationAvailable(Operation.LOAD, true, false));
		
		assertFalse(TabSetsDialog.isOperationAvailable(Operation.ADD_TO_EXISTING, true, false));
		
		assertFalse(TabSetsDialog.isOperationAvailable(Operation.ADD_TO_EXISTING, false, true));
		
		assertTrue(TabSetsDialog.isOperationAvailable(Operation.ADD_TO_EXISTING, true, true));
		
		assertFalse(TabSetsDialog.isOperationAvailable(Operation.ADD_TO_NEW, false, false));
		
		assertTrue(TabSetsDialog.isOperationAvailable(Operation.ADD_TO_NEW, false, true));
		
		assertFalse(TabSetsDialog.isOperationAvailable(Operation.REMOVE_FROM_EXISTING, true, false));
		
		assertFalse(TabSetsDialog.isOperationAvailable(Operation.REMOVE_FROM_EXISTING, false, true));
		
		assertTrue(TabSetsDialog.isOperationAvailable(Operation.REMOVE_FROM_EXISTING, true, true));
	}
	
	/**
	 * Verifies that an unavailable requested operation falls back to Save, while an available one is kept.
	 */
	@Test
	public void initialOperationFallsBackToSaveWhenUnavailable() {
	
		assertEquals(Operation.UPDATE, TabSetsDialog.resolveInitialOperation(Operation.UPDATE, true, false));
		
		assertEquals(Operation.ADD_TO_NEW, TabSetsDialog.resolveInitialOperation(Operation.ADD_TO_NEW, false, true));
		
		assertEquals(Operation.SAVE, TabSetsDialog.resolveInitialOperation(Operation.UPDATE, false, true));
		
		assertEquals(Operation.SAVE, TabSetsDialog.resolveInitialOperation(Operation.ADD_TO_NEW, true, false));
		
		assertEquals(Operation.REMOVE_FROM_EXISTING, TabSetsDialog.resolveInitialOperation(Operation.REMOVE_FROM_EXISTING, true, true));
		
		assertEquals(Operation.SAVE, TabSetsDialog.resolveInitialOperation(Operation.REMOVE_FROM_EXISTING, false, false));
	}
	
	/**
	 * Verifies the unified add-tab entries choose Add-to-existing when sets exist and Add-to-new otherwise.
	 */
	@Test
	public void addOperationDependsOnSavedSets() {
	
		assertEquals(Operation.ADD_TO_EXISTING, TabSetsDialog.resolveAddOperation(true));
		
		assertEquals(Operation.ADD_TO_NEW, TabSetsDialog.resolveAddOperation(false));
	}
	
	/**
	 * Verifies the add dialog target header shows the tab name for one file and plural names for several.
	 */
	@Test
	public void targetLabelShowsSingleTabNameAndPluralNames() {
	
		assertNull(TabSetsDialog.targetLabel(null));
		
		assertNull(TabSetsDialog.targetLabel(Collections.emptyList()));
		
		assertEquals("Tab \"File.java\"", TabSetsDialog.targetLabel(Collections.singletonList("File.java")));
		
		assertEquals("Tabs \"File.java\", \"Other.java\"", TabSetsDialog.targetLabel(Arrays.asList("File.java", "Other.java")));
	}
	
	/**
	 * Verifies the Add and Close Tab button is offered only for the two add operations.
	 */
	@Test
	public void addAndCloseIsAvailableOnlyForAddOperations() {
	
		assertTrue(TabSetsDialog.isAddOperation(Operation.ADD_TO_EXISTING));
		
		assertTrue(TabSetsDialog.isAddOperation(Operation.ADD_TO_NEW));
		
		assertFalse(TabSetsDialog.isAddOperation(Operation.SAVE));
		
		assertFalse(TabSetsDialog.isAddOperation(Operation.UPDATE));
		
		assertFalse(TabSetsDialog.isAddOperation(Operation.LOAD));
		
		assertFalse(TabSetsDialog.isAddOperation(Operation.REMOVE_FROM_EXISTING));
	}
	
	/**
	 * Verifies that the dialog enables only available operations belonging to the entry point's allowed set.
	 */
	@Test
	public void allowedOperationsEnableOnlyCompatibleAvailableOperations() {
	
		final Set<Operation> tabTarget = EnumSet.of(Operation.ADD_TO_EXISTING, Operation.ADD_TO_NEW);
		
		final Set<Operation> wholeSet = EnumSet.of(Operation.SAVE, Operation.UPDATE, Operation.LOAD);
		
		final Set<Operation> saveOnly = EnumSet.of(Operation.SAVE);
		
		final Set<Operation> updateOnly = EnumSet.of(Operation.UPDATE);
		
		final Set<Operation> loadOnly = EnumSet.of(Operation.LOAD);
		
		final Set<Operation> removeOnly = EnumSet.of(Operation.REMOVE_FROM_EXISTING);
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.ADD_TO_NEW, tabTarget, true, true));
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.ADD_TO_EXISTING, tabTarget, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.ADD_TO_EXISTING, tabTarget, false, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.SAVE, tabTarget, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.UPDATE, tabTarget, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.LOAD, tabTarget, true, true));
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.SAVE, wholeSet, false, false));
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.UPDATE, wholeSet, true, true));
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.LOAD, wholeSet, true, false));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.UPDATE, wholeSet, false, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.ADD_TO_NEW, wholeSet, true, true));
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.SAVE, saveOnly, false, false));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.UPDATE, saveOnly, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.ADD_TO_NEW, saveOnly, true, true));
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.UPDATE, updateOnly, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.SAVE, updateOnly, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.LOAD, updateOnly, true, true));
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.LOAD, loadOnly, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.SAVE, loadOnly, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.UPDATE, loadOnly, true, true));
		
		assertTrue(TabSetsDialog.isOperationEnabled(Operation.REMOVE_FROM_EXISTING, removeOnly, true, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.REMOVE_FROM_EXISTING, removeOnly, false, true));
		
		assertFalse(TabSetsDialog.isOperationEnabled(Operation.REMOVE_FROM_EXISTING, tabTarget, true, true));
	}
	
	/**
	 * Verifies that tab names are the last path segment for project-relative and absolute stored paths.
	 */
	@Test
	public void tabNameUsesLastStoredPathSegment() {
	
		assertEquals("A.java", TabSetService.tabName("src/A.java"));
		
		assertEquals("B.kt", TabSetService.tabName("H:/Other/B.kt"));
		
		assertEquals("C", TabSetService.tabName("src/dir/C"));
	}
	
	/**
	 * Verifies singular and plural file count text used in notifications.
	 */
	@Test
	public void fileCountTextUsesSingularForOneFile() {
	
		assertEquals("0 files", TabSetService.fileCountText(0));
		
		assertEquals("1 file", TabSetService.fileCountText(1));
		
		assertEquals("2 files", TabSetService.fileCountText(2));
	}
	
	/**
	 * Verifies singular and plural skipped-file suffixes used in notifications.
	 */
	@Test
	public void skippedSuffixUsesSingularForOneFile() {
	
		assertEquals("", TabSetService.skippedSuffix(0));
		
		assertEquals("; skipped 1 non-local file", TabSetService.skippedSuffix(1));
		
		assertEquals("; skipped 2 non-local files", TabSetService.skippedSuffix(2));
	}
	
	/**
	 * Verifies that every tab set containing a path is returned in insertion order, matched case-insensitively.
	 */
	@Test
	public void findTabSetsContainingReturnsAllSetsInInsertionOrder() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSet first = state.putTabSet("First", Arrays.asList("src/A.java", "src/B.java"), null);
		
		final TabSet second = state.putTabSet("Second", Collections.singletonList("src/b.java"), null);
		
		state.putTabSet("Third", Collections.singletonList("src/C.java"), null);
		
		assertEquals(Arrays.asList(first, second), state.findTabSetsContaining("SRC/B.java"));
		
		assertEquals(Collections.singletonList(first), state.findTabSetsContaining("src/A.java"));
		
		assertTrue(state.findTabSetsContaining("src/Missing.java").isEmpty());
	}
	
	/**
	 * Verifies that every tab set containing any of the given paths is returned in insertion order.
	 */
	@Test
	public void findTabSetsContainingAnyReturnsAllMatchingSetsInInsertionOrder() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSet first = state.putTabSet("First", Arrays.asList("src/A.java", "src/B.java"), null);
		
		final TabSet second = state.putTabSet("Second", Collections.singletonList("src/B.java"), null);
		
		final TabSet third = state.putTabSet("Third", Collections.singletonList("src/C.java"), null);
		
		assertEquals(Arrays.asList(first, second, third), state.findTabSetsContainingAny(Arrays.asList("src/C.java", "src/B.java")));
		
		assertEquals(Arrays.asList(first, third), state.findTabSetsContainingAny(Arrays.asList("src/A.java", "src/C.java")));
		
		assertTrue(state.findTabSetsContainingAny(Collections.singletonList("src/Missing.java")).isEmpty());
	}
	
	/**
	 * Verifies that adding a path to one tab set keeps its membership in every other tab set containing it.
	 */
	@Test
	public void addFilePathsKeepsMembershipInOtherSets() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSet first = state.putTabSet("First", Collections.singletonList("src/A.java"), null);
		
		final TabSet second = state.putTabSet("Second", Collections.singletonList("src/B.java"), null);
		
		final List<String> added = state.addFilePaths(second, Collections.singletonList("src/A.java"));
		
		assertEquals(Collections.singletonList("src/A.java"), added);
		
		assertEquals(Collections.singletonList("src/A.java"), first.filePaths);
		
		assertEquals(Arrays.asList("src/B.java", "src/A.java"), second.filePaths);
		
		assertEquals(Arrays.asList(first, second), state.findTabSetsContaining("src/A.java"));
	}
	
	/**
	 * Verifies that removing a path from one tab set leaves its membership in every other tab set intact.
	 */
	@Test
	public void removeFilePathsLeavesOtherSetsUntouched() {
	
		final TabSetsState state = new TabSetsState();
		
		final TabSet first = state.putTabSet("First", Collections.singletonList("src/A.java"), null);
		
		final TabSet second = state.putTabSet("Second", Collections.singletonList("src/A.java"), null);
		
		final List<String> removed = state.removeFilePaths(first, Collections.singletonList("src/A.java"));
		
		assertEquals(Collections.singletonList("src/A.java"), removed);
		
		assertTrue(first.filePaths.isEmpty());
		
		assertEquals(Collections.singletonList("src/A.java"), second.filePaths);
		
		assertEquals(Collections.singletonList(second), state.findTabSetsContaining("src/A.java"));
	}
	
	/**
	 * Verifies the tooltip suffix listing all containing sets in insertion order, omitted when the file belongs to none.
	 */
	@Test
	public void membershipTooltipSuffixListsAllContainingSetsAndIsOmittedWhenEmpty() {
	
		assertEquals("", TabSetService.membershipTooltipSuffix(Collections.emptyList()));
		
		assertEquals("", TabSetService.membershipTooltipSuffix(null));
		
		assertEquals(" [Sets: A]", TabSetService.membershipTooltipSuffix(Collections.singletonList("A")));
		
		assertEquals(" [Sets: A, B, C]", TabSetService.membershipTooltipSuffix(Arrays.asList("A", "B", "C")));
	}
	
	/**
	 * Verifies that a previous membership suffix is stripped from a tooltip while the base tooltip text is preserved.
	 */
	@Test
	public void stripMembershipSuffixRemovesPreviousSuffix() {
	
		assertEquals("", TabSetTabTooltipProvider.stripMembershipSuffix(null));
		
		assertEquals("H:/Work/A.java", TabSetTabTooltipProvider.stripMembershipSuffix("H:/Work/A.java"));
		
		assertEquals("H:/Work/A.java", TabSetTabTooltipProvider.stripMembershipSuffix("H:/Work/A.java [Sets: A, B]"));
	}
	
	/**
	 * Verifies the notification suffix listing the other containing sets with singular and plural wording.
	 */
	@Test
	public void otherMembershipsSuffixUsesSingularAndPluralSetNames() {
	
		assertEquals("", TabSetService.otherMembershipsSuffix(Collections.emptyList()));
		
		assertEquals("", TabSetService.otherMembershipsSuffix(null));
		
		assertEquals(" (also in tab set 'A')", TabSetService.otherMembershipsSuffix(Collections.singletonList("A")));
		
		assertEquals(" (also in tab sets 'A', 'B')", TabSetService.otherMembershipsSuffix(Arrays.asList("A", "B")));
	}
	
	/**
	 * Verifies singular and plural tab count text used in notifications.
	 */
	@Test
	public void tabCountTextUsesSingularForOneTab() {
	
		assertEquals("0 tabs", TabSetService.tabCountText(0));
		
		assertEquals("1 tab", TabSetService.tabCountText(1));
		
		assertEquals("2 tabs", TabSetService.tabCountText(2));
	}
	
	/**
	 * Verifies the Add All Open Tabs notification reports added, already-present and skipped counts.
	 */
	@Test
	public void addAllOpenTabsMessageReportsCounts() {
	
		assertEquals("Added 2 tabs to tab set 'Work'; 1 already present.", TabSetService.addAllOpenTabsMessage("Work", 2, 1, 0));
		
		assertEquals("Added 1 tab to tab set 'Work'; 0 already present; skipped 2 non-local files.", TabSetService.addAllOpenTabsMessage("Work", 1, 0, 2));
	}
	
	/**
	 * Verifies the per-set removal entry text (editor tab and active-tab Tools variants) and dialog title, and the
	 * disabled placeholder texts.
	 */
	@Test
	public void removeActionTextAndDialogTitleNameTheTargetSet() {
	
		assertEquals("Work", RemoveTabFromSetAction.actionText("Work"));
		
		assertEquals("Remove Tab from Set 'Work'", RemoveTabFromSetAction.dialogTitle("Work"));
		
		assertEquals("Remove Tab from Set...", RemoveTabFromSetAction.actionText(null));
		
		assertEquals("Work", RemoveTabFromSetAction.actionText("Work", true));
		
		assertEquals("Remove Active Tab from Set...", RemoveTabFromSetAction.actionText(null, true));
		
		assertEquals("Remove Tab from Set...", RemoveTabFromSetAction.actionText(null, false));
	}
	
	/**
	 * Verifies the Remove and Close Tab button is offered only for the remove operation.
	 */
	@Test
	public void removeAndCloseIsAvailableOnlyForRemoveOperation() {
	
		assertTrue(TabSetsDialog.isRemoveOperation(Operation.REMOVE_FROM_EXISTING));
		
		assertFalse(TabSetsDialog.isRemoveOperation(Operation.SAVE));
		
		assertFalse(TabSetsDialog.isRemoveOperation(Operation.UPDATE));
		
		assertFalse(TabSetsDialog.isRemoveOperation(Operation.LOAD));
		
		assertFalse(TabSetsDialog.isRemoveOperation(Operation.ADD_TO_EXISTING));
		
		assertFalse(TabSetsDialog.isRemoveOperation(Operation.ADD_TO_NEW));
	}
	
}
