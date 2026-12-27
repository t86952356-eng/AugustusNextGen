# AugustusNextGen — Project Skill File (AI Instructions)

> This is the single source of truth for the project. **Any AI working on this repository
> must read this file completely before starting any task**, and **must update it at the end
> of every task**, so the next AI can continue exactly where the previous one stopped.
>
> Language rule: everything written inside the files of this repository is in English;
> chat replies to the user in Arabic.

---

## Section 1 — Project Information

| Field | Value |
| --- | --- |
| Project name | **AugustusNextGen** — the Augustus client reborn as a Fabric mod |
| Minecraft version | **1.21.11** (the last obfuscated Minecraft version; Java 21) |
| Project type | **Fabric client mod** — loaded from `mods/` by Fabric Loader; it is *not* a launcher "version" pair like Augustus (no `OpenAugustus.json`; metadata lives in `fabric.mod.json` inside the jar) |
| Origin | Logic extracted from **Augustus 1.8.9** (`github.com/t86952356-eng/Augustus`) — same features and behavior, rewritten for modern Minecraft/Fabric APIs |
| Target environment | **Fold Craft Launcher (FCL) on Android** (user-confirmed, same workflow as Augustus) — test results come from the device |
| Build system | Gradle **9.9.4** wrapper + Fabric Loom (`net.fabricmc.fabric-loom-remap`); Gradle runs on JDK 25, code compiles with `--release 21` |
| Mappings | **Official Mojang mappings** (`loom.officialMojangMappings()`) — chosen because Yarn ends at 1.21.11 and Mojang names are much closer to Augustus's deobfuscated 1.8.9 source than Yarn names |
| Release deliverables | mod jar, `CHANGELOG.md` (English), source zip — published automatically by CI on every `v*` tag |
| Repository | `github.com/t86952356-eng/AugustusNextGen`, branch `main` = source of truth |

The mod id is `augustusnextgen`; the root package is `net.augustusnextgen`.

---

## Section 2 — Fixed Rules (apply to EVERY task)

1. **GitHub direct**: all modifications are made directly on this repository,
   `main` branch. GitHub is the source of truth.
2. **Cloud builds only**: the distributable jar is built by GitHub Actions,
   never locally.
3. **Release contents**: after completing a modification task and its green
   cloud build, publish a GitHub Release (annotated tag `vX.Y.Z`) containing:
   - a simple changelog in English (also uploaded as `CHANGELOG.md`),
   - the built mod jar,
   - the source as a zip.
   (No launcher version json — that concept belongs to the old 1.8.9
   launcher-version project, not to a Fabric mod.)
4. **Review this file** at the start of every task.
5. **Update this file** at the end of every task.
6. **Languages**: all notes and written text in files are in English; chat
   replies to the user are in Arabic.
7. **Verification feedback**: a change can be programmatically successful but
   visually or practically broken. The user tests on the real device and
   reports such issues; when told, replace the outdated information in this
   file with the corrected information. **If the user does not report a
   problem, consider that change successful.**
8. **Rule additions**: the user may add a new fixed rule or text to a section
   at any time. When told ("add fixed info" / "add this to section X"), add it
   exactly where instructed.

---

## Section 3 — Cloud Build on GitHub (how to build)

Workflow: `.github/workflows/build.yml`.

- **Triggers**: every push to `main`, every tag `v*`, and manual
  `workflow_dispatch`.
- **Steps**: checkout → Gradle wrapper validation → setup JDK 25 (Microsoft
  build, runs Gradle; the jar itself targets Java 21) → `./gradlew build` →
  upload `build/libs/` as artifact. On `v*` tags an extra step assembles
  `release/` (mod jar without `-sources`, `CHANGELOG.md`, source zip via
  `git archive`) and publishes the GitHub Release with
  `softprops/action-gh-release` named `AugustusNextGen <tag>`.

**Test build (before tagging)** — GitHub REST + the PAT from
`~/.git-credentials` (credential helper `store` in the sandbox; never commit
the PAT):

