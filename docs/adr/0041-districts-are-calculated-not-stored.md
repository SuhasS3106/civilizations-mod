# 0041 Districts are calculated, not stored

ADR 0124 replaces points 3 and 4 of the decision. `FirstOwners` does not exist now.

## Context

Each kingdom controls settlement districts around its towns and resource districts in nearby forests, jungles and rocky land. A world has thousands of chunks before players explore them, and kingdoms can be inactive until a player comes near. Saving every chunk or district border in `state.dat` would grow the save file with the size of the explored map and would need migration whenever terrain or sites change.

## Decision

District shapes are calculated from the world seed, and the state stores only ownership changes.

1. **Settlement districts use costed reach.** `Reach` searches chunks in 4 directions from each settlement site up to a cost limit. Biome changes and rivers raise the cost, and oceans block the search. Ties break by parsed `SiteKey` order.
2. **Resource lands split large biomes deterministically.** `ResourceLands` partitions the world into 32 × 32 chunk tiles with random centers, computes Voronoi regions, excludes chunks touched by settlement pads, and keeps 4-connected components of 64 chunks or more. Resource lands take priority over settlement reach.
3. **First owners come from the plan.** `FirstOwners` gives adjacent resource lands to the kingdom with the longest shared border (up to `startResourceLands`). Remaining lands go to a nearby NPC capital on even hashes when `npcOwnsResourceLand` is enabled, written once at world creation (`AUTO` = on for singleplayer, off for dedicated servers).
4. **Live state stores only exceptions.** `CivWorldState.claimedLands` maps claimed resource keys to kingdom ids, and moving a village via `Kingdoms.addVillage` moves its settlement district immediately in `Territory`.
5. **The server thread never waits.** `TerritoryService` reads only cached results and dispatches misses to the planning pool.

## Consequences

- `state.dat` stays small regardless of how far players travel.
- Changing `Reach` costs, `ResourceLands` tile rules, or `FirstOwners` hashing alters borders in unclaimed territory for existing seeds.
- The first entry into a new chunk returns empty territory until the background planner finishes, so border UI and listeners must tolerate an empty lookup for a few ticks.
