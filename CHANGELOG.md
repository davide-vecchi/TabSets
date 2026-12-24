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
