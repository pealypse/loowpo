# DECISIONS.md

Append-only log of choices that shape this project. Its job: stop agents (and humans) from re-debating, undoing, or "improving" deliberate choices, and explain why things are the way they are.

## Rules

1. **Append only.** Never edit or delete an existing entry. The one allowed change to an old entry is updating its `Status` line to `Superseded by DEC-XXXX`.
2. **Number sequentially.** Next ID = highest existing ID + 1. Never reuse an ID.
3. **Newest at the bottom.**
4. **Log a decision when** any of these happen:
   - A technology, library, tool, format, or service is chosen or rejected
   - A structural or architectural approach is chosen over alternatives
   - A tradeoff is knowingly accepted (speed vs. safety, scope cut, known limitation)
   - The user overrides a default or an earlier decision
   - A conflict between `AGENTS.md`, `ARCHITECTURE.md`, and a request is resolved
   - A convention is established that is not obvious from the code
   - Something is deliberately **not** done, and a future reader would wonder why
5. **Do not log** routine implementation details, bug fixes with no design impact, or anything already obvious from the code.
6. **Be specific and short.** Each entry should be readable in under a minute. Include the alternatives that were rejected and why, because that is the part people forget.
7. **Respect decisions.** Before changing anything an `Accepted` decision covers, stop and ask the user. If they agree, add a new entry that supersedes the old one.
8. **Agents may propose** entries. When the user states a decision in conversation, the agent records it in the same change that implements it.
9. `Status` is one of: `Accepted`, `Superseded by DEC-XXXX`, `Deprecated`.

## Entry template

```
### DEC-XXXX: <short decision title>
- **Date:** YYYY-MM-DD
- **Status:** Accepted
- **Decided by:** <user / agent proposal approved by user / etc.>
- **Context:** <the situation and constraints that forced a choice>
- **Decision:** <what was chosen, stated plainly>
- **Alternatives rejected:** <option: reason; option: reason>
- **Consequences:** <what this makes easier, harder, or off-limits; what to watch>
- **Affects:** <files, components, or areas>
```

---

## Log

### DEC-0001: Adopt the AGENTS.md / ARCHITECTURE.md / DECISIONS.md workflow
- **Date:** 2026-12-17
- **Status:** Accepted
- **Decided by:** User
- **Context:** AI agents working across sessions lose project understanding, change one place and miss dependents, repeat mistakes, and claim completion without proof. Prose reminders in chat do not persist. Stack and tool vary across projects, and work includes non-code tasks, so the mechanism must be universal.
- **Decision:** Three root files govern all agent work. `AGENTS.md` is the universal operating contract (understand, plan, execute with impact analysis, verify with evidence, report). `ARCHITECTURE.md` is the verified project map including commands, sources of truth, and the coupling map. `DECISIONS.md` is this append-only log of choices. Agents read all three at session start, bootstrap `ARCHITECTURE.md` when it is marked UNINITIALIZED, and update the files in the same change that makes them stale.
- **Alternatives rejected:** Per-tool rules files only (not portable across tools or stacks); one large combined file (bloated, partially ignored, mixes universal rules with project facts); chat-only instructions (do not persist between sessions).
- **Consequences:** Every agent session starts with a read step and ends with a verification report. Project facts must be kept current or the system degrades. `AGENTS.md` stays project-agnostic so it can be copied unchanged to any project; only its Lessons section grows.
- **Affects:** `AGENTS.md`, `ARCHITECTURE.md`, `DECISIONS.md`, and all agent-driven work in this project.

