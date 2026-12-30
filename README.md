# TabSets

IntelliJ IDEA plugin that saves, updates (overwrites) and opens named sets of open editor tabs.

## Features

- Save the current open tabs as a named tab set.<br><br>
- Update an existing tab set by selecting it from a drop-down list; the file list is replaced in place with no duplicate entry.<br><br>
- Open a saved tab set, restoring its files in order and selecting the recorded active file; in replacing mode, if open files have unsaved changes, the IDE asks whether to save them (Save All), discard them, or cancel before opening the set.<br><br>
- Many-to-many membership: a file may belong to several tab sets at once. Save and Update create overlapping sets as snapshots (Update replaces only the chosen set), Add operations only add the chosen tabs to the target set and never move them, and Remove affects only the chosen set, leaving the tabs' memberships in every other set intact.<br><br>
- Combined six-operation dialog in a two-column grid: Save current tabs, Update existing set, Open set, Add tab to existing set, Add tab to new set and Remove tab from set; the mode checkbox is inside the Open set card. Each menu entry opens the dialog with only its own compatible operations enabled (tab-target entries: Add to existing/new; Tools Save Set...: Save only; Tools Update Set...: Update only; Tools Open Set...: Open only; Remove tab from set: Remove only), with other radios disabled, and titled after that menu entry.<br><br>
- Choose between additive and replacing (default) open modes; the choice is remembered across projects when a set is opened and can be set either by the checkbox in the Open set dialog card or in the Settings page.<br><br>
- Add dialogs show the target tab name(s) above the operation radios (e.g. `Tab "File.java"`), and switching the add radio moves focus to the matching input: the tab set drop-down for `Add tab to existing set`, the name field for `Add tab to new set`.<br><br>
- `Add and Close Tab` button beside `Add` in the two add cards: performs the add and then closes the editor tabs of the files that were actually added (for any number of target tabs, up to all open tabs), using the IDE's normal unsaved-changes handling.<br><br>
- `Remove and Close Tab` button beside `Remove` in the remove card: performs the remove and then closes the editor tabs of the files that were actually removed, using the IDE's normal unsaved-changes handling.<br><br>
- Membership display setting (Settings > Tools > TabSets): choose `Tooltip only` (default), `Tab caption only` or `Both`. In tooltip mode every open tab whose file belongs to one or more sets shows `[Sets: A, B]` appended to its tooltip, listing all containing sets in insertion order (omitted when the file belongs to no set). In caption mode the tab caption uses the configurable caption format (default `{name} [{sets}]`), where `{name}` is the platform default tab title and `{sets}` is the comma-separated list of containing sets in insertion order; files in no set keep their normal caption and tooltip. The tooltip and captions are refreshed when sets or settings change.<br><br>
- Settings > Tools > TabSets page with Project Structure-like Sets management for the current project: a vertical list of the project's sets on the left and the details of the selected set on the right. Rename and delete sets; reorder the set's tabs with Move Up/Move Down buttons or drag-and-drop (multi-selected tabs move as a block); remove tabs from the selected set only; mark a tab as the file active on open (starred) with `Set as Active on Open` or clear it with `Clear "Set as Active on Open"` (the set button is enabled only when exactly one tab without the flag is selected, the clear button only when the flagged tab is selected); see which other sets contain a tab (`also in: ...`). Each tab shows its file name with the stored path indented on the line below. Tabs whose file no longer exists are marked with a red `(missing)` prepended to the file name, and `Remove Missing Files from Set...` lists them and asks for confirmation before removing them from the selected set in the working copy, refreshing the Selected tab set section automatically. Changes are held in a working copy and committed only on Apply/OK, while Cancel and Reset discard them. The page remembers the set selected when Apply or OK was last clicked and preselects it the next time the page is opened. The page also hosts the application-wide Membership display and Opening a set (replacing or additive) settings.<br><br>
- Add semantics: adding tabs is additive; adding tabs already in the target set is a no-op notification; when added tabs belong to other sets too, the notification reports their existing memberships, so overlaps are never hidden.<br><br>
- `Add All Open Tabs to Set...` adds every open tab to the target set: tabs already present stay unchanged, tabs from other sets gain the target membership too (mixed source sets are not a conflict), and the notification reports the added, already-present and skipped counts.<br><br>
- `Close All Tabs of a Set...`: opens a dialog with a drop-down of saved sets (the dialog itself is the confirmation with `Close`/`Cancel`, no `Don't ask again`; the last used set is preselected and the saved sets are listed in insertion order). On confirmation it closes every currently open editor tab whose file belongs to the chosen set (case-insensitive stored-path matching, including split windows), ignores stored paths not currently open, keeps the saved set data unchanged and relies on the IDE's normal unsaved-changes prompts. Enabled only when at least one set is saved.<br><br>
- Remove tab from set: the editor tab `TabSets` submenu contains a `Remove Tab from Set` submenu with one entry showing only the set name (e.g. `Work`) per saved set containing any context tab, in insertion order (a disabled `Remove Tab from Set...` placeholder appears when none contains them); each entry opens the dialog fixed to that set, showing the set name in the disabled drop-down, and removal affects only that set. `Tools > TabSets` offers the matching `Remove Active Tab from Set` submenu for the active tab.<br><br>
- Per-project default selection: the dialog preselects the last used tab set in its drop-down lists; creating a set with `Add tab to new set` also remembers it.<br><br>
- Editor tab context menu (`TabSets` submenu): Add Tab to Set..., Remove Tab from Set submenu, Add All Open Tabs to Set..., Close All Tabs of a Set..., then a separator and the tab-agnostic Save Set..., Update Set... and Open Set... entries. The add and remove actions act on the selected tabs when the context provides multiple files, otherwise on the right-clicked tab; the remove submenu lists the union of all sets containing any selected tab in insertion order, and the remove dialog targets all selected tabs while removing only those present in the chosen set; the add entries open the shared dialog on the existing-set operation when at least one set is saved, otherwise on the new-set operation; every set choice is made in the shared dialog.<br><br>
- Tools > TabSets provides Save Set..., Update Set..., Open Set..., Add All Open Tabs to Set..., Close All Tabs of a Set..., then after a separator Add Active Tab to Set... and the Remove Active Tab from Set submenu: one entry showing only the set name (e.g. `Work`) per saved set containing the active tab, in insertion order (a disabled `Remove Active Tab from Set...` placeholder appears when none contains it); each entry opens the remove dialog fixed to that set, and removal affects only that set.<br><br>
- Tab sets are stored per project in `.idea/tabsets.xml` and persist across IDE restarts.<br><br>

