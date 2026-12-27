# TabSets

IntelliJ IDEA plugin that saves, updates (overwrites) and loads named sets of open editor tabs.

## Features

- Save the current open tabs as a named tab set.
- Update an existing tab set by selecting it from a drop-down list; the file list is replaced in place with no duplicate entry.
- Load a saved tab set, restoring its files in order and selecting the recorded active file.
- Combined six-operation dialog in a two-column grid: Save current tabs, Update existing tab set, Load tab set, Add tab to existing tab set, Add tab to new tab set and Remove tab from existing tab set; the loading mode checkbox is inside the Load card. Each menu entry opens the dialog with the operations compatible with it enabled (tab-target entries: Add to existing/new; Tools Save/Update/Load: Save/Update/Load; Remove tab from existing tab set: Remove only), with other radios disabled, and titled after that menu entry.
- Choose between additive and replacing (default) load modes; the choice is remembered across projects.
- Per-project default selection: the dialog preselects the last existing tab set chosen from its drop-down lists.
- Editor tab context menu (`TabSets` submenu): Add Tab to Existing Tab Set..., Add Tab to New Tab Set..., Remove Tab from Existing Tab Set..., Add All Open Tabs to Existing Tab Set.... The add and remove actions act on the selected tabs when the context provides multiple files, otherwise on the right-clicked tab; every set choice is made in the shared dialog.
- Tools > TabSets also provides Save, Update, Load, Add Active Tab to Existing Tab Set..., Add Active Tab to New Tab Set... and Add All Open Tabs to Existing Tab Set....
- Tab sets are stored per project in `.idea/tabsets.xml` and persist across IDE restarts.

## Usage

- `Tools > TabSets > Save Tab Set...` (`Ctrl+Alt+Shift+S`) saves the current open tabs as a named tab set.
- `Tools > TabSets > Update Tab Set...` (`Ctrl+Alt+Shift+U`) overwrites the file list of the selected existing tab set.
- `Tools > TabSets > Load Tab Set...` (`Ctrl+Alt+Shift+L`) loads the selected tab set.
- `Tools > TabSets > Add Active Tab to Existing Tab Set...` appends the active tab to the chosen existing tab set.
- `Tools > TabSets > Add Active Tab to New Tab Set...` creates a new tab set with the active tab as its only file.
- `Tools > TabSets > Add All Open Tabs to Existing Tab Set...` opens the dialog on Add tab to existing tab set to append all currently open tabs to the chosen existing tab set.
- Right-click an editor tab and use `TabSets` to add it to an existing tab set, create a new set with it, remove it from an existing tab set, or add all open tabs to an existing tab set.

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
