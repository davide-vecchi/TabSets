# TabSets

IntelliJ IDEA plugin that saves, updates (overwrites) and loads named sets of open editor tabs.

## Features

- Save the current open tabs as a named tab set.
- Update an existing tab set by selecting it from a drop-down list; the file list is replaced in place with no duplicate entry.
- Load a saved tab set, restoring its files in order and selecting the recorded active file.
- Combined five-operation dialog in a two-column grid: Save current tabs, Update existing tab set, Load tab set, Add tab to existing tab set and Add tab to new tab set; the loading mode checkbox is inside the Load card. Each menu entry opens the dialog with the operations compatible with it enabled (tab-target entries: both Add tab operations; Tools Save/Update/Load: Save/Update/Load; Add All Open Tabs fallback: Save only), with other radios disabled, and titled after that menu entry.
- Choose between additive and replacing (default) load modes; the choice is remembered across projects.
- Current tab set: the last saved, updated, loaded or explicitly made current tab set is remembered per project.
- Editor tab context menu (`TabSets` submenu): Add Tab to Current Set, Add Tab to Set and Make Set Current..., Add Tab to New Tab Set..., Remove Tab from Current Set, Add All Open Tabs to Current Set. The add and remove actions act on the selected tabs when the context provides multiple files, otherwise on the right-clicked tab; when no current tab set exists, Add Tab to Current Set and Add All Open Tabs to Current Set open the shared dialog instead.
- Tools > TabSets also provides Save, Update, Load, Add Active Tab to Existing Tab Set..., Add Active Tab to New Tab Set... and Add All Open Tabs to Current Set.
- Tab sets are stored per project in `.idea/tabsets.xml` and persist across IDE restarts.

## Usage

- `Tools > TabSets > Save Tab Set...` (`Ctrl+Alt+Shift+S`) saves the current open tabs as a named tab set.
- `Tools > TabSets > Update Tab Set...` (`Ctrl+Alt+Shift+U`) overwrites the file list of the selected existing tab set.
- `Tools > TabSets > Load Tab Set...` (`Ctrl+Alt+Shift+L`) loads the selected tab set.
- `Tools > TabSets > Add Active Tab to Existing Tab Set...` appends the active tab to an existing tab set and makes it current.
- `Tools > TabSets > Add Active Tab to New Tab Set...` creates a new tab set with the active tab as its only file and makes it current.
- `Tools > TabSets > Add All Open Tabs to Current Set` appends all currently open tabs to the current tab set, or opens the dialog on Save when no current tab set exists.
- Right-click an editor tab and use `TabSets` to add or remove tabs from the current tab set, to add them to another existing set (which then becomes current) or to create a new set with them.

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
