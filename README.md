# TabSets

IntelliJ IDEA plugin that saves, updates (overwrites) and loads named sets of open editor tabs.

## Features

- Save the current open tabs as a named tab set.
- Update an existing tab set by selecting it from a drop-down list; the file list is replaced in place with no duplicate entry.
- Load a saved tab set, restoring its files in order and selecting the recorded active file.
- Choose between additive and replacing (default) load modes; the choice is remembered across projects.
- Tab sets are stored per project in `.idea/tabsets.xml` and persist across IDE restarts.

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
