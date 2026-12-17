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

**License:** All rights reserved. Third-party components remain subject to their respective licenses.
