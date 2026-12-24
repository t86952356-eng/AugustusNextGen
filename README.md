# AugustusNextGen

The **Augustus** client reborn: a Fabric client mod for **Minecraft 1.21.11**.

This project ports the Augustus 1.8.9 feature set (NewGUI menu, Rotation,
PlaceBlock, Clicker, Switch, Scaffold, ...) onto the modern Fabric toolchain —
same logic, modern APIs.

## Requirements

- Minecraft **1.21.11**
- Fabric Loader **≥ 0.20.1**
- Fabric API **0.141.7+1.21.11**
- Java **21**

## Building

Cloud builds only (GitHub Actions) — every push to `main` builds the mod,
every tag `v*` publishes a GitHub Release with the jar, changelog and source
zip. See `SKILL.md` for the full workflow.

## Layout

- `src/main` — environment-independent code (entrypoint `AugustusNextGen`)
- `src/client` — client-only code (entrypoint `AugustusNextGenClient`,
  NewGUI and all gameplay systems live here)
