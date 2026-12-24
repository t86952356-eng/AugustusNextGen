# AugustusNextGen — Release Changelog

## v0.1.0 — Fabric mod skeleton (Minecraft 1.21.11)

- **New project**: AugustusNextGen — the Augustus client reborn as a Fabric
  client mod for Minecraft **1.21.11** (the last obfuscated Minecraft
  version).
- **Toolchain** (verified against fabricmc.net/develop and the official
  fabric-example-mod `1.21.11` branch): Gradle 9.9.4 wrapper, Fabric Loom
  `net.fabricmc.fabric-loom-remap` 1.20-SNAPSHOT, official Mojang mappings,
  Java 21 bytecode, Fabric Loader 0.20.1, Fabric API 0.141.7+1.21.11.
- **Project structure**: split source sets (`src/main` common + `src/client`
  client-only), entrypoints `main`/`client`, mod id `augustusnextgen`.
- **Cloud build**: GitHub Actions workflow builds on every push, validates
  the Gradle wrapper, and publishes a GitHub Release (jar + CHANGELOG +
  source zip) automatically for every `v*` tag.
- **Next**: NewGUI as the main menu (RShift), then extraction of the Augustus
  core systems (Rotation, PlaceBlock, Clicker, Switch, ...) and the full
  Scaffold module.
