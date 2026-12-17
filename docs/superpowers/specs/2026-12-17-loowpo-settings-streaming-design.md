# Loowpo settings + render-streaming tweaks — design (v0.2.0)

Approved by user 2026-12-17 (scope/streaming/entry choices). Supersedes the
sequencing in DEC-0003 (benchmark → profile → pick one); originality and
Sodium-breaks rules from DEC-0003 remain in force (see DEC-0005).

## Intent

Like Sodium, Loowpo gets its own in-game tweaks screen and settings that
actually change client behaviour. "World streaming" is implemented in the
only form a client-only mod can honestly offer: **render-only streaming** —
sections/entities beyond a configurable radius are not meshed/drawn, while
server chunk data stays loaded exactly as vanilla. The server is never
modified; multiplayer behaviour is unchanged apart from what we draw.

## Approved choices

- Scope: settings + bounded tweaks now (not profile-first).
- Streaming: render-only cap (no Bobby-style disk cache/replay, no server unload).
- Entry point: a "Loowpo Settings" button inside vanilla Video Settings
  (`VideoSettingsScreen`), opening our own `Screen`. No ModMenu/Cloth dependency.

## Config (`config/loowpo.json`, Gson, client-only)

Loaded once by `LoowpoClient.onInitializeClient()` from
`FabricLoader.getConfigDir()`; corrupt/missing/out-of-range → safe defaults
+ clamp. Every field is a real off-switch (no placebo toggles):

| Field | Default | Meaning |
|---|---|---|
| `enabled` | true | Master switch; false = fully vanilla behaviour |
| `streamingEnabled` | true | Apply the render-distance cap below |
| `streamRadiusChunks` | 0 (= vanilla) | Cap effective render distance to min(vanilla, this) when >0 (clamp 2–32) |
| `entityCullingEnabled` | true | Apply absolute entity render-distance cap |
| `entityDistanceBlocks` | 0 (= vanilla) | Hide entities beyond this many blocks from camera (clamp 16–256) |
| `chunkIngestScale` | 1.0 | Multiplier on `ChunkBatchSizeCalculator.getDesiredChunksPerTick()` (0.5/1/1.5/2.0) |

## Verified 26.4 hook points (from `genSources` decompiled jar)

- `Options.getEffectiveRenderDistance()` → `@ModifyReturnValue` cap. This one
  value feeds both `ViewArea` radius (`LevelRenderer.invalidateCompiledGeometry`)
  and `OptionsRenderState.renderDistance` (fog/world border), so the cap is
  consistent everywhere. Re-apply live via `Minecraft.levelExtractor.allChanged()`
  (the same call vanilla video settings uses after changes).
- `EntityRenderDispatcher.shouldRender(entity, frustum, camX, camY, camZ, partialTicks)`
  → cancellable `@Inject` HEAD cull using `entity.getPosition(partialTicks)`.
- `ChunkBatchSizeCalculator.getDesiredChunksPerTick()` → `@ModifyReturnValue` scale.
- `VideoSettingsScreen.addOptions()` RETURN → add button via shadowed
  `Screen.addRenderableWidget`; opens screen with `minecraft.gui.setScreen(...)`.
- Custom `Screen`: `init()` + `CycleButton.onOffBuilder/builder(...).withValues(...).create(...)`,
  `extractMenuBackground(graphics)` + default `extractRenderState` render loop,
  `onClose()` → save + apply + `gui.setScreen(parent)`.

## Compatibility / rules

- Mixins touch the renderer/options subsystem Sodium replaces → declare
  `"breaks": {"sodium": "*"}` in `fabric.mod.json` and benchmark separately
  (DEC-0003 rule). No Sodium source read; hooks are against vanilla classes only.
- Vanilla default behaviour preserved when toggles are at defaults
  (cap 0 / scale 1.0 / master on with vanilla values): no visible change.
- **No performance claim is made by this change.** Benefit is unmeasured
  until the step-2 benchmark harness exists; settings trade visuals
  (fog-edge terrain, culled distant entities, slower chunk arrival) for work.

## Non-goals

Server-side streaming/tickets/generation, disk chunk caching/replay,
replacing `SectionCompiler`/mesher wholesale, ModMenu/Cloth dependencies,
raw GL/Vulkan calls (Blaze3D/vanilla paths only).

## Verification

`JAVA_HOME=<JDK25> ./gradlew clean build`, jar inspection (mixins json,
expanded metadata incl. `breaks`), headless `runClient` (mixin apply +
config-load log lines, no crash). Screen/button visuals are the user's
hardware test: open Video Settings → "Loowpo Settings".
