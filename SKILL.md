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
- **Local compile checks**: a plain `javac` without the dependency classpath
  produces thousands of "package does not exist" errors — treat the cloud
  build as the only real gate (lesson from Augustus). Never publish locally
  built jars.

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
    │   └── AugustusNextGen.java          # ModInitializer
    ├── main/resources/fabric.mod.json    # id, entrypoints, depends
    └── client/java/net/augustusnextgen/client/
        └── AugustusNextGenClient.java    # ClientModInitializer — systems get wired here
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
| 2 | **NewGUI as the main menu** of the client, opened with **RShift** — ported **as-is**: experimental, no visual polish; a new modern theme system comes later (user decision) | in progress |
| 3 | Core building blocks extracted from Augustus: **Rotation**, **PlaceBlock**, **Clicker**, **Switch**, plus **ALL** utility packages — **MoveUtil, TargetUtil, InventoryUtil and the rest, ported in full** (user decision: no utility may be left out, they are essential) | pending |
| 4 | **Scaffold module — complete** (all its settings) for an end-to-end test of the result | pending |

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
