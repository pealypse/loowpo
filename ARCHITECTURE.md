# ARCHITECTURE.md

STATUS: INITIALIZED (2026-12-17)

## 1. Overview

- **Name:** Loowpo (mod id `loowpo`, default from workspace name)
- **Purpose:** Client-side Minecraft performance mod (Fabric only) intended to compete with Sodium 0.9.4 on Minecraft 26.4, benchmarked honestly (vanilla vs Sodium vs Loowpo). Original code only — Sodium is used solely as a compiled benchmarking mod; its source is never read (PolyForm Shield).
- **Type:** Minecraft Fabric client mod (Java)
- **Primary outputs / deliverables:** `build/libs/loowpo-<version>.jar`; git releases tagged `vX.Y.Z` on GitHub
- **Current state:** v0.3.1 — Loowpo replaces the Video Settings screen (tabbed/searchable UI over real vanilla `OptionInstance`s + Loowpo page, deferred Apply/Undo/Done, vanilla escape-hatch button; single-column wide entries with section headers, zoned panels, tooltips, search empty-state), persistent `config/loowpo.json`, and three bounded client tweaks (effective-render-distance cap, entity distance cull, chunk-ingest rate scale), each off-switchable. Performance benefit **unmeasured** (benchmark harness is a later step); declares `breaks: sodium` (DEC-0005/0006).

## 2. Stack and tooling

