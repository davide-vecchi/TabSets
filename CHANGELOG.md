<!-- Keep a Changelog guide -> https://keepachangelog.com -->

# TabSets Changelog

## [Unreleased]

### Added

- Save, update (overwrite) and load named tab sets from the Tools menu.
- Additive and replacing (default) load modes, persisted as an application setting.
- Project-level storage in `.idea/tabsets.xml`.
- Current tab set concept: the last saved, updated, loaded or explicitly made current tab set is remembered per project.
- `TabSets` submenu in the editor tab context menu: Add Tab to Current Set, Add Tab to Set and Make Set Current..., Remove Tab from Current Set, Add All Open Tabs to Current Set.
- Add All Open Tabs to Current Set in the Tools > TabSets menu.
- Tab actions are selection-aware: they act on the context-selected tabs when the context provides multiple files, otherwise on the right-clicked tab.
- Combined dialog extended to five operations in a two-column grid: Add tab to existing tab set and Add tab to new tab set are available alongside Save, Update and Load; the Load checkbox is inside the Load card.
- Tools > TabSets: Add Active Tab to Existing Tab Set... and Add Active Tab to New Tab Set....
- Editor tab context menu: Add Tab to New Tab Set...; Add Tab to Current Set and Add All Open Tabs to Current Set fall back to the shared dialog when no current tab set exists.
- Specific-operation menu entries (editor tab actions and the new Tools active-tab entries) open the dialog locked to their operation, with all other radios disabled, and the dialog title matches the menu entry that opened it; the Tools Save, Update and Load entries keep the switchable combined dialog with titles matching their menu entries.
