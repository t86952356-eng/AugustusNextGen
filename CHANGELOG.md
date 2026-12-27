# AugustusNextGen — Release Changelog

## v0.3.0 — Scaffold: the Augustus bridging core ported to 1.21.11

Phase 4 opened: the 1.8.9 `modules/world/Scaffold` (4,240 lines, ~140
settings in 19 groups) was ported with its behavior chain onto the
AugustusNextGen architecture, as the first full module port measured
against the reference.

**Rotation system (highest review priority)**:
- Added `RotationUtil` — the reference angle math: `updateAngle`,
  shortest-delta stepping, `getRotationsToPos`, `isNearCardinalYaw`,
  accelerated yaw/pitch stepping, `stepYawWithGcd`, and the
  mouse-sensitivity GCD grid (`applyGcdFix/applyYawGcd/applyPitchGcd`).
  Verified against the decompiled 1.21.11 `MouseHandler.turnPlayer` +
  `Entity.turn` (smallest step = `0.15 * (sens*0.6+0.2)^3 * 8`, the same
  grid as 1.8.9). The reference's shipped default
  (`mouseSensMode="Advanced"` with `framesPerTick` never written = 0)
  degenerates to the wrapped-delta rounded form — that effective behavior
  is what was ported.
- `RotationController` gained the reference `holdTicks` (keep the last
  server rotation for N ticks after the owner stops requesting it).
  The instant real-rotation restore was verified to match the reference
  default (`SmoothBackRotate="None"`); the smooth-back modes stay
  unavailable until the RotationHandler module is ported.
