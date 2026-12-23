package com.davidevecchi.tabsets;

import com.intellij.util.xmlb.XmlSerializer;
import org.jdom.Element;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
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
	
}
