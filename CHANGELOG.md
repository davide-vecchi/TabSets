<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# TabSets Changelog

## [Unreleased]

### Added

- Save, update (overwrite) and open named tab sets from the Tools menu.
- Additive and replacing (default) open modes, persisted as an application setting.
- Project-level storage in `.idea/tabsets.xml`.
- Per-project default selection: the dialog preselects the last used tab set in its drop-down lists; creating a set while adding a tab to a new set also remembers it.
- Many-to-many tab set membership: a file may belong to several sets at once; Save and Update create overlapping sets as snapshots, Add operations only add to the target set and never move tabs, and Remove affects only the chosen set while leaving memberships in other sets intact.
- `TabSets` submenu in the editor tab context menu: Add Tab to Set..., a `Remove Tab from Set` submenu with one entry showing only the set name (e.g. `Work`) per saved set containing any selected tab (union of the selected tabs, insertion order; disabled `Remove Tab from Set...` placeholder when none), and Add All Open Tabs to Set..., followed after a separator by the tab-agnostic Save Set..., Update Set... and Open Set... entries.
- Tools > TabSets: Save Set..., Update Set..., Open Set..., Add All Open Tabs to Set..., then after a separator Add Active Tab to Set... and the Remove Active Tab from Set submenu (one entry showing only the set name per saved set containing the active tab, disabled Remove Active Tab from Set... placeholder when none, remove dialog fixed to the chosen set).
- Tab actions are selection-aware: they act on the context-selected tabs when the context provides multiple files, otherwise on the right-clicked tab.
- Combined six-operation dialog in a two-column grid: Save, Update, Open set, Add tab to existing set, Add tab to new set and Remove tab from set; the mode checkbox is inside the Open set card.
- Unified add entries: Add Active Tab to Set..., Add Tab to Set... and Add All Open Tabs to Set... let the user choose an existing or a new set in the dialog, opening on the existing-set operation when a saved set exists and on the new-set operation otherwise; adding is additive and existing memberships in other sets are reported in the notification.
- All menu entries open the dialog with only their own compatible operations enabled (tab-target entries: Add to existing/new; Tools Save Set...: Save only; Tools Update Set...: Update only; Tools Open Set...: Open only; Remove tab from set: Remove only), with other radios disabled, and the dialog title matches the opening menu entry.
- Add dialogs show the target tab name(s) above the operation radios (e.g. `Tab "File.java"`), and switching the add radio moves focus to the matching input: the tab set drop-down for `Add tab to existing set`, the name field for `Add tab to new set`.
- `Add and Close Tab` button beside `Add` in the two add cards: adds the target tabs and then closes the editor tabs of the files actually added (for any number of target tabs, up to all open tabs), using the IDE's normal unsaved-changes handling.
- `Remove and Close Tab` button beside `Remove` in the remove card: removes the target tabs and then closes the editor tabs of the files actually removed, using the IDE's normal unsaved-changes handling.
- Add All Open Tabs to Set... adds every open tab to the target set: tabs already present stay unchanged, tabs from other sets gain the target membership too (mixed source sets are not a conflict), and the notification reports the added, already-present and skipped counts.
- Remove tab from set dialog fixed to the chosen set: the Tab set drop-down is disabled and shows that set; removal affects only that set and leaves other memberships intact.
- Editor tab tooltip membership suffix: `[Sets: A, B]` lists all sets containing the tab's file in insertion order (omitted when none), refreshed when sets change.
- Notifications confirm saved, created, opened, added and removed tabs, naming the tab when a single tab changes, using singular wording for one file, reporting existing memberships of added tabs in other sets, and reporting Add All Open Tabs added / already-present / skipped counts.
- Settings > Tools > TabSets page with Project Structure-like Sets management for the current project: left list of sets, right details of the selected set, rename and delete sets, remove tabs from the selected set, reorder tabs with Move Up/Move Down and drag-and-drop (multi-selection moves as a block), mark or clear the selected-on-open file, and see other sets containing a tab; edits use a working copy committed only on Apply/OK, with Cancel/Reset discarding them; the set selected when Apply or OK is clicked is remembered and preselected next time.
- Membership display setting: Tooltip only (default), Tab caption only, or Both; configurable caption format with `{name}` (platform default tab title) and `{sets}` (containing set names) placeholders, default `{name} [{sets}]`, with live preview.
- Opening a set mode (replacing or additive) can be set from the Settings page as well as from the checkbox in the Open set dialog card.
