Altering terrain generation in a Fabric mod for **Minecraft 26.2** (released June 16, 2026) centers on a layered architecture: **use composable data-driven modifiers (Lithostitched) for standard Overworld terrain/surface tweaks, Biolith or TerraBlender for biome injection, custom Java `DensityFunction`/`SurfaceRules` codecs for new math primitives, and a dedicated `ChunkGenerator`/`WorldPreset` only when replacing the entire macro-terrain engine.** Direct overrides of `data/minecraft/worldgen/noise_settings/overworld.json` silently break other worldgen mods and should be avoided.

Because Minecraft **26.1+** is completely **unobfuscated** and runs on **Java 25**, Fabric 26.2 worldgen modding also differs substantially from 1.21.x in toolchain setup, Mojang official naming, and several breaking worldgen schema changes.

## 1. Fabric 26.2 Toolchain & Unobfuscation Baseline

Minecraft 26.2 carries data version `4903`, protocol `776`, **data pack format `107.1`**, and resource pack format `88.0` ([Misode 26.2 Changelog](https://misode.github.io/versions/?id=26.2&tab=changelog)). Since 26.1 removed obfuscation, Fabric dropped Yarn and Intermediary remapping—mods compile directly against Mojang's official class and method names ([Fabric for Minecraft 26.1](https://fabricmc.net/2026/03/14/261.html)).

| Component | 26.2 Requirement | Key Change from 1.21.x |
| --- | --- | --- |
| **JDK** | Java 25 minimum | Required in `fabric.mod.json` (`"java": ">=25"`) and Gradle JVM ([Fabric for Minecraft 26.1](https://fabricmc.net/2026/03/14/261.html)) |
| **Fabric Loom** | `1.17+` (`net.fabricmc.fabric-loom`) | Use `net.fabricmc.fabric-loom` (not `fabric-loom-remap`), `implementation`/`compileOnly` (not `modImplementation`), and `jar` (not `remapJar`) ([Fabric for Minecraft 26.2](https://fabricmc.net/2026/06/15/262.html), [Loom Releases](https://github.com/FabricMC/fabric-loom/releases)) |
| **Gradle** | `9.5.1` recommended (`9.4+` min) | Required by Loom 1.17 ([Fabric for Minecraft 26.2](https://fabricmc.net/2026/06/15/262.html)) |
| **Fabric Loader** | `0.19.3+` (`0.19.0+` for enum extensions) | Includes parameter-name capture fix for unobfuscated Mixins ([Fabric for Minecraft 26.2](https://fabricmc.net/2026/06/15/262.html), [Mixins & Obfuscation](https://wiki.fabricmc.net/drafts:mixin_obfuscation)) |
| **Fabric API** | `0.150.1+26.2` – `0.161.2+26.2` | Depend on `"fabric-api"` in `fabric.mod.json` (legacy `"fabric"` ID removed); adds `fabric:remove` tag syntax ([Fabric for Minecraft 26.2](https://fabricmc.net/2026/06/15/262.html), [Fabric API Releases](https://github.com/FabricMC/fabric-api/releases)) |

IntelliJ IDEA `2025.3+` is required for Mixin tooling on 26.1+, and `mcsrc.dev` can be used to inspect unobfuscated 26.2 classes and generate Mixin/ClassTweaker snippets directly ([Fabric for Minecraft 26.1](https://fabricmc.net/2026/03/14/261.html)).

## 2. Vanilla 26.2 Terrain Pipeline & Worldgen Changes

In 26.2, `net.minecraft.world.level.chunk.status.ChunkStatusTasks` still runs separate sequential terrain stages (all stage methods became `public` in 26.2) ([NeoForged 26.2 Primer](https://docs.neoforged.net/primer/docs/26.2/)):

1. **`STRUCTURE_STARTS` / `STRUCTURE_REFERENCES`**: Places structure bounding boxes before terrain sculpting so the `beardifier` density function can flatten or blend terrain around structures.
2. **`BIOMES`**: Evaluates the `NoiseRouter` climate `DensityFunction`s (`temperature`, `vegetation`, `continents`, `erosion`, `depth`, `ridges`) to populate each chunk's biome palette.
3. **`NOISE`**: Evaluates `NoiseGeneratorSettings` (`worldgen/noise_settings/`) and its `NoiseRouter`. Positive `final_density` places `default_block` (e.g., `minecraft:stone`); negative density leaves air or `default_fluid` via aquifers below `sea_level`. `initial_density_without_jaggedness` sets preliminary surface height for aquifers and surface rules.
4. **`SURFACE`**: `NoiseBasedChunkGenerator#buildSurface` delegates to `SurfaceSystem#buildSurface`, evaluating `SurfaceRules` against `SurfaceRules.Context` (which takes `Set<Holder<Biome>>` in 26.2) to paint topsoil, stone strata, and cave bands.
5. **`CARVERS`**: Runs `worldgen/configured_carver/` cave and canyon carvers (`CaveCarverConfiguration#floorLevel` is now `public`).
6. **`FEATURES`**: Runs `worldgen/placed_feature/` entries per biome decoration step within `WorldGenRegion` (which gained `isWithinWriteZone` in 26.2).

### Key 26.2 Worldgen Additions & Breaking Changes

| Area | Primitive / Change | 26.2 Behavior & Migration |
| --- | --- | --- |
| **Density Function** | `minecraft:interval_select` (replaces `weird_scaled_sampler`) | **Breaking**: `weird_scaled_sampler` was removed in `26.2-snapshot-5`. `interval_select` takes `input`, `thresholds` (non-empty float list), and `functions` (exact length `thresholds.length + 1`). In Java, `RarityValueMapper.TYPE1/TYPE2` became `NoiseRouterData.QuantizedSpaghettiRarity#wrapRarity3d/wrapRarity2d` ([Snapshot 5](https://www.minecraft.net/en-us/article/minecraft-26-2-snapshot-5), [NeoForged 26.2 Primer](https://docs.neoforged.net/primer/docs/26.2/)). |
| **Surface Rules** | `noise_threshold` gains `is_3d` (`noise_gradient` removed) | Optional boolean `is_3d` (default `false`) enables 3D noise evaluation in surface conditions (`SurfaceRules.noiseCondition2d` / `noiseCondition3d`). **Watch-out**: `noise_gradient` was added in `snapshot-1` and **removed in `snapshot-6`**—do not use it in final 26.2 ([Snapshot 6](https://www.minecraft.net/en-us/article/minecraft-26-2-snapshot-6), [Misode 26.2](https://misode.github.io/versions/?id=26.2&tab=changelog)). |
| **Block Predicates** | `matching_biomes` | New predicate checking if a position matches a biome ID, list of IDs, or `#biome_tag` (`MatchingBiomesPredicate`) ([Snapshot 5](https://www.minecraft.net/en-us/article/minecraft-26-2-snapshot-5)). |
| **New Features** | `sequence`, `template`, `weighted_random_selector` | `sequence` runs placed features in order and aborts remaining entries if one fails; `template` places a weighted random structure template; `weighted_random_selector` replaces deprecated `RandomFeatureConfiguration` ([Misode 26.2](https://misode.github.io/versions/?id=26.2&tab=changelog), [Snapshot 6](https://www.minecraft.net/en-us/article/minecraft-26-2-snapshot-6)). |
| **Feature Breaks** | `speleothem`, `large_dripstone`, `tree`, `multiface_growth` | `pointed_dripstone`/`dripstone_cluster` renamed to `speleothem`/`speleothem_cluster`. `large_dripstone` gained `replaceable_blocks`, reduced max `column_radius` from `19` to `16`, and clamps wind offset inside neighboring chunk bounds. `tree`'s `below_trunk_provider` and `multiface_growth`'s `block` are now mandatory ([Misode 26.2](https://misode.github.io/versions/?id=26.2&tab=changelog), [Snapshot 5](https://www.minecraft.net/en-us/article/minecraft-26-2-snapshot-5), [Snapshot 6](https://www.minecraft.net/en-us/article/minecraft-26-2-snapshot-6)). |

Additional 26.1/26.2 structural shifts affecting worldgen mods:

* **Tag-or-ID-list flexibility**: `dimension_type.infiniburn`, `geode.blocks.cannot_replace`/`invalid_blocks`, `root_system.root_replaceable`, `vegetation_patch.replaceable`, and `protected_blocks` now accept a single block ID, a list of IDs, or a `#tag` ([Misode 26.2](https://misode.github.io/versions/?id=26.2&tab=changelog)).
* **Java API breaking changes**: `DensityFunction.DIRECT_CODEC`, `HOLDER_HELPER_CODEC`, and `FunctionContext#getBlender` were removed; `SurfaceRules.ConditionSource#codec` now returns `MapCodec` instead of `KeyDispatchDataCodec`; `SurfaceRules.isBiome(...)` requires `HolderGetter<Biome>`; `StructureProcessor` is now an interface whose registry holds `MapCodec` directly (`codec()` instead of `getType()`); `CubicSpline` is sealed to `Multipoint` and `Constant`; `WorldGenSettings` is a `final class` extending `SavedData` (`data/minecraft/world_gen_settings.dat`); `ChunkPos` is a Java record (`ChunkPos.containing`, `ChunkPos.pack`/`unpack`); and Overworld saves live under `dimensions/minecraft/overworld` ([NeoForged 26.1 Primer](https://docs.neoforged.net/primer/docs/26.1/), [NeoForged 26.2 Primer](https://docs.neoforged.net/primer/docs/26.2/)).
* **Vanilla 26.2 reference showcase**: The new underground **Sulfur Caves** biome (`minecraft:sulfur_caves`, `OverworldBiomes#sulfurCaves`) demonstrates 26.2's new primitives via 3D-banded sulfur/cinnabar surfaces, `speleothem` sulfur spikes, and the surface **Sulfur Spring** feature (`Small`–`Extra Large`) spawning above caves ([Minecraft 26.2 Release](https://www.minecraft.net/en-us/article/minecraft-java-edition-26-2)).

## 3. Programmatic Alteration in Fabric 26.2 (Java API, DataGen & Mixins)

### Fabric API Worldgen Scope

* **`BiomeModifications` (`net.fabricmc.fabric.api.biome.v1`)**: Mutates loaded biomes after datapack load via `BiomeSelectors` (`foundInOverworld()`, `tag(...)`) and `ModificationPhase` to add or remove placed features (`GenerationStep.Decoration`), carvers (`GenerationStep.Carving`), mob spawns, and environment attributes (`AttributesContext` replaces deprecated `EffectsContext#setFogColor`) ([Fabric API 0.155.2+26.2 Javadocs](https://maven.fabricmc.net/docs/fabric-api-0.155.2+26.2/allclasses-index.html), [Deprecated List](https://maven.fabricmc.net/docs/fabric-api-0.155.2+26.2/deprecated-list.html)). **Hard limit**: `BiomeModifications` cannot modify terrain elevation/shape (`NoiseRouter`/`DensityFunction`) or `SurfaceRules`.
* **Safe Tag Pruning (`fabric:remove`)**: Introduced in Fabric API `0.150.1+`, you can prune specific entries from biome or block tags without `"replace": true`, preserving other mods' tag additions ([Fabric for Minecraft 26.2](https://fabricmc.net/2026/06/15/262.html)):
```json
{
  "replace": false,
  "values": ["#c:overworld_carver_replaceables"],
  "fabric:remove": ["minecraft:deepslate"]
}

```


* **Data Generation (`FabricDynamicRegistryProvider`)**: Still generates JSONs under `src/main/resources/data/<namespace>/worldgen/` (`biome`, `configured_carver`, `configured_feature`, `density_function`, `noise`, `noise_settings`, `placed_feature`, `world_preset`). In 26.2, vanilla separated block/item IDs into `BlockIds`, `BlockItemIds`, and `ItemIds`, which removed `valueLookupBuilder` in Fabric DataGen ([Fabric for Minecraft 26.2](https://fabricmc.net/2026/06/15/262.html)).

### Registering Custom Java Worldgen Codecs (Unobfuscated Names)

To introduce terrain math or surface logic that vanilla JSON cannot express, register custom `MapCodec`-backed types during `ModInitializer#onInitialize()` and reference them from datapack/datagen JSONs or Lithostitched modifiers:

| Custom Component | 26.2 Registry | Key 26.2 Method & Type Signatures |
| --- | --- | --- |
| **Density Function** | `BuiltInRegistries.DENSITY_FUNCTION_TYPE` | Uses `net.minecraft.util.KeyDispatchDataCodec` (moved from `com.mojang.serialization`). Methods renamed from Yarn: `compute(FunctionContext)`, `fillArray(double[], ContextProvider)`, `mapChildren(DensityFunction.Visitor)` ([26.2.x Javadoc](https://aldak.netlify.app/javadoc/26.2.x/net/minecraft/util/class-use/keydispatchdatacodec), [Terrain Diffusion 26.2 Notes](https://github.com/GGY6061/terrain-diffusion_Unofficial-26.2-Modernisation/blob/master/PATCH_NOTES.md)). |
| **Surface Rule / Condition** | `BuiltInRegistries.MATERIAL_RULE` / `MATERIAL_CONDITION` | `SurfaceRules.RuleSource` and `SurfaceRules.ConditionSource` (`codec()` returns `MapCodec`). In 26.2 these remain inline in `noise_settings` ([26.2.x BuiltInRegistries](https://aldak.netlify.app/javadoc/26.2.x/net/minecraft/core/registries/builtinregistries)). |
| **Chunk Generator** | `BuiltInRegistries.CHUNK_GENERATOR` | Subclass `NoiseBasedChunkGenerator` (keeps vanilla noise/aquifers/caves) or `ChunkGenerator` (full custom engine). Pair with `Registries.WORLD_PRESET` ([26.2.x BuiltInRegistries](https://aldak.netlify.app/javadoc/26.2.x/net/minecraft/core/registries/builtinregistries)). |
| **Biome Source** | `BuiltInRegistries.BIOME_SOURCE` | Yarn renames in 26.2: `collectPossibleBiomes()` (was `biomeStream()`) and `getNoiseBiome(...)` (was `getBiome(...)`) ([Terrain Diffusion 26.2 Notes](https://github.com/GGY6061/terrain-diffusion_Unofficial-26.2-Modernisation/blob/master/PATCH_NOTES.md)). |
| **Features & Placement** | `BuiltInRegistries.FEATURE`, `PLACEMENT_MODIFIER_TYPE` | `Feature` and `Registries.CONFIGURED_FEATURE` remain separate in 26.2 ([26.2.x BuiltInRegistries](https://aldak.netlify.app/javadoc/26.2.x/net/minecraft/core/registries/builtinregistries)). |

### Mixin-Based Alteration in 26.2

When custom codecs and composable libraries cannot reach a hook (for example, altering base noise math globally without requiring a world preset, or tweaking vanilla carver/surface internals), mods target unobfuscated Mojang classes directly—most commonly `NoiseBasedChunkGenerator`, `NoiseChunk`, `NoiseRouter`, `SurfaceSystem`, `OverworldBiomeBuilder`, and low-level noise classes like `BlendedNoise` or `PerlinNoise` ([FarlandsOrigin](https://modrinth.com/plugin/farlandsorigin), [26.2.x Javadocs](https://aldak.netlify.app/javadoc/26.2.x/net/minecraft/world/level/biome/class-use/climate.parameter)).

Because 26.2 is unobfuscated, **no refmaps or obfuscation mappings are needed** in Mixins, and Loom disables the legacy Mixin Annotation Processor by default (re-enableable via `loom { mixin { useLegacyMixinAp = true } }`) ([Mixins & Obfuscation](https://wiki.fabricmc.net/drafts:mixin_obfuscation)).

## 4. Fabric 26.2 Library Ecosystem & Real-World Mod Patterns

### Core Compatibility Libraries on Fabric 26.2

* **Lithostitched (`1.8.0-fabric-26.2`, MIT)**: The standard composable worldgen library for 26.2 ([Modrinth](https://modrinth.com/mod/lithostitched/version/1.8.0-fabric-26.2)). Instead of replacing `overworld.json`, mods place discrete JSON modifiers in `data/<namespace>/lithostitched/worldgen_modifier/` that stitch in priority order at world load:
* `wrap_noise_router` injects or wraps `NoiseRouter` density functions without clobbering vanilla or other mods' `noise_settings`.
* `add_surface_rule` appends surface rules cleanly for targeted biomes/dimensions.
* Adds custom density functions (Fast Noise, `cellular` 2D cellular noise in `1.8.0`), `sample_density`/`sample_noise_router` placement conditions, biome/feature/template-pool/processor-list modifiers, and a `1.8.0` density-caching optimization ([Lithostitched Datapack Guide](https://lithostitched.com/lithostitched-datapack), [Modrinth 1.8.0](https://modrinth.com/mod/lithostitched/version/1.8.0-fabric-26.2)).


* **Biolith (`3.7.0-beta.1`) vs. TerraBlender (`26.2.0.0.2`)**:

| Dimension | Biolith (`3.7.0-beta.1`, Fabric 26.2) | TerraBlender (`26.2.0.0.2`, Fabric 26.2) |
| --- | --- | --- |
| **Biome Injection** | Direct climate noise-point placement, sub-biomes, full/partial biome replacement, and biome removal across Overworld, Nether, and End ([GitHub](https://github.com/TerraformersMC/Biolith)) | Weighted **Region** partitioning injected into Overworld/Nether multi-noise sources ([Modrinth](https://modrinth.com/mod/terrablender/version/KQix25Qc), [Issue #22](https://github.com/Glitchfiend/TerraBlender/issues/22)) |
| **Surface Rules** | Custom surface rules and vanilla surface overrides via Java API or datapacks ([GitHub](https://github.com/TerraformersMC/Biolith)) | Namespaced surface rule injection via `NamespacedRule` runtime dispatch ([TerraBlender Issues](https://github.com/Glitchfiend/TerraBlender/issues)) |
| **Strengths** | Automatic feature-cycle crash prevention; works alongside TerraBlender and Fabric Biome API ([GitHub](https://github.com/TerraformersMC/Biolith)) | De facto standard for large multi-loader biome packs (e.g., Oh The Biomes We've Gone); per-mod region weights |
| **Known Caveats** | Marked somewhat experimental; open issues with `Climate$RTree` null-index freezes on incompatible sources (#70) and ocean biomes overwriting caves (#43) ([Biolith Issues](https://github.com/TerraformersMC/Biolith/issues)) | Stacking many region mods shrinks/fragments biome sizes; `NamespacedRule.tryApply` allocation overhead (#242); limited End support (#209) ([TerraBlender Issues](https://github.com/Glitchfiend/TerraBlender/issues)) |

* **Utilities**: **Featurify (`2.0.9`/`2.0.10+mc26.2`)** provides config-driven feature/biome toggling with Lithostitched, Biolith, and TerraBlender compatibility ([Modrinth](https://modrinth.com/mod/featurify/version/fabric-2.0.10+mc26.2)); **Cristel Lib (`fabric-26.2-3.1.13`)** handles runtime datapacks and structure configs ([Modrinth](https://modrinth.com/mod/cristel-lib/version/fabric-26.2-3.1.13)). TeamAbnormals' **Blueprint** is not available on Fabric 26.2.

### How Real Fabric 26.2 Terrain Mods Are Built

| Mod (26.2 Fabric) | Core Architecture | Compatibility Strategy |
| --- | --- | --- |
| **Tectonic (`3.0.26–3.0.28`)** | Data-driven + **Lithostitched** density/router modifiers | Modifies standard Overworld cleanly via Lithostitched; pairing with Terralith requires **Terratonic** ([Modrinth](https://modrinth.com/datapack/tectonic/version/3.0.26-fabric-26.2)) |
| **Terralith (`2.6.3`)** | Vanilla blocks + **Lithostitched** + **Cristel Lib** | Ships both mod (with config) and datapack; adds custom presets (`Amplified + Large Biomes`, `Skylands`) ([Modrinth](https://modrinth.com/datapack/terralith/version/xPKJtK4N)) |
| **TerrainForged (`0.1.0`)** | Custom multi-core Java terrain engine + `terrainforged:terrainforged` **`WorldPreset`** | Plugs into vanilla 26.2 caves, aquifers, ores, and climate-driven biomes ([CurseForge](https://www.curseforge.com/minecraft/mc-mods/terrainforged/files/9363070)) |
| **Realistic Terrain Generation (`8.0.0-alpha.3`)** | Custom OpenSimplex2S Java engine + `rtg:rtg` **`WorldPreset`** + PinkLib | Optional Biolith & TerraBlender adapters; server-only capable since it uses vanilla blocks/biomes ([GitHub](https://github.com/Team-RTG/Realistic-Terrain-Generation)) |
| **Terrain Diffusion (`2.3.0`)** | Custom Java `DensityFunction` (`KeyDispatchDataCodec`) + custom `BiomeSource` + `WorldPreset` + 2 Mixins | ONNX-backed terrain generation with custom `dimension_type` and `noise_settings` ([GitHub Patch Notes](https://github.com/GGY6061/terrain-diffusion_Unofficial-26.2-Modernisation/blob/master/PATCH_NOTES.md)) |

### Decision Guide: Choosing Your Approach

* **Default to Lithostitched (`wrap_noise_router` + `add_surface_rule`)** if you are reshaping the standard Overworld (mountains, rivers, caves, surface strata) and want out-of-the-box compatibility with biome mods.
* **Add custom Java `DensityFunction` codecs** when your terrain math (e.g., hydraulic erosion, custom cellular/domain-warped noise, or ML/external heightfields) cannot be expressed efficiently in JSON splines.
* **Pivot to a custom `ChunkGenerator` + `WorldPreset`** if you need full control over macro-continents, non-vanilla heightmaps, or custom climate mapping—accepting that dedicated servers must explicitly set `level-type=<namespace>:<preset>` in `server.properties` before generating the world.

## 5. Practitioner Traps, Performance Pitfalls & the 26.2 → 26.3 Boundary

1. **`DensityFunction#mapChildren` infinite recursion crash**: In 26.2, leaf custom `DensityFunction` classes **must return `this`** from `mapChildren(DensityFunction.Visitor)`. Returning `visitor.apply(this)` causes `mapAll`'s `RecursiveVisitor` to loop infinitely and throw a `StackOverflowError` during chunk generation ([Terrain Diffusion 26.2 Notes](https://github.com/GGY6061/terrain-diffusion_Unofficial-26.2-Modernisation/blob/master/PATCH_NOTES.md)).
2. **Missing `dimension_type` fields cause silent preset disappearance**: Since 26.1, `dimension_type/*.json` requires `default_clock` and `has_ender_dragon_fight`. Omitting them causes custom world presets to **silently fail to appear** in the Create World screen without throwing a hard crash ([Terrain Diffusion 26.2 Notes](https://github.com/GGY6061/terrain-diffusion_Unofficial-26.2-Modernisation/blob/master/PATCH_NOTES.md)).
3. **`DensityFunction` caching traps**: Always wrap expensive 2D noise graphs in `flat_cache` (once per `4×4` column at `Y=0`) or `cache_2d` (once per `(X, Z)`), wrap 3D cell-corner graphs in `interpolated`, and use `cache_once` when a function is referenced multiple times at the same block. Never manually reference `cache_all_in_cell`—the game applies it internally to `final_density` ([Minecraft Wiki - Density Function](https://minecraft.fandom.com/wiki/Density_function)).
4. **`initial_density_without_jaggedness` vs. `final_density` divergence**: Aquifers and surface rules scan downward at `size_vertical * 4` steps for the first `Y` where `initial_density_without_jaggedness > 25/64`. Keep it generally lower than `final_density`, or you will get floating/buried structures and broken aquifer levels ([Minecraft Wiki - Custom World Generation](https://minecraft.fandom.com/wiki/Custom_world_generation)).
5. **Java 25 reflection lock on `PresetEditor.EDITORS`**: If you want a "Customize" button for a custom `WorldPreset`, `PresetEditor.EDITORS` is an immutable `static final Map`, and Java 25 blocks standard `Field.set` / `MethodHandles.findStaticSetter` on static finals (mods currently work around this via Mixin/AccessWidener or `Unsafe`) ([Terrain Diffusion 26.2 Notes](https://github.com/GGY6061/terrain-diffusion_Unofficial-26.2-Modernisation/blob/master/PATCH_NOTES.md)).
6. **Client–server sync & biome loader clashes**: Mods outputting only vanilla blocks and biomes (like RTG) can run server-only, whereas mods registering custom dynamic-registry entries (`worldgen/*`) or custom codecs must be installed on both client and server. Avoid stacking both Biolith and TerraBlender biome overhauls on the same dimension, which creates square/patchy biome borders.
7. **Critical 26.2 vs. 26.3 Documentation Trap**: `docs.fabricmc.net` defaults to **Minecraft 26.3** (released September 2026), which introduced major worldgen refactors that **do not exist in 26.2** ([Fabric for Minecraft 26.3](https://fabricmc.net/2026/09/15/263.html), [NeoForged 26.3 Primer](https://docs.neoforged.net/primer/docs/26.3/), [26.3 Snapshot 10](https://www.minecraft.net/en-us/article/minecraft-26-3-snapshot-10)):
* In **26.2**, `NOISE`, `SURFACE`, and `CARVERS` are still separate `ChunkStatus` stages (merged into `TERRAIN` in 26.3).
* In **26.2**, `BuiltInRegistries.FEATURE` and `Registries.CONFIGURED_FEATURE` are still separate (merged into `FEATURE_TYPE` in 26.3).
* In **26.2**, carvers live at `worldgen/configured_carver/` (renamed to `worldgen/carver/` in 26.3), and standalone `worldgen/material_rule/` / `material_condition/` datapack registries do not exist yet.
* In **26.2**, `cache_2d`, `flat_cache`, and `cache_all_in_cell` still exist (removed in `26.3-snapshot-10`, where `cache_once` became `cache`).



If you have a specific terrain goal in mind—such as reshaping Overworld mountains/rivers via Lithostitched, writing a custom Java `DensityFunction`, or building a full `WorldPreset`—I can put together a ready-to-compile 26.2 Fabric skeleton for it.