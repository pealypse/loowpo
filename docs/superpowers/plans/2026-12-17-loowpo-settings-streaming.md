# Loowpo Settings + Render Streaming Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Ship Loowpo v0.2.0: persistent client config, a "Loowpo Settings" button + screen inside vanilla Video Settings, and three real bounded tweaks (effective-render-distance cap, entity distance cull, chunk-ingest rate scale), each with an off-switch.

**Architecture:** Vanilla-anchored Fabric client mod. `LoowpoConfig` (Gson JSON in the loader config dir) is the single in-memory settings object read by four small mixins; the settings screen writes it and re-applies via `levelExtractor.allChanged()` only when the radius/master/streaming values changed.

**Tech Stack:** Java 25, Gradle 9.8.0 wrapper, Fabric Loom 1.19.7 (`net.fabricmc.fabric-loom`), Minecraft 26.4 (unobfuscated), Fabric Loader 0.20.1, Fabric API 0.169.3+26.4, Sponge mixins (client), Gson (via Minecraft libraries).

**Spec:** `docs/superpowers/specs/2026-12-17-loowpo-settings-streaming-design.md`

## Global Constraints

- Java 25 Gradle JVM + `release = 25`; no mappings line; `implementation` not `modImplementation`.
- Client-only (`environment: client`); never modify server behaviour or call raw GL/Vulkan — vanilla/Blaze3D paths only.
- Original code only; never read Sodium source. Touching the renderer subsystem ⇒ `"breaks": {"sodium": "*"}` + separate benchmarking.
- Every tweak off-switchable; defaults reproduce vanilla visuals (radius cap 0, entity cap 0, ingest scale 1.0).
- No FPS/performance numbers may be claimed from this change — benefit unmeasured until the benchmark harness exists.
- Release gate (DEC-0004): `JAVA_HOME=<JDK25> ./gradlew clean build` must pass before commit; version bump = own `release: vX.Y.Z` commit + annotated tag + push.

## Review Focus