### DEC-0002: Fabric 26.4 stack — pin Loom 1.19.7 release, split client sources, include Fabric API
- **Date:** 2026-12-17
- **Status:** Accepted
- **Decided by:** User (spec: Java 25, Gradle 9.8.0, Loom 1.19 line, Loader 0.20.1, MC 26.4 unobfuscated) + agent implementation choice within it
- **Context:** User spec names the Loom "1.19" line but the literal version `"1.19"` does not resolve on Fabric Maven (404, absent from marker index; published versions start at 1.19.1). Fabric's example-mod 26.4 pins `1.19-SNAPSHOT` (moving snapshot) and Fabric API `0.169.3+26.4`, which its comments call "technically optional". Reproducible builds need a pinned release.
- **Decision:** Plugin `net.fabricmc.fabric-loom` version `1.19.7` (latest resolvable 1.19-line release on Fabric Maven, verified by an actual build). Split environment source sets with the sole entrypoint in `src/client/java`. Include Fabric API `0.169.3+26.4` as a dependency (template default; expected to be wanted by later steps) and declare `fabric-api: *` in `fabric.mod.json`. Gradle JVM is JDK 25 (`JAVA_HOME`); compile target `release = 25`. No `mappings` line, no remap plugin/tasks.
- **Alternatives rejected:** `loom_version=1.19` (does not resolve); `1.19-SNAPSHOT` (what example-mod pins — moving target, rejected for reproducibility); omitting Fabric API (viable for an empty mod — `ClientModInitializer` lives in Loader — but template includes it and later work will likely need it; dropping it later is a one-line change); single main source set (split sets are the verified 26.4 template shape for a client-only mod).
- **Consequences:** Builds are reproducible; changing versions means editing the single pin block in `gradle.properties` plus the hand-mirrored `depends` ranges in `fabric.mod.json`. The mod jar now requires Fabric API at runtime (per `depends`), so manual testers must install it alongside.
- **Affects:** `settings.gradle`, `build.gradle`, `gradle.properties`, `gradle/wrapper/`, `src/main/resources/fabric.mod.json`, `README.md`, `ARCHITECTURE.md`.

### DEC-0003: Step 1 is an empty loading mod only; originality constraint; Sodium incompatibility deferred until renderer work
- **Date:** 2026-12-17
- **Status:** Superseded in part by DEC-0005 (sequencing only — originality + Sodium-breaks rules reaffirmed there)
- **Decided by:** User (plan steps 1–4 and rules)
- **Context:** User plan: (1) empty mod that loads, stop for confirmation; (2) repeatable benchmark; (3) profile vanilla, propose three bottlenecks, user chooses; (4) one optimization at a time with off-switch, before/after benchmark, remove if gain is within noise. Sodium is PolyForm Shield (bars use for competing products), so its source must not be read, copied, or closely imitated; it may be used compiled-only for benchmarking. A future step may replace the same renderer Sodium replaces — user rule: then declare incompatibility and benchmark separately.
- **Decision:** Ship only `LoowpoClient.onInitializeClient()` logging one line. No mixins, no Blaze3D/rendering code, no performance claims. No `breaks` declaration against Sodium yet (nothing is replaced, so nothing conflicts). Mod id defaults to `loowpo` (workspace name; one-block rename per ARCHITECTURE coupling map). Entrypoint classes must have non-private constructors (Loader reflection; proven by the first headless run crash, fixed before delivery).
- **Alternatives rejected:** Adding a `breaks: sodium` now (premature — would forbid harmless coexistence during benchmark setup); starting any optimization before the benchmark harness exists (unmeasurable claims forbidden by user rules); reading Sodium source for "reference" (license + user originality rule).
- **Consequences:** Step 1 proves only: toolchain, pins, packaging, and Loader entrypoint all work on MC 26.4. FPS/memory/chunk-build numbers remain entirely unmeasured until step 2. Any future renderer replacement must simultaneously add the Sodium `breaks` declaration and its own DEC entry.
- **Affects:** `src/client/java/loowpo/client/LoowpoClient.java`, `src/main/resources/fabric.mod.json`, `README.md`, `ARCHITECTURE.md`.

