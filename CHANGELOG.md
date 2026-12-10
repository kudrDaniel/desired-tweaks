# Changelog

All notable changes to **Desired Tweaks** will be documented in this file.

## [Unreleased]

### Improvements
- **Categorized Configuration Menus:** Grouped client and server settings into dedicated feature sub-menus (`Echo Location`, `Deafness & Concussion`, `Danger Sense`, `Treasure Map Footsteps`, and `Anvil Forging`) while preserving custom sub-screen routing for the ore highlight rules editor.

### New Mechanics & Content
- **Anvil Forging Tier Indicator & Sparks:** Added a 6-diamond progression bar (`◆` / `◇`) to item tooltips via a custom client tooltip layer, shifting color from iron-gray to mythical crimson as `RepairCost` increases (`1..6`). Forging or combining items on an anvil also emits matching cooling sparks visible to nearby players.

## Desired Tweaks v 1.1.1 (NeoForge 26.2)

### Bug Fixes & Performance
- **Large Hazard Cluster Stability & Progressive Scanning:** Capped Danger Sense cluster sizes at `64` blocks, filtered out fully enclosed interior blocks (such as deep lava lake cores), pre-selected up to `12` representative render points per cluster in the background worker, and enabled progressive partial-result publishing every `4` ticks so nearby hazards appear immediately at large scan radii.
- **Dual-Pipeline Depth Occlusion & Line-of-Sight Accuracy:** Split Danger Sense rendering into a depth-tested pipeline (`GREATER_THAN_OR_EQUAL`) for line-of-sight hazards—allowing the GPU to naturally occlude particles behind terrain, mobs, and the third-person player model—and a muted through-wall pipeline (`ALWAYS_PASS`) within the 5-block sensing radius. Updated line-of-sight checks to sample up to `4` distributed cluster points with fluid-aware raycasting (`ClipContext.Fluid.ANY`) and skipped behind-player raycasts.
- **Three-Tier Render Architecture & Smooth Transitions:** Moved line-of-sight raycasting and per-block `smoothstep` fade transitions (`1.35s` in / `1.65s` out) from the render loop to the client tick (`20 Hz`) with partial-tick interpolation, removed CPU quad sorting (`.sortOnUpload()`), and moved set copying off the main thread with a `1.50 ms` scan budget.

## Desired Tweaks v 1.1.0 (NeoForge 26.2)

### New Mechanics & Content
- **Danger Sense Potion & Glacial Barb:** Added the **Glacial Barb** crafting ingredient (crafted from 4 Cactus around a Powder Snow Bucket, returning the empty bucket) and the **Danger Sense** potion line (Regular, Extended, Strong, Splash, Lingering, Tipped Arrows).
- **Threat Cloud Visualization:** Highlights nearby hazards (cobwebs, tripwires, trapped chests, TNT, powder snow, sculk shriekers/sensors, infested blocks, and unsupported falling gravel/sand) with a crimson particle cloud within line-of-sight (`14`/`22` blocks) and through walls at close range (`5` blocks).
- **Anti-Ore Protection & Deafness Interaction:** Automatically excludes all vanilla and modded ores from Danger Sense rules, and temporarily suppresses danger perception during the 5-second Deafness tinnitus followed by a 5-second gradual recovery.
- **Ghostly Treasure Map Footsteps:** Holding a Buried Treasure Map within `8` blocks of the marked spot summons sequential ghostly footsteps curving from the player toward the buried chest, automatically hiding behind obstacles and disappearing once the chest is uncovered or opened.

### Scanning, Rendering & Memory Optimization
- **Block Tag Cache Invalidation:** Made `LevelBlockAccess` block snapshot caching thread-safe and added automatic cache invalidation on datapack tag updates (`TagsUpdatedEvent`) and world logout so custom ore tags stay up to date after `/reload`.
- **Block Interaction Queue Cleanup:** Restricted `PENDING_BLOCK_CHECKS` tracking to when the `ECHO_LOCATION` effect is active and ensured the queue is cleared when the effect expires, on world disconnect, or across dimension changes.
- **Ore Model Cache Invalidation:** Cleared `MODEL_PARTS_CACHE` upon dimension changes and hooked `DTOreRenderHandler.clearModelCache()` into the client resource reload listener (`F3 + T`) in `DTClientSetup` to prevent memory leaks and stale block textures.
- **Per-Frame Render Optimizations:** Cached the `IRIS_LOADED` mod check at class initialization and consolidated `ECHO_LOCATION` `MobEffectInstance` queries to a single lookup per frame in `onSubmitCustomGeometry`.

### Audio & Technical Improvements
- **Real-Time Tinnitus Volume:** Added live volume adjustment for the tinnitus ringing effect when changing master sound settings or mod config while the effect is active.
- **OpenAL Stability & Cleanup:** Added context validity and `ALC_EXT_EFX` capability checks along with native resource cleanup methods (`cleanup()`) for `TinnitusGenerator` and `DeafnessFilterService` to prevent driver errors on unsupported hardware.
- **Deafness Filter Optimization:** Hoisted `AL_LOWPASS_GAINHF` updates out of the per-channel loop, reset cached filter state when disconnecting from a world, and prevented unnecessary tinnitus initialization when volume is set to `0`.

## Desired Tweaks v 1.0.3 (NeoForge 26.2)

### Mod Compatibility
- **Iris Shaders Support:** Added optional integration with Iris API so Echo Location ore outlines render cleanly through walls even when a shader pack is active (without requiring Iris to be installed).

## Desired Tweaks v 1.0.2 (NeoForge 26.2)

### Performance & Improvements
- **Zero-Stutter Ore Scanning:** Implemented time-sliced incremental scanning (`1.5 ms` frame budget) using chunk section palettes (`LevelChunkSection#maybeHas`), paired with background `VoxelShape` cluster assembly.
- **Frustum Culling:** Skips rendering and geometry submission for ore clusters outside the camera's field of view, dramatically improving FPS on large scan radii.
- **Instant Block Updates:** Placing or breaking ore blocks now immediately updates or removes their highlight outline without waiting for the next scan cycle.

### UI & Localization
- **Ore Rules Editor Fixes:** Increased text field character limits (`512` chars for block IDs/tags) so long identifiers and comma-separated lists are no longer truncated at 32 characters.
- **Full Editor Localization:** Added `en_us` and `ru_ru` translations for all labels, hints, validation messages, and buttons in the Ore Rules Editor.
- **Mod Menu Icon:** Added the in-game mod icon (`iconFile`) to `neoforge.mods.toml`.

## Desired Tweaks v 1.0.1 (NeoForge 26.2)

### Bug Fixes
- Fixed an issue in the in-game Ore Highlight Rules Editor where clicking **Add Child** darkened the screen background and left newly added node buttons unresponsive until navigating to another node and back.

## Desired Tweaks v 1.0.0 (NeoForge 26.2)

### Initial Release
- Added **Pulsating Echo Shard** crafting recipe (1 Echo Shard + 4 Glowstone Dust → 4 Pulsating Echo Shards).
- Added **Echo Location** potion line (Regular, Extended, Strong, Splash, Lingering, Tipped Arrows) with sonar ore highlighting and audio clicks.
- Added **Deafness** potion line (corrupted with Fermented Spider Eye) featuring real OpenAL low-pass audio filtering, tinnitus ringing, tunnel-vision vignette, and camera disorientation.
- Added environmental **Deafness** from nearby explosions and the Warden's Sonic Boom, plus tactical Warden & mob disorientation mechanics.
- Added in-game NeoForge configuration with a custom **Ore Rules Tree Editor**.
