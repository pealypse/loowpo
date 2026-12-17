# Loowpo

Client-side Minecraft performance mod for **Minecraft Java 26.4, Fabric only**,
intended to compete with Sodium 0.9.4 (benchmarked only as a compiled mod;
no Sodium source is read, copied, or imitated).

**Status: plan step 1 only** — an empty mod that loads. No optimizations,
no mixins, no rendering changes yet. Work stops here for confirmation
before the benchmark harness (step 2) is built.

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

Output jar: `build/libs/loowpo-0.1.0.jar`

## Run in the dev environment

```sh
export JAVA_HOME=/usr/lib/jvm/java-25-openjdk
./gradlew runClient
```

## Manual load test (your hardware)

1. Install Fabric Loader 0.20.1 for Minecraft 26.4.
2. Put Fabric API `0.169.3+26.4` and `build/libs/loowpo-0.1.0.jar` in `mods/`.
3. Launch. Expect vanilla rendering unchanged; in `logs/latest.log` expect:
   `[loowpo] client initializer ran (empty scaffold; no optimizations active)`

Do **not** treat step 1 as an optimization or a Sodium replacement: nothing
is sped up yet, and no Sodium incompatibility is declared until/unless this
mod replaces the same renderer (see `DECISIONS.md`).

## Layout

- `src/client/java/loowpo/client/LoowpoClient.java` — empty client entrypoint
- `src/main/resources/fabric.mod.json` — mod metadata (client-only)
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