- Config file missing/corrupt/out-of-range values → defaults + clamp, never crash startup.
- Settings screen opened from title vs pause menu (parent screen restore, world keeps / doesn't pause correctly).
- Radius cap larger than server-sent distance → no-op, no holes; cap changed mid-world → geometries rebuilt via `allChanged()`, no crash.
- Mixin target drift in 26.4 (signatures verified from `genSources` output) → `defaultRequire: 1` must fail loudly in dev, never silently no-op in a shipped build.
- Resize while settings screens open → widgets re-init at sane bounds; button stays on-screen.

---

### Task 1: Config + client init

**Files:**
- Create: `src/client/java/loowpo/client/config/LoowpoConfig.java`
- Modify: `src/client/java/loowpo/client/LoowpoClient.java`

**Interfaces:**
- Consumes: `FabricLoader.getInstance().getConfigDir()` → `Path` (verified in loader 0.20.1 jar).
- Produces: `LoowpoConfig.get()` singleton with public fields `enabled`, `streamingEnabled`, `streamRadiusChunks`, `entityCullingEnabled`, `entityDistanceBlocks`, `chunkIngestScale`; `load(Path)`, `save(Path)`, `clamp()`.

- [ ] Write `LoowpoConfig`: Gson load/save of `loowpo.json`, try/catch → defaults, clamp radius 0 or 2–32, entity distance 0 or 16–256, ingest scale into {0.5, 1.0, 1.5, 2.0} nearest.
- [ ] `LoowpoClient.onInitializeClient()`: load config first, log summary line; keep constructor non-private (DEC-0003 lesson).
- [ ] Compile: `JAVA_HOME=<JDK25> ./gradlew compileClientJava` → success.

### Task 2: Mixins (cap, cull, ingest scale, video-settings button)

**Files:**
- Create: `src/client/java/loowpo/client/mixin/OptionsMixin.java`
- Create: `src/client/java/loowpo/client/mixin/EntityRenderDispatcherMixin.java`
- Create: `src/client/java/loowpo/client/mixin/ChunkBatchSizeCalculatorMixin.java`
- Create: `src/client/java/loowpo/client/mixin/VideoSettingsScreenButtonMixin.java`
- Create: `src/main/resources/loowpo.client.mixins.json`

**Interfaces:**
- Consumes: `LoowpoConfig.get()` (Task 1); verified targets: `Options.getEffectiveRenderDistance()I`, `EntityRenderDispatcher.shouldRender(Entity,Frustum,double,double,double,float)Z`, `ChunkBatchSizeCalculator.getDesiredChunksPerTick()F`, `VideoSettingsScreen.addOptions()V`, shadowed `Screen.addRenderableWidget`.
- Produces: behaviours exactly as spec table; all changes gated on `config.enabled`.

- [ ] `OptionsMixin`: `@ModifyReturnValue` RETURN on `getEffectiveRenderDistance` → `min(original, cap)` iff master+streaming on and cap > 0.
- [ ] `EntityRenderDispatcherMixin`: cancellable HEAD inject → false when entity position (partial tick) is beyond cap from (camX,camY,camZ).
- [ ] `ChunkBatchSizeCalculatorMixin`: `@ModifyReturnValue` → `original * chunkIngestScale` when master on.
- [ ] `VideoSettingsScreenButtonMixin`: RETURN inject on `addOptions` → shadow `addRenderableWidget`, top-right "Loowpo Settings" button opening Task 3 screen with this screen as parent.
- [ ] `loowpo.client.mixins.json`: package `loowpo.client.mixin`, all four in `client`, `defaultRequire: 1`.
- [ ] Compile → success.

### Task 3: Settings screen

**Files:**
- Create: `src/client/java/loowpo/client/screen/LoowpoSettingsScreen.java`

**Interfaces:**
- Consumes: `LoowpoConfig.get()`; `CycleButton.onOffBuilder(...)` / `CycleButton.builder(...)` `.withValues(...)` `.create(x,y,w,h,name,listener)` (verified in 26.4 sources); `Minecraft.getInstance().gui.setScreen(Screen)`; `Minecraft.getInstance().levelExtractor.allChanged()` (verified vanilla usage).
- Produces: `new LoowpoSettingsScreen(parent)`; edits mutate config live; `onClose()` saves and, only if radius/master/streaming changed, calls `allChanged()` then restores parent.

- [ ] Screen with title widget + six cycle controls from the spec table + Done button; `extractMenuBackground` + default render loop.
- [ ] `onClose()`: `config.save(...)`, conditional `allChanged()`, `gui.setScreen(parent)`.
- [ ] Compile → success.

### Task 4: Wiring, docs, decision

**Files:**
- Modify: `src/main/resources/fabric.mod.json` (add `mixins`, `breaks.sodium`, keep depends ranges)
- Modify: `gradle.properties` (`version=0.1.0` → `0.2.0`)
- Modify: `DECISIONS.md` (DEC-0005; mark DEC-0003 superseded-in-part), `ARCHITECTURE.md`, `README.md`

- [ ] Apply edits; README documents settings file, each tweak's visual tradeoff, unmeasured-benefit caveat, Sodium incompatibility.
- [ ] Compile → success.

### Task 5: Verify + release v0.2.0

- [ ] `JAVA_HOME=<JDK25> ./gradlew clean build` → BUILD SUCCESSFUL.
- [ ] Jar check: `fabric.mod.json` expanded (version 0.1.0→0.2.0 replaced by `0.2.0`, license, breaks) + mixin classes present.
- [ ] Headless `runClient` (Xvfb, timeout): config-load log line present, no mixin-apply crash, no game crash.
- [ ] Release per DEC-0004: `git add -A`, commit `release: v0.2.0 — settings screen + render-streaming/entity/ingest tweaks`, annotated tag `v0.2.0`, push `main` + tag; verify remote HEAD == local HEAD.
- [ ] Report honestly: implemented + verified items vs NOT VERIFIED (screen visuals, FPS benefit, user's hardware).
