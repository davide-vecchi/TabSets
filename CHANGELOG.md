<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# TabSets Changelog

## [Unreleased]

### Added

- Save, update (overwrite) and load named tab sets from the Tools menu.
- Additive and replacing (default) load modes, persisted as an application setting.
- Project-level storage in `.idea/tabsets.xml`.
- Per-project default selection: the dialog preselects the last used tab set in its drop-down lists; creating a set while adding a tab to a new set also remembers it.
- `TabSets` submenu in the editor tab context menu: Add Tab to Set..., Remove Tab from Set..., Add All Open Tabs to Set....
- Tools > TabSets: Save Set..., Update Set..., Load Set..., Add Active Tab to Set... and Add All Open Tabs to Set....
- Tab actions are selection-aware: they act on the context-selected tabs when the context provides multiple files, otherwise on the right-clicked tab.
- Combined six-operation dialog in a two-column grid: Save, Update, Open set, Add tab to existing set, Add tab to new set and Remove tab from set; the load-mode checkbox is inside the Open set card.
- Unified add entries: Add Active Tab to Set..., Add Tab to Set... and Add All Open Tabs to Set... let the user choose an existing or a new set in the dialog, opening on the existing-set operation when a saved set exists and on the new-set operation otherwise.
- All menu entries open the dialog with their compatible operations enabled (tab-target entries: Add to existing/new; Tools Save/Update/Load: Save/Update/Load; Remove tab from set: Remove only), with other radios disabled, and the dialog title matches the opening menu entry.
- `Add and Close Tab` button beside `Add` in the two add cards: adds the target tabs and then closes the editor tabs of the files actually added (for any number of target tabs, up to all open tabs), using the IDE's normal unsaved-changes handling.
- `Remove and Close Tab` button beside `Remove` in the remove card: removes the target tabs and then closes the editor tabs of the files actually removed, using the IDE's normal unsaved-changes handling.
- Remove tab from set card: the Tab set drop-down is disabled and shows the saved set containing the target tabs (the first saved set in insertion order); Remove Tab from Set... is enabled only when a target tab belongs to a saved set.
- Notifications confirm saved, created, loaded, added and removed tabs, naming the tab when a single tab changes and using singular wording for one file.
