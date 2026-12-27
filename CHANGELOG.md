<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# TabSets Changelog

## [Unreleased]

### Added

- Save, update (overwrite) and load named tab sets from the Tools menu.
- Additive and replacing (default) load modes, persisted as an application setting.
- Project-level storage in `.idea/tabsets.xml`.
- Per-project default selection: the dialog preselects the last existing tab set chosen from its drop-down lists.
- `TabSets` submenu in the editor tab context menu: Add Tab to Existing Tab Set..., Add Tab to New Tab Set..., Remove Tab from Existing Tab Set..., Add All Open Tabs to Existing Tab Set....
- Add All Open Tabs to Existing Tab Set... in the Tools > TabSets menu.
- Tab actions are selection-aware: they act on the context-selected tabs when the context provides multiple files, otherwise on the right-clicked tab.
- Combined six-operation dialog in a two-column grid: Save, Update, Load, Add tab to existing tab set, Add tab to new tab set and Remove tab from existing tab set; the Load checkbox is inside the Load card.
- Tools > TabSets: Add Active Tab to Existing Tab Set... and Add Active Tab to New Tab Set....
- All menu entries open the dialog with their compatible operations enabled (tab-target entries: Add to existing/new; Tools Save/Update/Load: Save/Update/Load; Remove tab from existing tab set: Remove only), with other radios disabled, and the dialog title matches the opening menu entry.
- Notifications confirm saved, created, loaded, added and removed tabs, naming the tab when a single tab changes and using singular wording for one file.