- Added `RayCastUtil` — reference block+entity raytrace from the eyes at
  arbitrary angles (entity half intersects current bounding boxes; the
  reference's predicted-position entity check is a documented difference).

**Block placement**:
- Added `BlockUtil` (isSolidBlock/isWalkableBlock/hasCollisionBox/
  isValidScaffoldBlock with the 1.8.9 id blacklist translated to modern
  registry families) and `PlayerUtil` (canPlaceBlockAt/canPlaceHeldItemAt
  MouseOver/predictPlayerPosition bridge to the ported
  EntityMovementPredictor).
- Scaffold places through vanilla `MultiPlayerGameMode.useItemOn` (the
  modern onPlayerRightClick) from its own raytraced target, with vanilla
  clicks suppressed via the new `MinecraftMixin` (startUseItem/
  startAttack) while the module is active — the modern equivalent of the
  reference EventClick cancel + blockAllClicks.
- `BridgeClickController` ported 1:1 (CPS/DCPS accumulators, one-click,
  delay-click prediction, edge click pause); the EventClick plumbing
  collapses into the placement condition (documented).

**Movement / input**:
- The 16 reference events collapse into three hooks (onTick pipeline,
  onRotationApplied placement, and the input bridges) — documented in
  the module header. Sneak forcing rides `player.input.keyPresses`
  (drives the sneak packets, pose, edge protection and slowdown);
  `PlayerInputBridge` carries the reference EventMoveInput semantics
  (forced sneak/jump three-state, SneakSlowDown multiplier, movement
  stops). SafeWalk/RemoveSneakStop force `Player.isStayingOnGroundSurface`
  through `PlayerMixin` — the modern sneak edge-clip gate (verified in
  decompiled `Player.maybeBackOffFromEdge`). Sprint modes ride a new
  `aiStep` RETURN injection (force/suppress after vanilla's decision).
- Tower modes (Intave1/Intave2/NCP/NCPFast/Verus/ConstantMotion/Jump/
  Watchdog) ported to `setDeltaMovement`/`jumpFromGround`.
- Moonwalk core (wideness/middle/min-ticks/direction-change delay),
  strafe offsets, strict yaw, improve, flick modes, pitch search with
  selection modes, recycle, extra block search, expand path, block
  clutch states, and the full sneak interval system are ported.

**Honest parity findings (documented in code)**:
- The reference `Intave14TimeBlockPlaceCheck` never writes its history
  state, so its placement deficit is always 0 on the shipped client —
  the port reproduces that effective behavior instead of silently
  "fixing" it.
- `keepRotationsAfterModuleDisable` is inert in the reference (rolled on
  enable, never read) — ported identically.

**Deferred subsystems (settings present, mechanism deferred)**:
- Timer/TimerDrop/TimerSpeed: needs a `DeltaTracker$Timer` mixin (no
  public timer-speed equivalent in 1.21.11);
- JumpSprint omni-directional jump boost: modern `jumpFromGround` boosts
  only along the yaw axis; the reference's ±45/±180 boost directions
  need a `LivingEntity.jumpFromGround` mixin;
- HideSneakAnimation (eye-height override), ESP world render, the
  BlockCount HUD, and the blur/shadow visuals settings.
- FastBridge/TellyBridge/SameY jump state machines are partially ported
  (state bookkeeping + input jumps); their full motion behaviors are the
  next checkpoint.

**Verification status**: local `./gradlew build` green (remapJar
included). No FCL/in-game acceptance yet — cloud build + release follow;
report actual bridging behavior (rotation smoothness, placement
consistency, sneak/edge behavior) from the device.

## v0.2.9 — Movement prediction, rotation input, and persistence checkpoint

- Added side-effect-free MoveFix movement prediction and shared player/mouse
  rotation integration, including sneak-aware input correction and movement
  packet tracking. The old KeyboardInput mixin is replaced by the player/mouse
  mixins.
- Added client JSON persistence for module enabled states and settings, with
  autosave on changes and a save during client shutdown.
- Wired MoveFix modes into BowAimbot and KillAura, preserved zero-input vanilla
  auto-jump state, and added the melee swing after the attack interaction.
- Corrected bow spawn/motion and water handling, and aligned arrow hit testing
  with vanilla's direct-box, time-dependent margin, and block fallback paths.
- **Keybind status**: RShift remains registered to open NewGUI. Per-module
  toggle hotkeys (the module key code / ToggleUtil path) are not implemented in
  this checkpoint; the KeybindSetting UI and persistence alone do not toggle a
  module.
- **Verification status**: the local full build and isolated movement,
  rotation, projectile differential, and configuration round-trip checks passed.
  FCL/in-game gameplay acceptance and the tag-driven cloud build remain separate
  release checks.

## v0.2.8 — Log-driven BowAimbot repair and KillAura integration

- The supplied FCL log showed that BowAimbot was enabled and its tick ran, but
  it stopped at the GUI and ammunition gates before target acquisition or
  rotation. There was no module-tick or rotation-dispatch exception in that log.
- Aiming and rotation no longer depend on successful ammunition detection.
  AutoShoot still requires supported ammunition and a real bow charge.
- Inventory detection now uses the 1.21.11 inventory predicate and main-item
  list plus hand checks, with an inventory diagnostic at module enable.
- Enabling BowAimbot from NewGUI closes that screen so gameplay input is not
  blocked by the menu.
- Added a compact `KillAura` module and its `HysteresisRangeTracker` helper.
  Both are registered in `ClientManagers`, receive world resets, and share the
  existing target filters, rotation engine, and rotation arbiter. KillAura uses
  rotation priority 3; BowAimbot uses 4 when both are enabled.
- **Verification status**: this is a compile/release checkpoint, not an FCL
  device-acceptance or full legacy-parity claim. Test target acquisition,
  rotation packets, bow release, and melee attacks on the device.

## v0.2.7 — FCL touch-use repair for BowAimbot

- Added native right-mouse polling as a fallback when FCL touch controls do
  not update Minecraft's `keyUse` state.
- If vanilla does not start the bow from the touch event, BowAimbot makes at
  most three spaced use requests per press. Releasing Use rearms the request;
  AutoShoot still requires an actual bow charge and never fires from a
  synthetic charge state.
- Supports bow use from either hand and treats the early `ticksUsingItem`
  state as active while entity flags synchronize.
- Blocked-state logs now identify the exact missing condition (screen, bow,
  ammunition, Use/right mouse, or delayed use state).
- **Verification status**: compile verification is separate from FCL device
  acceptance. Test with the touch Use button held, then send the `[BowAimbot]`
  log lines and whether an arrow was released.

## v0.2.6 — BowAimbot runtime and packet-order repair checkpoint

- Repaired BowAimbot activation so target acquisition and rotation requests can
  proceed when the Use key is held even if the client has not yet synchronized
  `isUsingItem()`. AutoShoot still requires an actual bow charge.
- Added bow support for either hand and for every projectile supported by the
  bow. New-mode trajectory previews use full charge only while no real bow
  charge is active; they do not bypass the AutoShoot charge requirement.
- Isolated entity-prediction failures so one bad entity cannot prevent module
  ticks or rotation dispatch. Prediction now handles missing movement-speed
  attributes and absent input key state safely.
- Fixed AutoShoot packet ordering: the release request is deferred until after
  the current rotation packet is sent, through `Module.onRotationApplied()`.
- Repaired NewGUI mouse-context and slider hit-testing, and added throttled
  BowAimbot enable/target/rotation/blocked-state diagnostics to the client log.
- **Verification status**: the GitHub Actions build is the compile/release gate.
  This is not an FCL gameplay acceptance claim; test target acquisition,
  rotation packets, bow charge/release, and MoveFix on the device and report
  the concrete log/state result.

## v0.2.5 — BowAimbot modern-functional test module

- Added a Minecraft 1.21.11 `BowAimbot` module draft with Old/New modes,
  FOV and target filters, target prediction, arrow trajectory search,
  AutoShoot, MoveFix, rotation requests, and world/player reset hooks.
- Added supporting target selection, priority/sorting, rotation arbitration,
  entity classification, bow projectile simulation, and trajectory helpers.
  Modern `Mob`/`Monster`/`Npc`/`AbstractVillager` classification excludes
  Villager and WanderingTrader from mob targets; vanilla teams provide the
  Teammate filter. Friend and AntiBot filters are omitted from the combat
  preset because their gameplay modules are not included in this build.
- Fixed the active-use-item check, movement input hook, rotation continuity
  and release, low-charge arrow simulation, `TargetSortMode.displayNames()`,
  and default MoveFix sector matrices. The numerical MoveFix comparison passed
  2,172 reference cases; this is not a game/runtime parity test.
- **Scope remains incomplete**: `RotationEngine` is compact functional steering,
  not the full Noise3 Advanced simulator; the projectile simulator is bow-only,
  not a complete legacy multi-projectile port; and the remaining Phase 3
  utilities are not implemented. Unsupported module-specific filters are omitted
  rather than presented as working. This is a test module, not a semantic-parity
  claim.
- **Testing required**: delete the old AugustusNextGen jar, install this one,
  and test bow charge/release, target filters, rotations, and movement in game
  or FCL. Report concrete failures. The GitHub Actions build for this tag is the
  release gate; no client/FCL acceptance is claimed.

## v0.2.4 — Phase 3 simulated entity checkpoint

- Added modern Minecraft 1.21.11 counterparts for `SimulatedPlayerEntity` and
  `SimulatedTargetEntity`, including the new `LocalPlayer` constructor and
  `LivingEntity` type, level, and equipment APIs.
- **Scope note**: this is a Phase 3 checkpoint release, not completion of
  Phase 3. The inventory is 133/189 counterparts present with 56 missing.
  Integration, semantic review, and FCL device validation remain pending. No
  behavioral parity or device-acceptance claim is made.
- **Verification**: the GitHub Actions build for this tag is the release gate
  for the jar, source archive, and changelog assets.

## v0.2.3 — Phase 3 utility and prediction checkpoint

- Added the external entity-prediction state/history/snapshot layer and a
  modernized entity-movement predictor for Minecraft 1.21.11, including modern
  input, collision, block-friction, and packet-position APIs.
- Added modern counterparts for `MoveUtil`, `PlayerInputPredictor`,
  `ServerEntityPositionTracker`, `ContainerSlotQuery`, and
  `BezierRotationStepper`, plus supporting collision and movement-event code.
- Added the Augustus OGG sound resources and RenderSystem shader resources.
  The rotation-pattern loader now handles missing optional pattern resources
  without a null-stream crash.
- **Scope note**: this is a Phase 3 checkpoint release, not completion of
  Phase 3. Fifty-eight reference utility files and packet-listener,
  rotation-manager, and device integration work remain pending. No behavioral
  parity claim is made.
- **Verification**: the local `compileClientJava` check is green. Distributable
  release assets are produced by the GitHub Actions build for this tag.

## v0.2.2 — Vanilla font + crash-free NewGUI rendering

- **Fixed the FCL crash when opening the NewGUI (RShift)**: the old custom
  font code reflected on the private `Minecraft.fontManager` field, which does
  not exist after Loom remapping (`NoSuchFieldException: fontManager`), and the
  resulting null font crashed the game (`NullPointerException` in
  `CustomFontUtil.getStringWidth`). **All text now uses Minecraft's built-in
  font**, scaled to the original NewGUI sizes (13-32). The Product Sans /
  Consolas TTFs, their font JSON files and `ClientFonts` are removed.
- **Rewrote `RenderUtil` without any reflection**: rounded rects, outlines and
  gradients are drawn with public `GuiGraphics` calls (`fill`,
  `enableScissor`/`disableScissor`). The old code reflected on the private
  `guiRenderState`/`scissorStack` fields, which also broke after remapping
  (`NoSuchFieldException: guiRenderState`) and left the custom geometry
  undrawn. Vanilla now handles blending, pose transforms and clipping.
- **Fixed the panel clipping rectangle**: `GuiGraphics.enableScissor`
  transforms the rectangle by the *current pose*, so `NewGuiScreen` now passes
  local panel coordinates instead of pre-transformed screen coordinates (the
  pose was being applied twice).
- **Fixed mixed font sizes**: `NewGuiFonts` no longer shares one mutable font
  instance, so keeping e.g. a size-20 and a size-15 reference at the same time
  no longer resizes both of them.
- Fully transparent text is no longer drawn (vanilla would render it opaque).
- **Testing**: install this jar only after deleting every older
  `AugustusNextGen` file from the mods folder, then open the menu with
  **RShift**. FCL (Android) device test is the remaining acceptance step —
  report any bug.

## v0.2.1 — FCL compatibility fix

- **Fixed a launch crash on FCL (Fabric Loader 0.19.5)**: `fabric.mod.json`
  required `fabricloader >=0.20.1` (copied from the example-mod template)
  while Fabric API itself only needs `>=0.17.3`. The dependency floor is now
  `>=0.17.3`, which the loader shipped with FCL satisfies.
- Install **this** jar only and delete every older `AugustusNextGen` file
  from the mods folder (the v0.1.0/v0.2.0 jars carry the bad requirement).

## v0.2.0 — Phase 2: NewGUI main menu (RShift)

- **NewGUI ported from Augustus (as-is, experimental)**: all 22 files of the
  Rise-style click menu (`clickgui/newgui`) now run on Minecraft 1.21.11 —
  panel layout, categories, search, theme presets, module rows and every
  value component (boolean, number, range, color picker, mode, multi-mode,
  text, keybind).
- **Opened with RShift** (Fabric KeyMapping, category registered under the
  mod id); closing the screen toggles the module off on the next tick.
- **Lean module framework**: `Module` / `ModuleManager` / `Categorys` /
  `ClientManagers` (toggle state + listeners + tick dispatch) and the lean
  settings core (`Setting`, `SettingGroup`, all value types) with the exact
  API surface the menu uses.
- **Custom fonts**: Product Sans / Consolas TTFs shipped as vanilla font
  definition files (`assets/augustusnextgen/font/*.json`, type `ttf`),
  rendered through a `Font` wrapper with the original size switching (13-32).
- **New render layer**: `RenderUtil` submits rounded rects, outlines and
  gradients through the vanilla `GuiRenderState` pipeline (quad geometry,
  pose snapshots, scissor integration) — no fixed-function GL, GL4ES safe.
- **Input bridge**: the components keep the legacy LWJGL2 key codes they
  were written for; `NewGuiScreen` translates GLFW events (key/char/mouse)
  into that space, and the wheel is fed through `MouseWheelTracker`.
- **Verified**: local full build green (JDK 25), GitHub Actions build green
  on `main` and on the tag; release assets: `AugustusNextGen-0.2.0.jar`,
  source zip, this changelog.
- **Not yet tested in game**: needs an FCL (Android) trial — fonts, screen
  input and the RShift toggle are the areas to check first.
- **Next**: Phase 3 — core systems (Rotation, place-block, clicker, switch,
  TargetUtil/MoveUtil and every other utility package), Phase 4 — full
  Scaffold.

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
