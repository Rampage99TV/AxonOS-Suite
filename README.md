# AxonOS-Suite

MultiLoader mod suite for **Minecraft 1.21.1** (Java 21, Official Mojang Mappings) on **NeoForge** and **Fabric**.

## Layout
| Project | Mod ID | Contents |
|---------|--------|----------|
| `:core:common` / `:core:neoforge` / `:core:fabric` | `axonos_core` | SDK: platform services, UI kit, config engine, networking |
| `:modules:<name>:common` / `:neoforge` / `:fabric` | `axonos_<name>` | Feature modules, depend on `axonos_core` |

- Shared versions live in the root `gradle.properties`; per-mod metadata in `core/gradle.properties` and `modules/<name>/gradle.properties`.
- The root `build.gradle` configures every `common` (NeoForm, vanilla classes), `neoforge` (ModDevGradle) and `fabric` (Loom) project; the per-project `build.gradle` files only declare dependencies.
- `settings.gradle` includes every platform folder that has a `build.gradle`.

## Build
```
./gradlew build
```
Jars end up in `<project>/build/libs/`, e.g. `core/neoforge/build/libs/axonos_core-neoforge-0.1.0.jar` and `core/fabric/build/libs/axonos_core-fabric-0.1.0.jar`.

Dev runs: `./gradlew :core:neoforge:runClient`, `./gradlew :modules:keybinds:fabric:runClient`, etc.

### Pick mods, versions and Minecraft versions (Windows)
Double-click `build.bat`, or run `.\build.ps1` in PowerShell, and answer the menu: mods, Minecraft versions,
loader, the version of each mod (Enter keeps the last one, `-` uses `gradle.properties`) and whether to skip tests.
The jars land in `dist\mc<version>\` (e.g. `dist\mc26.1\axonos_loot-fabric-mc26.1-0.2.0.jar`) and the folder opens.

The same choices as parameters: `.\build.ps1 -Mods loot,recipes -Mc 1.21.1,26.1 -Loader fabric -LootVersion 0.2.0`.
`.\build.ps1 -Last` repeats the last build without asking. The other version branches are built in worktrees in
`..\AxonOS-Suite-builds\`, so the branch you have checked out never changes; that branch is built as it is on disk.
The JDK each branch needs (`java_version`) is found among the installed ones or downloaded once into
`%LOCALAPPDATA%\AxonOS\jdks`. Versions typed here are build overrides: `gradle.properties` is not changed.

On GitHub: Actions > Build all versions > Run workflow has the same choices (tick the mods, type the Minecraft
versions, pick the loader, set versions); the jars are in the run's artifacts.

## Quality checks
`./gradlew build` also runs `qualityCheck` (lang keys, resource ids, mod metadata, module isolation, and links in Markdown).

**License:** All rights reserved. Third-party components remain subject to their respective licenses.