### DEC-0004: Adopt PolyForm Shield 1.0.0; version → clean-build → commit/tag/push release policy
- **Date:** 2026-12-17
- **Status:** Accepted
- **Decided by:** User (commit every version bump; download a suitable license; push every clean working build to github.com/pealypse/loowpo; already logged in via GitHub CLI) + agent license choice
- **Context:** The project's stated purpose is to compete with Sodium, whose PolyForm Shield license bars using its code for competing products. Common mod licenses were checked against primary texts/repo guidance: MIT (most common on Modrinth) and Apache-2.0 are permissive and would let any competitor, including Sodium, reuse Loowpo code in a competing product; LGPL-3.0 (common for performance mods) is copyleft but still permits competing products; plain GPL has linking problems with proprietary Minecraft. Remote `pealypse/loowpo` exists, is public and empty; `gh` is logged in as `pealypse`.
- **Decision:** `LICENSE` is the official PolyForm Shield License 1.0.0 text downloaded from polyformproject.org, plus `Required Notice: Copyright (c) 2026 pealypse (https://github.com/pealypse/loowpo)`; SPDX id `PolyForm-Shield-1.0.0` mirrored in `fabric.mod.json`. Releases: version only in `gradle.properties`; every bump gets a dedicated commit `release: vX.Y.Z — <summary>` and annotated tag `vX.Y.Z` on branch `main`, pushed to `origin` (https://github.com/pealypse/loowpo.git) only immediately after `./gradlew clean build` under JDK 25 passes (plus a load sanity check when user-visible behavior changed). Never push broken/WIP states; generated dirs (`build/`, `.gradle/`, `run/`, logs) are never committed. First release under this policy is v0.1.0. This is an engineering choice, not legal advice.
- **Alternatives rejected:** MIT (simplest/OSI-open, but permits competitor reuse); Apache-2.0 (same permissive reuse, plus patent grant); LGPL-3.0 (copyleft obligations and linking complexity while still allowing competition); GPL-3.0 (Minecraft linking problem without an exception); all-rights-reserved/private-only (user wants the code pushed to GitHub for testing/sharing).
- **Consequences:** Anyone may view, run, and modify the code for non-competing purposes (patent license included, no copyleft); providing a competing product based on this code is not permitted — mirroring, independently, the protection Sodium applies to its own code. Shield is source-available, not OSI open source: if OSI-open permissive licensing is ever preferred instead, supersede this entry before external contributors accumulate (relicensing needs contributor consent). Because the repo is public and pushes are forever once fetched, the clean-build gate matters.
- **Affects:** `LICENSE`, `src/main/resources/fabric.mod.json`, `README.md`, `ARCHITECTURE.md`, `DECISIONS.md`, git history/tags and `origin`.

### DEC-0005: Settings + bounded tweaks now; render-only streaming cap; vanilla video-settings entry; Sodium breaks declared
- **Date:** 2026-12-17
- **Status:** Accepted
- **Decided by:** User (chose: settings + bounded tweaks now over profile-first; render-only cap over cache-replay; vanilla video-settings button over ModMenu)
- **Context:** User overrode DEC-0003's sequencing (benchmark → profile → pick one) and asked for all optimizations, world streaming ("only load what the player sees"), and Sodium-style settings. Full server-side streaming is impossible for a client-only mod on multiplayer (server owns generation/ticking/sending; verified in tickets/loading research) — the achievable form is capping what the client compiles/draws. Research verified the 26.4 hooks: `Options.getEffectiveRenderDistance()` feeds both `ViewArea` radius and fog state; `levelExtractor.allChanged()` re-applies it live.
- **Decision:** Ship v0.2.0 with: persistent `config/loowpo.json` (master enable, streaming enable + radius cap in chunks, entity distance cull toggle + cap in blocks, chunk-ingest rate scale), a "Loowpo Settings" button injected into vanilla `VideoSettingsScreen` opening our own screen, and four mixins (`Options`, `EntityRenderDispatcher`, `ChunkBatchSizeCalculator`, `VideoSettingsScreen`). Defaults reproduce vanilla visuals (cap 0, entity cap 0, scale 1.0). Because these hooks touch the renderer/options subsystem Sodium replaces, declare `"breaks": {"sodium": "*"}` and benchmark separately per DEC-0003's rule, which otherwise stays in force (originality, no unmeasured claims). No ModMenu/Cloth dependency; no server changes; no disk chunk cache.
- **Alternatives rejected:** Profile-first sequencing (user override); Bobby-style cache-and-replay beyond server view-distance (stale terrain, no entities at distance, large scope); ModMenu entry point (user chose vanilla button — also avoids a release-candidate-only dependency); replacing the section mesher wholesale (unmeasured, high breakage risk — deferred until profiling).
- **Consequences:** Users can trade visual range/pop-in for client work from one screen, with every tweak off-switchable. Performance benefit remains **unmeasured** until the benchmark harness is built — v0.2.0 must not be described as faster. Mixin targets are private/internal vanilla APIs and may break on game updates; `defaultRequire: 1` makes that loud in dev.
- **Affects:** `src/client/java/loowpo/client/**`, `src/main/resources/fabric.mod.json`, `src/main/resources/loowpo.client.mixins.json`, `gradle.properties`, `README.md`, `ARCHITECTURE.md`, `DECISIONS.md`, git release `v0.2.0`.

### DEC-0006: Replace the Video Settings screen itself (redirect + tabbed UI); fix non-cancellable RETURN mixins
- **Date:** 2026-12-17
- **Status:** Accepted
- **Decided by:** User (rejected add-a-button-to-own-screen; wants the video settings UI/UX itself changed like Sodium; reported the v0.2.0 in-world crash)
- **Context:** Two defects in v0.2.0. (1) Crash (user stack trace): `CancellationException: The call getDesiredChunksPerTick is not cancellable` from `ChunkBatchSizeCalculatorMixin` — `@Inject(RETURN)` handlers called `CallbackInfoReturnable.setReturnValue` (which cancels) without `cancellable = true`; the chunk-batch handler fired on the first batch in-world despite scale 1.0, and `OptionsMixin` had the identical latent bug. Headless title-screen runs missed both because neither handler fires meaningfully there. (2) Entry point: user wants the Video Settings screen itself replaced (Sodium-style: public descriptions describe a redirected screen with grouped pages, search, and deferred Apply/Undo), not a button opening a separate screen.
- **Decision:** Intercept `OptionsScreen.openScreenButton` for `options.video` and open `LoowpoVideoSettingsScreen extends VideoSettingsScreen` with an original tabbed/searchable/scrollable UI (General/Quality/Performance/Loowpo/Advanced pages over the real vanilla `OptionInstance`s, deferred Apply/Undo/Done, ESC clears search or undoes, plus a "Vanilla Video Settings" escape-hatch button). Delete the v0.2.0 button mixin and separate settings screen. Fix both RETURN mixins: `cancellable = true` and only `setReturnValue` when the value actually changes (cap below original; ingest scale != 1.0). Implementation is original code against vanilla 26.4 APIs (`genSources`); Sodium was used only via public high-level descriptions of its screen concept — no Sodium source was read, copied, or imitated (`breaks: sodium` from DEC-0005 stands).
- **Alternatives rejected:** Keeping the separate screen behind a button (user explicitly rejected); appending a Loowpo section to the vanilla list (does not change the UI/UX); MixinExtras `@ModifyReturnValue` (extra dependency — plain cancellable injects suffice); ModMenu screen (superseded by the vanilla-button choice in DEC-0005 and this decision).
- **Consequences:** While Loowpo is installed, Video Settings always opens the Loowpo UI; the vanilla screen remains reachable via the in-screen escape-hatch button. Option changes are staged by snapshot comparison: Apply persists (`options.save()` + `loowpo.json` + `allChanged()` when geometry-affecting values changed), Undo/ESC restores snapshots. New failure surface is screen-internal (widget layout at small GUI scales, search/scroll state) — needs the user's hardware pass; mixin-apply and handlers are headless-verifiable.
- **Affects:** `src/client/java/loowpo/client/screen/LoowpoVideoSettingsScreen.java`, `mixin/VideoSettingsRedirectMixin.java`, `mixin/OptionsMixin.java`, `mixin/ChunkBatchSizeCalculatorMixin.java`, deleted `LoowpoSettingsScreen`/`VideoSettingsScreenButtonMixin`, `loowpo.client.mixins.json`, `gradle.properties`, docs, git release `v0.3.0`.
