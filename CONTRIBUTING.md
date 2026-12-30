# Contributing to TabSets

Thanks for your interest in TabSets. Contributions, bug reports and suggestions are welcome.

## Reporting bugs and suggesting features

Open an issue on the repository issue tracker. For a bug report, include the IDE name and build number, the steps to reproduce the problem, what you expected to happen, what happened instead, and any relevant notification text or screenshot.

## Making changes

1. Fork the repository and create a branch for your change.<br><br>
2. Keep each change focused on one fix or feature, and add or update tests for behavior changes when possible.<br><br>
3. Build and test locally before opening a pull request (see below).<br><br>
4. Open a pull request describing what changed and why.<br><br>

Using the same coding style and commit message conventions found in the first release's code and history is appreciated but not required, not in the slightest.

## Building and testing

TabSets is built with Gradle and the Gradle wrapper. Run these commands from the repository root on Windows:

```
gradlew.bat test
gradlew.bat buildPlugin
gradlew.bat verifyPlugin
```

`buildPlugin` writes the plugin ZIP to `build\distributions\TabSets-<version>.zip`; `verifyPlugin` checks the plugin against the configured IntelliJ Platform version. Building requires Java 21 or newer; the IntelliJ Platform Gradle Plugin requests the Java 25 toolchain needed by the 2026.3 platform libraries automatically. See the Build section of [README.md](README.md) for details, including signing.

## License

By contributing, you agree that your contributions are licensed under the MIT License (see [LICENSE](LICENSE)).