```bash
TOKEN=$(grep -o 'ghp_[A-Za-z0-9]*' ~/.git-credentials | head -1)
# dispatch a run on main
curl -s -o /dev/null -w "%{http_code}\n" -X POST \
  "https://api.github.com/repos/t86952356-eng/AugustusNextGen/actions/workflows/build.yml/dispatches" \
  -H "Authorization: token $TOKEN" -H "Accept: application/vnd.github+json" \
  -d '{"ref":"main"}'
# list runs (the run object is TOP-LEVEL in the response, not under "run")
curl -s "https://api.github.com/repos/t86952356-eng/AugustusNextGen/actions/runs?branch=main&per_page=3" \
  -H "Authorization: token $TOKEN"
# poll one run until status=completed, then read conclusion
curl -s "https://api.github.com/repos/t86952356-eng/AugustusNextGen/actions/runs/<id>" \
  -H "Authorization: token $TOKEN"
# failed run: /jobs and /actions/runs/<id>/logs (zip) contain the compiler output
```

**Release**: push an annotated tag → the same workflow builds and publishes
the Release. Verify the assets (`/releases?per_page=1`) and PATCH the release
name if needed. `gh` CLI is NOT installed — use curl + REST only.

**Standing user instruction**: after completing a task, publish its Release;
do not leave a verified checkpoint only on `main`. Confirm the version number
when a new release is requested.

---

## Section 4 — Toolchain notes (Minecraft 1.21.11 / Fabric)

Pins (verified December 2026 against fabricmc.net/develop and the official
`FabricMC/fabric-example-mod` branch `1.21.11`):

| Component | Version | Where |
| --- | --- | --- |
| Minecraft | 1.21.11 | `gradle.properties` |
| Java (bytecode) | 21 (`options.release = 21`) | `build.gradle` |
| Gradle wrapper | 9.9.4 | `gradle/wrapper/gradle-wrapper.properties` |
| Loom plugin id | `net.fabricmc.fabric-loom-remap` | `build.gradle` |
| Loom version | 1.20-SNAPSHOT | `gradle.properties` |
| Mappings | `loom.officialMojangMappings()` | `build.gradle` |
| Fabric Loader | 0.20.1 | `gradle.properties` |
| Fabric API | 0.141.7+1.21.11 | `gradle.properties` |
| JDK for Gradle (CI) | 25 (Microsoft) | `.github/workflows/build.yml` |

Hard facts to remember:

- **1.21.11 is the last obfuscated Minecraft.** Version 26.1+ ships
  unobfuscated: the Loom plugin id changes to `net.fabricmc.fabric-loom`, the
  `mappings` line disappears, `modImplementation` becomes `implementation`,
  Java becomes 25. A future port to 26.x is a real migration, not a bump.
- **Plugin id matters**: for obfuscated versions (≤ 1.21.11) use
  `net.fabricmc.fabric-loom-remap` (the legacy `fabric-loom` id still works
  but is deprecated). Do not mix plugin ids between versions.
- **Mappings**: Yarn stopped updating after 1.21.11; Mojang mappings were
  chosen for this project (closer to the Augustus 1.8.9 deobfuscated names —
  `Minecraft`, `BlockPos`, `Vec3`, `ItemStack` line up — and they are the
  forward-compatible option).
- **Split source sets**: `loom.splitEnvironmentSourceSets()` — `src/main` =
  common code, `src/client` = client-only code (the `mods` block in
  `build.gradle` keys them under the mod id). Gameplay systems belong in
  `src/client`.
- **Entrypoints**: `main` → `net.augustusnextgen.AugustusNextGen`
  (ModInitializer), `client` → `net.augustusnextgen.client.AugustusNextGenClient`
  (ClientModInitializer). No mixins are configured yet; add
  `src/*/resources/*.mixins.json` + the `mixins` array in `fabric.mod.json`
  when a mixin becomes necessary.
- **processResources** expands `${version}` in `fabric.mod.json` — keep the
  `"version": "${version}"` token.
- **Workspace discipline** (carried over from Augustus): do not clone full
  repos into the workspace — use sparse/shallow clones (e.g. only `src/`);
  pull anything else lazily via the GitHub API.
- **Local build (verified working, Phase 2)**: local Gradle works and is the
  fast inner loop; the cloud build stays the release gate. Recipe:
  - JDK 25 required by Loom (the sandbox default is JDK 21) — installed at
    `/home/user/.cache/jdks/jdk-25.0.5.1+2` (Temurin tarball from the
    Adoptium API).
  - Keep caches out of the workspace snapshot:
    `export JAVA_HOME=/home/user/.cache/jdks/jdk-25.0.5.1+2
     GRADLE_USER_HOME=/home/user/.cache/gradle-home` and pass
    `--project-cache-dir /home/user/.cache/gradle-project`.
  - `./gradlew compileJava` compiles **src/main only**; the ported code lives
    in `src/client` — the real check task is **`compileClientJava`**, full
    jar assembly is **`./gradlew build`** (both green for v0.2.0).
  - First run downloads/remaps Minecraft (~17 min); warm runs are ~30-60s.
  - Only ONE Gradle at a time: if a run dies on a cache lock, kill every
    gradle process (`pkill -9 -f "gradle[w]"` — the bracket keeps the shell
    from matching itself) and delete `caches/fabric-loom/*.lock`.
  - `chmod +x gradlew` after cloning (the mode bit is not always preserved).