## Usage

- `Tools > TabSets > Save Set...` (`Ctrl+Alt+Shift+S`) saves the current open tabs as a named set.<br><br>
- `Tools > TabSets > Update Set...` (`Ctrl+Alt+Shift+U`) overwrites the file list of the selected existing set.<br><br>
- `Tools > TabSets > Open Set...` (`Ctrl+Alt+Shift+L`) opens the selected set.<br><br>
- `Tools > TabSets > Close All Tabs of a Set...` (also in the editor tab `TabSets` submenu) opens a chooser dialog for one saved set and closes all currently open editor tabs whose files belong to that set, keeping the set saved.<br><br>
- `Tools > TabSets > Add All Open Tabs to Set...` opens the dialog to add all currently open tabs to an existing set or to a new set.<br><br>
- `Tools > TabSets > Add Active Tab to Set...` opens the dialog to add the active tab to an existing set or to a new set.<br><br>
- `Tools > TabSets > Remove Active Tab from Set > <set name>` removes the active tab from that saved set; removing from one set leaves its memberships in other sets intact.<br><br>
- Right-click an editor tab and use `TabSets` to add it to a set (`Add Tab to Set...`), remove it from a saved set (`Remove Tab from Set > <set name>`), add all open tabs to a set (`Add All Open Tabs to Set...`), or close all open tabs of a saved set (`Close All Tabs of a Set...`). Removing a tab from one set leaves its memberships in other sets intact. After a separator, the same submenu continues with the tab-agnostic `Save Set...`, `Update Set...` and `Open Set...` entries.<br><br>
- Hover over an editor tab to see the sets containing its file in the tooltip as `[Sets: A, B]` (omitted when none), or show the membership in the tab caption from `Settings > Tools > TabSets` (`Membership display` and `Caption format`).<br><br>
- In the add cards of the dialog, `Add and Close Tab` does the same as `Add` and then closes the editor tabs of the files that were actually added.<br><br>
- `Settings > Tools > TabSets` manages the current project's tab sets: select a set on the left to see its tabs on the right, rename or delete the set, remove or reorder its tabs (buttons or drag-and-drop), mark the file active on open with `Set as Active on Open` (enabled only for a single selected tab without the flag) or clear it with `Clear "Set as Active on Open"` (enabled only when the flagged tab is selected), and click Apply or OK to commit (Cancel/Reset discard). Tabs with a missing file show a red `(missing)` prefix; when the selected set has missing files, `Remove Missing Files from Set...` lists them and asks for confirmation before removing them (applied like other page edits on Apply/OK). The same page sets the Membership display mode and caption format and the Opening a set mode.<br><br>

## Installation

Once published, install TabSets from JetBrains Marketplace: `Settings | Plugins | Marketplace`, search for `TabSets`, and click `Install`.

To install a local build, run `gradlew.bat buildPlugin` and use `Settings | Plugins | Install Plugin from Disk` with `build\distributions\TabSets-<version>.zip` (or the signed `TabSets-<version>-signed.zip` produced by `gradlew.bat signPlugin`).

## Compatibility

Requires IntelliJ IDEA 2026.3 or newer (build 263 or later). There is no upper build limit, so later IDE builds are accepted. The plugin depends only on the `com.intellij.modules.platform` module.

## Build

Gradle runs on Java 21 or newer. The 2026.3 platform libraries are compiled for Java 25, so the IntelliJ Platform Gradle Plugin
requests a Java 25 toolchain (auto-provisioned through the Foojay resolver if no local JDK 25 is found), while the plugin
classes target Java 21. Configuration cache is disabled because Gradle 9.9.2 fails to create its owner-only spool directories
on the `H:` drive.

```
gradlew.bat buildPlugin
gradlew.bat signPlugin
gradlew.bat verifyPluginSignature
gradlew.bat test
gradlew.bat verifyPlugin
```

`buildPlugin` writes the unsigned plugin ZIP to `build\distributions\TabSets-<version>.zip`. `signPlugin` signs it and
writes `build\distributions\TabSets-<version>-signed.zip`; it reads the certificate chain and private key from the
`CERTIFICATE_CHAIN`, `PRIVATE_KEY` and `PRIVATE_KEY_PASSWORD` environment variables (PEM content, or Base64-encoded
single-line values for `signPlugin`). `verifyPluginSignature` checks the signature of the signed ZIP and requires raw PEM content in `CERTIFICATE_CHAIN`. Never commit the keys or passwords.

Run the plugin in a sandbox IDE with `gradlew.bat runIde`.

## Contributing

Contributions, bug reports and suggestions are welcome; see [CONTRIBUTING.md](CONTRIBUTING.md).

## License

MIT License. Copyright (c) 2026 Davide Vecchi. See [LICENSE](LICENSE).
