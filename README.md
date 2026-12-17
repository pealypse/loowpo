# Loowpo

Client-side Minecraft performance mod for **Minecraft Java 26.4, Fabric only**,
intended to compete with Sodium 0.9.4 (benchmarked only as a compiled mod;
no Sodium source is read, copied, or imitated).

**Status: v0.3.1** — Loowpo **replaces the Video Settings screen** with its
own tabbed, searchable UI (Loowpo page holds the tweaks below; vanilla options
are reorganised into General/Quality/Performance/Advanced pages). Performance
benefit is **not yet measured** — the repeatable benchmark harness is a later
step, and no FPS claim is made for this version. Loowpo hooks the
renderer/options subsystem, so it declares itself incompatible with Sodium
(`breaks` in `fabric.mod.json`): benchmark them separately, never together.

## Stack (pinned in `gradle.properties`)

| Piece | Version |
|---|---|
| Minecraft | 26.4 (unobfuscated; Mojang names, no mappings line) |
| Java (Gradle JVM + compile target) | 25 |
| Gradle (wrapper) | 9.8.0 |
| Fabric Loom (`net.fabricmc.fabric-loom`) | 1.19.7 (release pin in the 1.19 line; literal `1.19` does not resolve) |
| Fabric Loader | 0.20.1 |
| Fabric API | 0.169.3+26.4 |

## Build

Requires JDK 25 as the Gradle JVM. On this Arch-based machine JDK 25 lives
at `/usr/lib/jvm/java-25-openjdk` (the default `java` here is 27 — do not
use it for this build):

```sh
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk
./gradlew build
```

Output jar: `build/libs/loowpo-0.3.1.jar`

## Run in the dev environment

```sh
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk
./gradlew runClient
```

## Settings (in-game)

Loowpo **replaces** the Video Settings screen: clicking **Video** in Options
opens Loowpo's own screen (sidebar pages General / Quality / Performance /
Loowpo / Advanced, search box top-right, scrollable option grid). Changes are
staged — **Apply** persists them, **Undo** (or ESC) discards them, **Done**
closes once nothing is pending. Loowpo values persist to
`config/loowpo.json`; defaults reproduce vanilla visuals. The bottom-left
**Vanilla Video Settings** button opens the genuine vanilla screen if you
want it back. Every tweak is optional — set `Loowpo: Enabled` off for fully
vanilla behaviour.

| Setting | Default | What it does / tradeoff |
|---|---|---|
| Loowpo enabled | On | Master switch for every tweak below. |
| Render streaming cap | On | Gates the radius cap. |
| Stream radius | Vanilla | Caps the *effective* render distance (also fog): sections beyond are never meshed/drawn. Server chunks are untouched. Lower = less client work, terrain edge moves closer (hidden sooner by fog). |
| Entity distance cap | On | Gates the entity cap. |
| Entity distance | Vanilla | Hides entities beyond N blocks from the camera, on top of vanilla visibility. Lower = cheaper entity rendering, distant mobs/players vanish sooner. |
| Chunk ingest rate | x1.0 | Scales how fast the client asks the server to send chunk batches (multiplayer only). Below 1.0: smoother arrival, slower terrain load. Above 1.0: faster arrival, burstier. |

"Streaming" here is **render-only**: the server still generates, ticks, and
sends exactly what vanilla sends. Unseen chunks are not deleted — they
simply aren't compiled/drawn until they enter the capped radius, so turning
around never produces holes. A client mod cannot unload the server's world
on multiplayer, and this mod does not pretend to.

## Manual load test (your hardware)

1. Install Fabric Loader 0.20.1 for Minecraft 26.4.
2. Put Fabric API `0.169.3+26.4` and `build/libs/loowpo-0.3.1.jar` in `mods/`
   (**without** Sodium — Loowpo declares itself incompatible with it).
3. Launch. Expect vanilla rendering unchanged at default settings; in
   `logs/latest.log` expect a `[loowpo] settings loaded (...)` line and a
   `config/loowpo.json` file created next to your other mod configs.
4. Open Options → **Video** — you should see Loowpo's tabbed screen (not
   vanilla's). Go to the **Loowpo** page, set Stream radius to e.g. 8,
   **Apply**, **Done**, and confirm the far terrain/fog edge moves in.
   Try ESC/Undo too, and the **Vanilla Video Settings** button.

## Layout

- `src/client/java/loowpo/client/LoowpoClient.java` — loads config at startup
- `src/client/java/loowpo/client/config/LoowpoConfig.java` — persistent settings (`config/loowpo.json`)
- `src/client/java/loowpo/client/screen/LoowpoVideoSettingsScreen.java` — replacement Video Settings screen (tabbed/searchable, Apply/Undo/Done)
- `src/client/java/loowpo/client/mixin/` — the four hooks (options cap, entity cull, ingest scale, video-settings redirect)
- `src/main/resources/fabric.mod.json` / `loowpo.client.mixins.json` — metadata + mixin config
- `gradle.properties` — single source of truth for all version pins
- `LICENSE` — PolyForm Shield License 1.0.0 (see below)

## License

Loowpo's own code is licensed under the **PolyForm Shield License 1.0.0**
(see `LICENSE`). In short: any purpose is permitted *except* providing a
product that competes with this software; a patent license is included and
there is no copyleft. Minecraft, Fabric Loader, and Fabric API remain under
their own licenses — this license covers only Loowpo code in this repository.

## Releases / versioning

- The version lives only in `gradle.properties` (`version=`).
- Every version bump (e.g. `0.1.0` → `0.2.0`) gets its own commit
  (`release: vX.Y.Z — <summary>`) and an annotated tag `vX.Y.Z`.
- A version is pushed to `origin` (`https://github.com/pealypse/loowpo.git`,
  branch `main`) **only after a clean build passes**:
  `JAVA_HOME=<JDK 25> ./gradlew clean build` — plus a load sanity check when
  user-visible behavior changed. Broken/WIP states are never pushed.
- Generated output (`build/`, `.gradle/`, `run/`, logs) is never committed.