- Never publish locally built jars — the GitHub Actions artifact is the
  distributable (carried over from Augustus).

---

## Section 5 — Repository layout

```
AugustusNextGen/
├── .github/workflows/build.yml   # cloud build + auto release on v* tags
├── build.gradle                  # loom-remap plugin, mojmap, split source sets
├── gradle.properties             # all version pins (see Section 4)
├── settings.gradle               # rootProject.name = AugustusNextGen
├── gradlew / gradlew.bat / gradle/wrapper/
├── SKILL.md                      # this file
├── CHANGELOG.md                  # English release changelog (asset of every release)
├── README.md
└── src/
    ├── main/java/net/augustusnextgen/
    │   └── AugustusNextGen.java          # ModInitializer + NAME/VERSION/CLIENT_COLOR
    ├── main/resources/
    │   ├── fabric.mod.json               # id, entrypoints, depends
    │   └── assets/augustusnextgen/lang/  # keybind translations (NO custom font assets: vanilla font only)
    └── client/java/net/augustusnextgen/
        ├── client/AugustusNextGenClient.java  # ClientModInitializer: fonts, modules, RShift, tick
        ├── ClientManagers.java                # static moduleManager + init()
        ├── clickgui/newgui/                   # the ported NewGUI (22 files)
        ├── font/                             # ClientFonts + CustomFontUtil/DynamicFontUtil
        ├── modules/                          # lean Module/ModuleManager/Categorys + NewGUI
        ├── render/RenderUtil.java            # GuiRenderState quad submission
        ├── settings/                         # lean Setting core + all value types
        ├── events/                           # movement event data and phases
        ├── viaversion/                       # motion threshold holder
        └── utils/                            # Phase 3 batches; see PHASE3_UTILITIES.md
```

---

## Section 6 — Roadmap: extraction from Augustus 1.8.9

The goal: rebuild Augustus as AugustusNextGen on 1.21.11. Extracted features
keep **exactly the same logic and settings** as the original — verified
carefully against the Augustus source — only the Minecraft/Fabric calls are
adapted. Reference repo: `github.com/t86952356-eng/Augustus` (sparse clone;
its own `SKILL.md` documents the 1.8.9 systems).

| Phase | Scope | Status |
| --- | --- | --- |
| 1 | Fabric mod skeleton for 1.21.11 (this file, cloud build, release pipeline) | **DONE** (v0.1.0) |
| 2 | **NewGUI as the main menu** of the client, opened with **RShift** — ported **as-is**: experimental, no visual polish; a new modern theme system comes later (user decision) | **DONE (v0.2.0), crash fixes in v0.2.2** (vanilla font, reflection-free rendering) — cloud green; confirmed on FCL Android |
| 3 | Core building blocks extracted from Augustus: **Rotation**, **PlaceBlock**, **Clicker**, **Switch**, plus **ALL** utility packages — **MoveUtil, TargetUtil, InventoryUtil and the rest, ported in full** (user decision: no utility may be left out, they are essential) | **IN PROGRESS** — 137/189 reference counterparts present (RotationUtil/RayCastUtil/BlockUtil/PlayerUtil added by the Scaffold task), 52 pending; no Phase 3 release acceptance |
| 4 | **Scaffold module — complete** (all its settings) for an end-to-end test of the result | **IN PROGRESS** (v0.3.0) — settings/rotation/placement/movement/sneak/sprint/safewalk/tower core ported (see Scaffold task notes); Timer, JumpSprint omni boost, hide-sneak-animation, ESP/HUD visuals and the full FastBridge/Telly/SameY motion machines deferred; no FCL acceptance yet |

Notes for extraction tasks:

- Read the original Augustus implementation first (it is the specification);
  port control flow, setting names, defaults and ranges 1:1.
- Prefer Fabric API events (tick/render/keybinding) over mixins; only add a
  mixin where no event exists.
