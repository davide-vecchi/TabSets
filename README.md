# TabSets

IntelliJ IDEA plugin that saves, updates (overwrites) and loads named sets of open editor tabs.

## Features

- Save the current open tabs as a named tab set.
- Update an existing tab set by selecting it from a drop-down list; the file list is replaced in place with no duplicate entry.
- Load a saved tab set, restoring its files in order and selecting the recorded active file.
- Combined six-operation dialog in a two-column grid: Save current tabs, Update existing set, Open set, Add tab to existing set, Add tab to new set and Remove tab from set; the load-mode checkbox is inside the Open set card. Each menu entry opens the dialog with the operations compatible with it enabled (tab-target entries: Add to existing/new; Tools Save/Update/Load: Save/Update/Load; Remove tab from set: Remove only), with other radios disabled, and titled after that menu entry.
- Choose between additive and replacing (default) load modes; the choice is remembered across projects.
- `Add and Close Tab` button beside `Add` in the two add cards: performs the add and then closes the editor tabs of the files that were actually added (for any number of target tabs, up to all open tabs), using the IDE's normal unsaved-changes handling.
- `Remove and Close Tab` button beside `Remove` in the remove card: performs the remove and then closes the editor tabs of the files that were actually removed, using the IDE's normal unsaved-changes handling.
- Remove tab from set card: the `Tab set` drop-down is disabled and shows the saved set containing the target tabs (the first saved set in insertion order); `Remove Tab from Set...` is enabled only when a target tab belongs to a saved set.
- Per-project default selection: the dialog preselects the last used tab set in its drop-down lists; creating a set with `Add tab to new set` also remembers it.
- Editor tab context menu (`TabSets` submenu): Add Tab to Set..., Remove Tab from Set..., Add All Open Tabs to Set.... The add and remove actions act on the selected tabs when the context provides multiple files, otherwise on the right-clicked tab; the add entries open the shared dialog on the existing-set operation when at least one set is saved, otherwise on the new-set operation; every set choice is made in the shared dialog.
- Tools > TabSets also provides Save Set..., Update Set..., Load Set..., Add Active Tab to Set... and Add All Open Tabs to Set....
- Tab sets are stored per project in `.idea/tabsets.xml` and persist across IDE restarts.

## Usage

- `Tools > TabSets > Save Set...` (`Ctrl+Alt+Shift+S`) saves the current open tabs as a named set.
- `Tools > TabSets > Update Set...` (`Ctrl+Alt+Shift+U`) overwrites the file list of the selected existing set.
- `Tools > TabSets > Load Set...` (`Ctrl+Alt+Shift+L`) loads the selected set.
- `Tools > TabSets > Add Active Tab to Set...` opens the dialog to add the active tab to an existing set or to a new set.
- `Tools > TabSets > Add All Open Tabs to Set...` opens the dialog to add all currently open tabs to an existing set or to a new set.
- Right-click an editor tab and use `TabSets` to add it to a set (`Add Tab to Set...`), remove it from a saved set (`Remove Tab from Set...`), or add all open tabs to a set (`Add All Open Tabs to Set...`).
- In the add cards of the dialog, `Add and Close Tab` does the same as `Add` and then closes the editor tabs of the files that were actually added.

## Build

Gradle runs on Java 21 or newer. The 2026.3 platform libraries are compiled for Java 25, so the IntelliJ Platform Gradle Plugin
requests a Java 25 toolchain (auto-provisioned through the Foojay resolver if no local JDK 25 is found), while the plugin
classes target Java 21. Configuration cache is disabled because Gradle 9.9.2 fails to create its owner-only spool directories
on the `H:` drive.

```
gradlew.bat buildPlugin
gradlew.bat test
gradlew.bat verifyPlugin
```

Run the plugin in a sandbox IDE with `gradlew.bat runIde`.