| Area | Tool / language | Version | Where pinned or configured |
|------|-----------------|---------|----------------------------|
| Language / Gradle JVM / compile target | Java (OpenJDK) | 25 (25.0.5.1 installed via `jdk25-openjdk`); `release = 25` | `build.gradle`; Gradle JVM from `JAVA_HOME` (must point at JDK 25, not this machine's default JDK 27) |
| Build tool | Gradle wrapper | 9.8.0 | `gradle/wrapper/gradle-wrapper.properties` |
| Mod loader plugin | Fabric Loom `net.fabricmc.fabric-loom` | 1.19.7 (release pin in 1.19 line; literal `1.19` does not resolve on Fabric Maven) | `gradle.properties: loom_version`; Fabric Maven in `settings.gradle` pluginManagement |
| Game | Minecraft Java | 26.4 (stable, unobfuscated, Mojang names; no `mappings` line) | `gradle.properties: minecraft_version` |
| Loader | Fabric Loader | 0.20.1 | `gradle.properties: loader_version` |
| API lib | Fabric API | 0.169.3+26.4 | `gradle.properties: fabric_api_version` |
| License (own code) | PolyForm Shield License 1.0.0 | source-available; noncompete for competing products; no copyleft | `LICENSE` (official text + Required Notice); SPDX mirrored in `fabric.mod.json` |
| Benchmark baseline (not a dependency) | Sodium (compiled mod only) | 0.9.4 for Fabric 26.4 (`mc26.4-0.9.4-fabric`) | external; never a build dependency, source never read |
| Repository | Git / GitHub | branch `main`, remote `https://github.com/pealypse/loowpo.git` (public) | `.git/config`; release policy in `DECISIONS.md` DEC-0004 |

## 3. Commands

All Gradle commands require JDK 25 as Gradle JVM:

```sh
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk   # this machine; adjust elsewhere
```

| Purpose | Command | Run from | Last result |
|---------|---------|----------|-------------|
| Clean build (release gate) | `./gradlew clean build` | project root | PASS 2026-12-17 for v0.1.0 and v0.2.0 |
| Build | `./gradlew build` | project root | PASS 2026-12-17 |
| Run dev client | `./gradlew runClient` | project root | PASS-to-title-screen 2026-12-17 under Xvfb for v0.1.0/v0.2.0 (settings-load log line, atlases, no crash; v0.2.0 first attempt exposed a `@Shadow`-inheritance mixin failure — fixed before release, rerun clean). Screen visuals + real-GPU behaviour remain the user's hardware test |
| Test | `./gradlew test` (via `build`) | project root | NO-SOURCE — no tests exist yet |
| Release a version | bump `version=` in `gradle.properties` → clean build → `git commit -m "release: vX.Y.Z — ..."` → annotated tag `vX.Y.Z` → `git push origin main vX.Y.Z` | project root | policy set 2026-12-17 (DEC-0004); only ever after a passing clean build |
| Lint / typecheck / format | none configured |  | none found |
| **THE CHECK (everything)** | `export JAVA_HOME=<JDK25> && ./gradlew clean build` | project root | PASS 2026-12-17 |

**Verification for step 1:** compile + jar inspection (expanded `fabric.mod.json`, entrypoint class present) + headless `runClient` log evidence. User confirms load/visuals on their own hardware before step 2.

## 4. Layout map

```
loowpo/
├── LICENSE                                            # PolyForm Shield 1.0.0 + Required Notice
├── build.gradle / settings.gradle / gradle.properties   # build + ALL version pins
├── gradle/wrapper/                                      # Gradle 9.8.0 wrapper
├── gradlew / gradlew.bat
├── src/main/resources/fabric.mod.json                   # client-only mod metadata (+ breaks sodium)
├── src/main/resources/loowpo.client.mixins.json         # mixin config (client, defaultRequire 1)
├── src/client/java/loowpo/client/LoowpoClient.java      # loads config at startup
├── src/client/java/loowpo/client/config/LoowpoConfig.java        # persistent settings (loowpo.json)
├── src/client/java/loowpo/client/screen/LoowpoSettingsScreen.java # tweaks screen
├── src/client/java/loowpo/client/mixin/                 # Options / EntityRenderDispatcher / ChunkBatchSizeCalculator / VideoSettingsScreen button hooks
├── docs/superpowers/                                    # spec + plan for v0.2.0
├── README.md                                            # build/run/manual-test/release instructions
├── ARCHITECTURE.md / DECISIONS.md                       # project memory
├── .git/                                                # repo (branch main, origin = GitHub)
├── run/                 # dev-client run dir (generated; gitignored)
├── build/ .gradle/      # generated (gitignored)
└── .gitignore
```

- **Entry points:** `loowpo.client.LoowpoClient` (`client` entrypoint in `fabric.mod.json`)
- **Generated / do-not-edit:** `build/`, `.gradle/`, `run/`
- **Ignored / vendored:** none

## 5. Components

### LoowpoClient (only component so far)
- **Responsibility:** Step-1 placeholder. Logs one line on client init; proves the mod loads. No behavior.
- **Depends on:** Fabric Loader `ClientModInitializer` (in loader 0.20.1, verified via jar `javap`), SLF4J.
- **Used by:** Fabric Loader via `fabric.mod.json` `client` entrypoint.
- **Public surface:** `MOD_ID = "loowpo"`.
- **Key files:** `src/client/java/loowpo/client/LoowpoClient.java`
- **Hazard learned 2026-12-17:** entrypoint class must not have a private constructor — Loader instantiates reflectively (`IllegalAccessException` otherwise; caught by headless run, fixed).

### LoowpoConfig + replacement video screen (v0.3.0; DEC-0006)
- **Responsibility:** Persistent tweaks. `LoowpoConfig` (Gson JSON at `<configDir>/loowpo.json`, clamped on load, defaults = vanilla visuals) is read live by every mixin. `LoowpoVideoSettingsScreen extends VideoSettingsScreen` replaces the whole video UI: sidebar pages (General/Quality/Performance/Loowpo/Advanced) over the real vanilla `OptionInstance`s, search box, scrolling grid, deferred Apply (persist + `allChanged()` when geometry-affecting values changed) / Undo (restore snapshots) / Done (enabled only with nothing pending), ESC clears search or undoes, plus a Vanilla escape-hatch button. Replaces the v0.2.0 separate screen + button entirely.
- **Depends on:** `FabricLoader.getConfigDir()`, Gson (via Minecraft libraries), vanilla `Screen`/`CycleButton`/`EditBox`/`OptionInstance` (26.4 sources verified via `genSources`).
- **Used by:** `LoowpoClient` (loads config once), all mixins (read singleton), `VideoSettingsRedirectMixin` (opens this screen instead of vanilla's).
- **Key files:** `config/LoowpoConfig.java`, `screen/LoowpoVideoSettingsScreen.java`

### The four mixins (v0.2.0)
- `OptionsMixin` — `@Inject RETURN` on `Options.getEffectiveRenderDistance()` caps it to `streamRadiusChunks` (feeds `ViewArea` radius + fog state). Render-only streaming: server data untouched.
- `EntityRenderDispatcherMixin` — cancellable HEAD on `shouldRender(...)` culls entities beyond `entityDistanceBlocks` from the passed camera position.
- `ChunkBatchSizeCalculatorMixin` — scales `getDesiredChunksPerTick()` by `chunkIngestScale` (multiplayer client-paced chunk batches; memory connection in singleplayer largely bypasses it).
- `VideoSettingsRedirectMixin` — HEAD cancellable inject on `OptionsScreen.openScreenButton(...)`: for the `options.video` caption, returns a button opening `LoowpoVideoSettingsScreen` instead of vanilla's. (v0.2.0's button-into-own-screen design was rejected by the user and deleted.)
- All gated on `config.enabled`; `defaultRequire: 1` makes target drift fail loudly in dev.

## 6. Data and control flow

Loader reads `fabric.mod.json` → instantiates `LoowpoClient` → loads `loowpo.json` → vanilla proceeds unchanged at default values. Clicking Video in Options is redirected to `LoowpoVideoSettingsScreen`; Apply persists options + config and (only if geometry-affecting values changed) calls `levelExtractor.allChanged()`, which recreates the section tracker and invalidates compiled geometry at the new effective render distance. Mixins read the live singleton per frame/packet — no restart, no reload.

Release flow: bump `version=` → clean build gate → dedicated release commit + annotated tag → push `main` + tag to origin. Broken/WIP states never reach origin.

## 7. External dependencies and integrations

| Dependency / service | Purpose | Integration lives in | Config / env var names |
|----------------------|---------|----------------------|------------------------|
| Minecraft 26.4 + Fabric Loader 0.20.1 + Fabric API 0.169.3+26.4 | runtime/dev classpath | `build.gradle` dependencies from `gradle.properties` pins | `JAVA_HOME` must be JDK 25 |
| Sodium 0.9.4 (compiled jar, benchmark only) | baseline comparison in step 2+ | external mods folder only | n/a — never read its source |
| GitHub repo `pealypse/loowpo` (public) | source hosting + releases | git `origin`, branch `main`, tags `vX.Y.Z` | `gh` CLI logged in as `pealypse` (https) |

Rendering rule (user spec, applies from step 2 on): 26.4 uses Vulkan by default with OpenGL fallback; render through Mojang's Blaze3D API, no raw OpenGL calls. Verify every class/method against 26.4 game code — never guess names.

## 8. Conventions (observed, not aspirational)

- **Naming:** mod id `loowpo`; Java package `loowpo.client`; split environment source sets (`src/main`, `src/client/java`) per Loom template; release tags `vX.Y.Z`.
- **Structure:** version pins only in `gradle.properties`; metadata template only in `fabric.mod.json` (`${version}` expanded at build); license text only in `LICENSE` (SPDX id mirrored in `fabric.mod.json`).
- **Formatting / style:** tabs in Gradle/JSON files (template style); Java 25 release target.
- **Error handling:** none yet (entrypoint logs only).
- **Testing / verification style:** compile after every change; headless `runClient` log check; numbers only from measured runs (plan rules). No unit tests yet.
- **Documentation / writing style and terminology:** `README.md` for humans, this file for agents. "Step 1/2/3/4" refers to the user's plan.
- **Commit / release rules (DEC-0004):** branch `main`; every version bump gets its own `release: vX.Y.Z — <summary>` commit + annotated tag `vX.Y.Z`; push to origin only after `./gradlew clean build` (JDK 25) passes (plus load sanity when user-visible behavior changed); never push broken/WIP; never commit `build/`, `.gradle/`, `run/`, logs or secrets.
- **Reference examples:**
  - New client entrypoint/feature: copy `src/client/java/loowpo/client/LoowpoClient.java`
  - Build/template shape: Fabric example mod 26.4 branch (primary reference used; not Sodium)

## 9. Sources of truth

| Fact | Defined in (single source) | Consumed by |
|------|----------------------------|-------------|
| All dependency/game/plugin versions | `gradle.properties` | `build.gradle`, wrapper, `fabric.mod.json` depends ranges (hand-mirrored — keep in sync) |
| Mod version | `gradle.properties: version=` | jar manifest/metadata via processResources, git tag `vX.Y.Z` |
| License terms | `LICENSE` | everyone; SPDX id mirrored in `fabric.mod.json` |
| Mod id / entrypoint | `src/main/resources/fabric.mod.json` (+ `version` in `gradle.properties`) | Loader, jar |
| Tweak values (runtime) | `LoowpoConfig` singleton, persisted to `config/loowpo.json` | all mixins, settings screen |
| Build/run/release instructions | `README.md` | user |
| Project status/decisions | this file + `DECISIONS.md` | agents |

## 10. Coupling map ("if you change X, also change Y")

| If you change | You must also check or change |
|---------------|-------------------------------|
| Any version pin in `gradle.properties` | `fabric.mod.json` depends (`fabricloader`, `minecraft`, `java`), `README.md` stack table, this file §2 |
| Mod version `version=` | clean build → dedicated release commit → annotated tag `vX.Y.Z` → push both (DEC-0004); `README.md` if instructions mention the jar name |
| License | `LICENSE` + SPDX in `fabric.mod.json` + new DEC entry superseding DEC-0004 (get contributor consent first if any exist) |
| Mod id `loowpo` | `settings.gradle` rootProject.name, `build.gradle` loom mods block, `fabric.mod.json` id + entrypoint class package, `LoowpoClient.MOD_ID` |
| Entrypoint class | `fabric.mod.json` entrypoints; keep constructor non-private |
| A config field in `LoowpoConfig` | settings-screen control for it, the consuming mixin, `README.md` settings table, spec §Config |
| A mixin target signature (game update) | re-verify against `genSources` output for the new version; `defaultRequire: 1` fails loud in dev if stale |
| Renderer replacement (future) | Declare `breaks` vs Sodium in `fabric.mod.json`, benchmark separately (`DECISIONS.md` DEC-0003) |

## 11. Invariants and hazards

**Invariants:**
- Gradle JVM and compile target are Java 25 (`release = 25`); MC 26.4 is unobfuscated — Mojang names, plugin `net.fabricmc.fabric-loom`, no `mappings`, `implementation` not `modImplementation`, no `remapJar`.
- Original code only; Sodium source must never be read/copied.
- No speedup number may be reported unless measured.
- Nothing reaches origin `main` except clean-build-passing versions (DEC-0004).

**Hazards / fragile areas:**
- This machine's default `java` is 27 (`/usr/lib/jvm/java-27-openjdk`); forgetting `JAVA_HOME=<JDK25>` is the easiest way to break/confuse builds.
- Literal Loom version `"1.19"` does not resolve — pinned `1.19.7` (verified on Fabric Maven + a real build).
- Entrypoint classes need an accessible (non-private) constructor.
- Repo and origin are public under a source-available license — the `Required Notice:` line in `LICENSE` must survive any redistribution of copies.

**Known limitations (v0.2.0):**
- No performance benefit has been measured yet — tweaks are hypotheses with off-switches until the step-2 benchmark exists. Defaults (caps 0, scale 1.0) reproduce vanilla visuals exactly.
- Stream-radius cap moves the fog/terrain edge closer (by design); entity cap hides distant entities. Both are visible tradeoffs, not free wins.
- `breaks: sodium` is declared: hooks touch the subsystem Sodium replaces. Benchmark separately (DEC-0003/0005).
- The replaced Video Settings screen cannot be clicked through by the headless dev run (no screen interaction); it is compile-verified + mixin-apply-verified only. User hardware test: Options → Video (Loowpo UI), Loowpo page, Apply/Undo/ESC, Vanilla escape hatch.
- RETURN injects must be `cancellable = true` before calling `setReturnValue` (v0.2.0 crashed in-world with `CancellationException` — chunk-batch handler fires per batch, options handler on first cap-active read; headless title runs miss both). Only set the return value when it actually changes.

**Known pre-existing problems (not caused by current work):**
- Headless dev-run warnings (missing narrator native `libflite.so`, empty main/client resource dirs) are vanilla/Loom dev-environment noise, unrelated to this mod; game reached title screen regardless.

## 12. Environments and configuration

- Dev machine: Arch-based Linux (Nyarch), Ryzen 5 5600H, JDKs 11/25/27 installed under `/usr/lib/jvm/`; JDK 25 installed 2026-12-17 via pacman (`jdk25-openjdk 25.0.5.1.u2-1`, sudo per user instruction).
- Gradle 9.8.0 distribution zip checksum verified against services.gradle.org `.sha256` before first wrapper generation; thereafter wrapper-managed.
- Git: local (repo-only) identity `pealypse <370180342+pealypse@users.noreply.github.com>` set 2026-12-17 (from `gh api user`: login `pealypse`, id `370180342`, no public email); `gh` authenticated via keyring, https protocol.
- User's own gaming hardware is the visual/performance test environment (plan step 1 gate + all benchmarks).
- No secrets in project files or git history. (Sudo password was supplied in chat for the JDK install and is recorded nowhere in the repo.)

## 13. Glossary

| Term | Meaning |
|------|---------|
| Step 1–4 | User's plan: 1 empty loading mod → 2 benchmark harness → 3 profile vanilla, propose 3 bottlenecks, user picks one → 4 implement one optimization at a time with off-switch + before/after benchmark |
| THE CHECK | `export JAVA_HOME=<JDK25> && ./gradlew clean build` |
| Release (in git sense) | A version bump in `gradle.properties` + dedicated commit + annotated tag `vX.Y.Z`, pushed only after THE CHECK passes (DEC-0004) |

## 14. Change log of this file

- 2026-12-17: Created + bootstrapped on empty workspace.
- 2026-12-17: Step-1 scaffold added (Gradle/Loom/Fabric 26.4 empty client mod). Build verified PASS; headless `runClient` verified to title screen incl. initializer log line (first attempt crash on private constructor found+fixed — see §5). Real-hardware visual confirmation pending user gate.
- 2026-12-17: Git/GitHub adopted (origin `pealypse/loowpo`, branch `main`), PolyForm Shield 1.0.0 license added, version→clean-build→commit/tag/push release policy recorded (DEC-0004; see also DEC-0003). v0.1.0 is the first release under this policy.
- 2026-12-17: v0.2.0 — user-approved scope override (DEC-0005): persistent config, Video-Settings tweaks screen + button, render-streaming radius cap / entity distance cull / chunk-ingest scale mixins, `breaks: sodium`. Clean build + headless load verified (inherited-`@Shadow` mixin failure found on first run, fixed reflectively, rerun clean). Benefit unmeasured; screen visuals pending user hardware test.
- 2026-12-17: v0.3.0 — user rejected button+separate-screen entry; Video Settings screen itself replaced via `openScreenButton` redirect (tabbed/searchable, Apply/Undo/Done, vanilla escape hatch; DEC-0006). Fixes v0.2.0 in-world `CancellationException` crash (RETURN injects now `cancellable`, set only on change). Clean build + headless load verified; screen interaction pending user hardware test; benefit still unmeasured.
- 2026-12-17: v0.3.1 — video screen layout rework after user feedback ("UI is so ass"): 2-column 150px clipped grid → single-column 310px native-width entries with per-page header, zoned translucent panels, `>` selected-page marker (no longer disabled-grey), centered title, viewport-clipped scroll rows, search empty-state, Loowpo tooltips. Clean build + headless load verified; visuals pending user hardware pass.