- RShift = the standard "open GUI" keybind — use Fabric's keybinding API and
  a client tick event to open the NewGUI screen.
- Keep new setting names identical to Augustus so users feel at home.
- Ask the user an important question only when it truly blocks the work, and
  gather questions into a single paragraph (user instruction).
- **Decisions recorded (2026-12-24)**: test environment = FCL Android;
  NewGUI is ported as-is (experimental, no polish — a new modern theme system
  will replace the current palettes later); every utility package of Augustus
  gets ported (MoveUtil, TargetUtil, InventoryUtil, ...).
- **Phase 3 checkpoint**: `PHASE3_UTILITIES.md` is the current inventory, not
  the earlier 105/189 snapshot. The external `EntityPredictionHistory`,
  `EntityPredictionState`, `EntityMotionSnapshot`, and `EntityMovementPredictor`
  layer is present and compile-checked. `MoveUtil`, `PlayerInputPredictor`,
  `ServerEntityPositionTracker`, `ContainerSlotQuery`, and
  `BezierRotationStepper` were added in the latest batch. Packet-listener and
  rotation-manager integration, behavioral
  verification, and the remaining utilities are still unfinished.

---

## Section 7 — Lessons (append as they are learned)

- **v0.1.0 toolchain**: the pins in Section 4 came straight from the official
  fabric-example-mod `1.21.11` branch — re-verify against
  https://fabricmc.net/develop before upgrading anything; Fabric API publishes
  new builds often.
- The example-mod workflow builds with **JDK 25** while compiling with
  `options.release = 21` — that combination is official and correct.
- **v0.1.0 pipeline verified (2026-12-24)**: push to `main` triggered run
  `51626110695` (success, first try); tag `v0.1.0` triggered release run
  `51626385406` (success) → Release `AugustusNextGen v0.1.0` with
  `AugustusNextGen-0.1.0.jar`, `CHANGELOG.md`,
  `AugustusNextGen-source-v0.1.0.zip`. Note: a `workflow_dispatch` fired
  immediately after the very first push returned **404** — the workflow file
  takes a few seconds to register on a brand-new repo; the push trigger works.
- `softprops/action-gh-release` publishes with the name
  `AugustusNextGen <tag>` from the workflow itself — no post-publish PATCH
  needed (unlike the Augustus repo, where the title was fixed afterwards).
- **v0.2.0 pipeline verified (2026-12-24)**: push `ab0d7ec` → run
  `51647983090` success (first try); tag `v0.2.0` → release run success.
  First release attempt shipped the jar named `-0.1.0` because
  `gradle.properties` still said `version=0.1.0` — fixed (`version=0.2.0`,
  commit `b43e289`), the bad release/tag were deleted via API and re-cut →
  Release **`496503846`** with `AugustusNextGen-0.2.0.jar` (340,272 B),
  source zip, CHANGELOG. **Bump `version=` in gradle.properties with every
  release tag.** Replacement of a release asset: delete with
  `DELETE .../releases/assets/<id>` then upload to
  `https://uploads.github.com/repos/.../releases/<id>/assets?name=...`
  (api.github.com returns 404 for uploads).
- **1.21.11 client API map (Mojang mappings, verified by javap against the
  loom-remapped jars in `GRADLE_USER_HOME/caches/fabric-loom`)** — needed by
  every remaining extraction phase:
  - GUI draw class is **`GuiGraphics`** (not DrawContext);
    `pose()` returns **`org.joml.Matrix3x2fStack`** — use
    `pushMatrix()/popMatrix()`, `translate(float,float)`, `scale(float,float)`
    (NO z argument, NO pushPose). JOML fields are `m00,m01,m10,m11,m20,m21`;
    transform points with `transformPosition(Vector2f)`.
  - `Screen`: `init()` (protected), `removed()`, `tick()`,
    `isPauseScreen()`, `render(GuiGraphics,int,int,float)`,
    `renderBackground(...)` (override empty to keep the world visible),
    `keyPressed(KeyEvent)` (`event.key()` = GLFW code),
    `charTyped(CharacterEvent)` (`event.codepoint()`),
    `mouseClicked(MouseButtonEvent, boolean)` (`event.x()/y()/button()`),
    `mouseReleased(MouseButtonEvent)`,
    `mouseScrolled(double x, double y, double dx, double dy)` (dy: +1 per
    notch up), fields `minecraft` / `width` / `height` (replaces
    ScaledResolution). `setScreen(null)` closes.
  - **Text uses Minecraft's built-in font only (v0.2.2 override, user
    decision 2026-12-25)**: there is no `FontManager` accessor, no custom TTF
    and no font JSON. `Minecraft.font` is public final; draw with
    `GuiGraphics.drawString(Font, String, x, y, color, shadow)` and measure
    with `Font.width(String)`. To keep the NewGUI's original sizes,
    `CustomFontUtil` pushes the pose, translates to (x,y), scales by
    `size / 9.0` (vanilla line height) and draws at (0,0); width is
    `font.width(text) * scale`. Skip fully transparent colors — vanilla
    renders them opaque. **Never reflect on `fontManager`**: the shipped jar
    is Loom-remapped, so Mojang field names do not exist at runtime (this
    caused `NoSuchFieldException: fontManager` + a fatal null-font NPE in
    v0.2.1). `NewGuiFonts.font(size)` returns a NEW wrapper per call on
    purpose — components keep several sizes alive at once (font20 + font15),
    and a shared mutable instance silently resizes all of them.
  - Custom geometry (rounded rects, outlines, gradients): **public API only** —
    `RenderUtil` draws them with `GuiGraphics.fill(...)` (rounded corners are
    horizontal 1px strips, gradients are per-row/column rects). Do NOT
    implement `GuiElementRenderState` and do NOT reflect on
    `GuiGraphics.guiRenderState` / `scissorStack`: both are non-public and
    string-based reflection breaks in the remapped jar (v0.2.1 logged
    `NoSuchFieldException: guiRenderState` and the custom geometry was never
    drawn). `fill` captures the current pose and `scissorStack.peek()` itself,
    so blending, transforms and clipping stay vanilla.
  - **Scissor coordinates are pose-transformed**: `enableScissor(x1,y1,x2,y2)`
    builds a `ScreenRectangle(x1,y1,w,h)` and transforms it by the CURRENT
    pose matrix; `disableScissor()` just pops the stack. Always pass
    coordinates in the same local space as the draw calls — the NewGUI screen
    draws in panel space via `pose().translate(tx,ty)` + `scale(s)`, so passing
    pre-transformed screen coordinates applies the pose twice and clips in the
    wrong place (fixed in v0.2.2).
  - Key binds: `new KeyMapping(name, InputConstants.Type.KEYSYM, glfwKey,
    category)` where `category = KeyMapping.Category.register(Identifier...)`;
    register with Fabric `KeyBindingHelper` + `consumeClick()` on
    `ClientTickEvents.END_CLIENT_TICK`. Clipboard:
    `Minecraft.getInstance().keyboardHandler.setClipboard(String)`.
  - `Identifier.fromNamespaceAndPath(ns, path)` (there is **no** `of(...)`).
  - Components in `clickgui/newgui` keep **legacy LWJGL2 key codes**
    (ESC=1, BACKSPACE=14, ENTER=28, arrows=199-211): translate with
    `KeyboardInputUtil.glfwToLegacy(...)` at the screen boundary; display
    names via `getKeyDisplayName`.
  - `MouseWheelTracker` is fed from `mouseScrolled` (notch = ±120, the
    LWJGL unit the original code expected); `endFrame()` resets it.
- **Stripping vs rewriting (Phase 2 lesson)**: the Augustus settings files
  are half classic-ClickGui rendering (GlStateManager, slider components,
  config gson). The NewGUI only needs the value-level API — rewriting the
  settings lean with the exact API surface (`getMinValue/getMaxValue/
  getDecimalPlaces`, `getSelectedValue/getOptions/getSelectedIndex`,
  `getSubModes/getEnabledStates`, `getRed.../setPrimaryColor`, ...) was
  faster and safer than deleting methods one by one. ColorSetting rainbow /
  fade logic, ModeSetting custom-mode file subsystem and config
  (de)serialization are deferred until a module needs them.
- **FCL runs Fabric Loader 0.19.5 (2026-12-25)**: FCL's bundled loader was
  older than the example-mod template's `fabricloader >=0.20.1` floor, so the
  mod failed resolution before launch ("only the wrong version is present:
  0.19.5"). **Keep the fabricloader floor at `>=0.17.3`** (exactly what
  Fabric API itself requires) — never copy the template's current-version
  floor. Also remember users may still install old jars: when bumping the
  requirement, tell them to delete every previous AugustusNextGen jar from
  mods. Released as **v0.2.1** (Release `496848453`) with `version=0.2.1`
  in `gradle.properties`.
- **CI dependency flakes happen**: the first v0.2.1 release run failed with
  `Could not GET repo.maven.apache.org/...commons-parent-85.pom` (Maven
  Central hiccup → "Repository Mojang is disabled due to earlier error").
  Not a code error — `POST /actions/runs/<id>/rerun` fixed it. Always read
  the job log before assuming a compile failure.
ST /actions/runs/<id>/rerun` fixed it. Always read
  the job log before assuming a compile failure.
- **v0.2.2 crash fixes (2026-12-25)**: the FCL crash when opening the NewGUI
  came from string-based reflection on Loom-remapped private fields
  (`fontManager`, `guiRenderState`) plus the resulting null font. Fixed by
  using `Minecraft.font` for all text and public `GuiGraphics` fill/scissor
  calls for geometry; also fixed the double pose-transformed scissor
  coordinates and the shared mutable font instance in `NewGuiFonts`.
  Released as v0.2.2; FCL Android confirmation was received after this fix.
- **Local Gradle stall**: starting a build while an earlier Gradle daemon was
  still alive left `remapJar` stuck for 25+ minutes with no diagnostic. If a
  local build stalls, kill every Gradle process (look for `GradleDaemon` /
  `GradleWrapperMain` in `ps`), delete `caches/fabric-loom/*.lock` and rerun
  with `--no-daemon`; the retry then finished in 18s.
- **v0.2.2 pipeline verified (2026-12-25)**: commit `0ef55b0` (vanilla font,
  reflection-free `RenderUtil`, scissor pose fix, per-size font wrappers) →
  push run `51720237192` success; tag `v0.2.2` → release run `51720462020`
  success → Release **`496907587`** `AugustusNextGen v0.2.2` with
  `AugustusNextGen-0.2.2.jar` (115,762 B — smaller than v0.2.1 because the two
  TTFs are gone), `AugustusNextGen-source-v0.2.2.zip`, `CHANGELOG.md`. The CI
  jar was downloaded and verified: `version=0.2.2`, loader `>=0.17.3`, no font
  assets, no `ClientFonts`. Local full `build` was also green after killing a
  stale Gradle daemon. FCL Android confirmation was subsequently received;
  Phase 3 is approved and remains in progress.
- **Phase 3 prediction/API checkpoint**: the external prediction layer uses
  `EntityPredictionHistory`/`EntityPredictionState` instead of mixin fields.
  Modern input is `ClientInput.keyPresses` with record accessors such as
  `forward()`, `shift()`, and `jump()`. Collision code uses `Level.getCollisions`,
  block friction uses `Block.getFriction()`, and packet position decoding uses
  `VecDeltaCodec`. The latest `compileClientJava` check is green; this is not a
  behavioral-parity or FCL verification claim.
- **Phase 3 resource checkpoint**: all 78 Augustus OGG files and all eight
  RenderSystem shader resources are present. `heimgesuchtes`, `legitevening`,
  and `noisetest2.2dr` are referenced by `RotationPatternManager` but are absent
  from both the checked-out reference and remote `b4.23.10-android` tree; do not
  invent replacement pattern data. `RotationPatternManager` now skips absent
  default patterns and reports an explicit error for a direct missing load.
  `ServerEntityPositionTracker` still needs a
  packet-listener hook, and `MoveUtil` still needs rotation-manager yaw
  integration.
- **Phase 3 v0.2.3 checkpoint released**: commit `cf39240` → main push run
  `51735758731` success; annotated tag `v0.2.3` → release run `51735991175`
  success → Release **`496993418`** `AugustusNextGen v0.2.3`
  (https://github.com/t86952356-eng/AugustusNextGen/releases/tag/v0.2.3).
  Assets: `AugustusNextGen-0.2.3.jar` (4,110,881 B),
  `AugustusNextGen-source-v0.2.3.zip` (4,009,758 B), and `CHANGELOG.md`
  (6,276 B). Downloaded archives passed ZIP integrity checks; the jar and
  source archive both report version `0.2.3`, and the released changelog
  matches the repository. This is a checkpoint, not Phase 3 completion:
  131/189 counterparts are present, 58 are missing, and 3 extra support
  files exist. Integration, semantic review, and FCL Android validation
  remain pending; no behavioral-parity or device-acceptance claim is made.
- **Phase 3 continuation (`phase3-continue`)**: ported
  `SimulatedPlayerEntity` and `SimulatedTargetEntity` to the Minecraft
  1.21.11 constructors and equipment APIs. Cloud `./gradlew build` run
  `51739274486` succeeded on commit `61e6395`; the inventory now has 133/189
  counterparts present and 56 missing. Local Gradle attempts encountered
  sandbox OOM; no client run, FCL device validation, or behavioral-parity
  claim is made.
- **v0.2.4 checkpoint released**: commit `81a750e` → main push run
  `51743149644` success; annotated tag `v0.2.4` → release run `51743365543`
  success → Release **`497037934`** `AugustusNextGen v0.2.4`
  (https://github.com/t86952356-eng/AugustusNextGen/releases/tag/v0.2.4).
  Assets: `AugustusNextGen-0.2.4.jar` (4,112,679 B),
  `AugustusNextGen-source-v0.2.4.zip` (4,012,126 B), and `CHANGELOG.md`
  (6,943 B). Downloaded archives passed ZIP integrity checks; the jar and
  source archive both report version `0.2.4`, and the released changelog
  matches the repository. The inventory remains 133/189 present with 56
  missing; no client run, FCL device acceptance, or behavioral-parity claim
  is made.
- **BowAimbot modern-functional checkpoint (2026-12-25)**: v0.2.5 is an
  unfinished integration checkpoint, not completed phase validation. Its
  module draft and helpers use modern entity/item APIs, including NPC and
  vanilla-team classification. Rotation continuity/release, low-charge arrow
  simulation, MoveFix sectors, and TargetSortMode names have been repaired.
  The compact RotationEngine is not the full Noise3 Advanced simulator, the
  projectile simulator is bow-only, Friend/AntiBot filters are omitted because
  their modules are absent, and remaining Phase 3 utilities are incomplete.
  Default MoveFix matched 2,172 numerical reference cases, but no in-game/FCL
  behavior has been verified. Publish each subsequent fix/update as a new
  Release and request concrete in-game/FCL reports rather than claiming parity
  from builds or file presence.
- **BowAimbot runtime repair checkpoint (v0.2.6)**: the user reported that the
  module and settings were visible but produced no targets, rotations, or
  gameplay behavior. The repair isolates prediction failures before module
  dispatch, makes bow/use and ammunition gating tolerant of delayed client
  synchronization, defers AutoShoot release until after the rotation packet,
  and repairs NewGUI mouse/slider hit-testing. Added throttled diagnostics for
  enable, target, rotation, and blocked states. Cloud compilation and FCL
  gameplay acceptance are separate gates; do not claim the reported issue is
  fixed until the device reports actual target/rotation/charge behavior.
- **FCL touch-use repair (v0.2.7)**: BowAimbot now polls the native right
  mouse button when FCL touch input does not update `keyUse`. If vanilla did
  not start the bow, it makes at most three spaced use requests per press and
  rearms only after Use is released. AutoShoot still requires a real bow
  charge. Blocked logs identify screen, bow, ammunition, input, and delayed
  use-state causes. A successful cloud build is not FCL acceptance; request
  the device log and actual arrow/target/rotation result.
- **Log-driven repair and package expansion (v0.2.8)**: the supplied FCL log
  proved module ticking was active but BowAimbot stopped at GUI/ammunition
  gates before target or rotation. Rotation no longer requires ammo detection;
  AutoShoot retains ammo and real-charge checks. Inventory scanning now covers
  the 1.21.11 predicate/main list and hands, and enabling from NewGUI closes
  the screen. Added compact KillAura plus HysteresisRangeTracker, registered
  both in ClientManagers and world reset, and connected them to the shared
  target/rotation systems. Cloud compilation is not device acceptance.

- **Scaffold task (v0.3.0) — architecture and parity notes**:
  - The 16 reference events collapse into three hooks on the NextGen
    architecture: `Module.onTick` (END_CLIENT_TICK — block search +
    rotation request + input/sprint/safewalk bridges), `onRotationApplied`
    (click gating + placement after the movement packet), and direct
    delta-movement tweaks. The original click path (EventClick +
    `mc.objectMouseOver` override via onRayCast) is replaced by placing from
    the module's own raytraced `BlockHitResult` through vanilla
    `MultiPlayerGameMode.useItemOn`; vanilla clicks are suppressed with a
    `MinecraftMixin` (startUseItem/startAttack HEAD) — the equivalent of
    EventClick cancel + blockAllClicks.
  - **1.21.11 API discoveries (from decompiled sources, vineflower on the
    loom cache)**: `ResourceLocation` is named `Identifier`
    (`net.minecraft.resources.Identifier.parse`) in 1.21.11;
    `MobEffects.MOVEMENT_SPEED` is `MobEffects.SPEED` (a `Holder<MobEffect>`);
    the mouse GCD grid is `0.15*(sens*0.6+0.2)^3*8` degrees on both axes
    (`MouseHandler.turnPlayer` + `Entity.turn` ×0.15 — same grid as 1.8.9);
    the modern sneak edge-clip lives in `Player.maybeBackOffFromEdge` gated
    by `isStayingOnGroundSurface()` (= `isShiftKeyDown()` =
    `input.keyPresses.shift()`), so a `PlayerMixin` on that boolean is the
    exact SafeWalk/RemoveSneakStop equivalent; forcing
    `player.input.keyPresses` drives sneak packets
    (`ServerboundPlayerInputPacket` in `LocalPlayer.tick` line ~230), pose,
    edge protection and the sneak slowdown in one place;
    `LivingEntity.jumpFromGround()` is the modern `thePlayer.jump()` and its
    sprint boost is forward-only (the reference JumpSprint omni boost needs a
    mixin — deferred); `DeltaTracker$Timer` has no public speed field, so
    the Timer subsystem needs a mixin — deferred; `Inventory.getSelectedSlot()/
    setSelectedSlot(int)` replaced `inventory.currentItem` (the temporary
    selected-slot swap for the Exploit silent mode works because
    `useItemOn`→`ensureHasSentCarriedItem` sends the SetCarriedItem packet
    from the selected slot).
  - **Reference audit findings** (checked against the 1.8.9 source, do not
    silently "fix"): `RotationHandler.mouseSensMode` defaults to "Advanced"
    but `framesPerTick` is 0 forever, so the GCD path degenerates to the
    wrapped-delta rounded form — ported as the effective behavior;
    `SmoothBackRotate` default "None" = instant back-rotation (matches the
    NextGen restore); `Intave14TimeBlockPlaceCheck` never writes its
    place-interval history so its deficit is always 0 — the port keeps that
    effective behavior; `keepRotationsAfterModuleDisable` is rolled on
    enable and never read — ported inert; the reference's
    `findBlockPlacementData` fan uses HORIZONTAL rays (pitch target 0) from
    the depth-offset origins below the feet, ±45° sweep, 1.5/0.5/2.5/3.5
    depths — not straight-down rays.
  - The NextGen `RandomizedRangeSettings`, `RangeSetting`, `SettingGroup`,
    `ActionRateAccumulator`, `MathStatisticsUtil`, `TimeHelper`,
    `TickCounter` were verified 1:1-compatible with the reference calls —
    the Scaffold settings port is mechanical and complete (~140 settings,
    19 groups, names/defaults/ranges identical).
  - The MoveFix frame difference is documented: the NextGen
    RotationController MoveFix (2,172-case verified) uses the real view yaw
    as the input frame; the reference Scaffold additionally snapped the
    frame to the strict yaw when near-cardinal. Not changed — touching the
    verified controller internals is a separate, deliberate task.
  - Local full `./gradlew build` green including remapJar with the three
    new mixins (MinecraftMixin, PlayerMixin, extended LocalPlayerMixin).
    No client run, no FCL device validation, no behavioral-parity claim.
- **v0.3.0 pipeline verified (2026-12-27)**: commit `1b5a2414` → main push
  run `52059030704` success; annotated tag `v0.3.0` → release run
  `52059191554` success → Release **`499189753`** `AugustusNextGen v0.3.0`
  with `AugustusNextGen-0.3.0.jar` (4,249,230 B),
  `AugustusNextGen-source-v0.3.0.zip` (4,105,803 B) and `CHANGELOG.md`
  (18,109 B). The CI jar was downloaded and verified: ZIP integrity OK,
  `version=0.3.0`, the 4 mixins (`LocalPlayerMixin`, `MouseHandlerMixin`,
  `MinecraftMixin`, `PlayerMixin`) present in the jar and listed in
  `augustusnextgen.mixins.json`, `Scaffold.class` +
  `RotationUtil`/`RayCastUtil`/`BlockUtil`/`PlayerUtil` all shipped.
  No client run and no FCL Android acceptance — request the device report
  (rotation smoothness, placement reliability, sneak/edge behavior,
  moonwalk feel) before treating Phase 4 core as verified.
