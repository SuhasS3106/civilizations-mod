# Open Items Status Report (2026-12-26)

This report updates the status on `main` after applying the six incremental patches (`cb27ee21` to `8b2d55f8`). It removes items that are now implemented and wired, keeps remaining open items, and adds gaps from Plans 20 to 24.

Verification status on `main`:

- `checkstyleMain`, `checkstyleClient`, and `checkstyleTest`: pass.
- Targeted unit tests: 86 pass, 1 fails (`OrderSlotsTest.fieldRangeRaisedMapAndEraTools()`).
- The three local edits under `src/main/templates/` (`bunker/level_1.txt`, `coal_mine/level_1.txt`, `missile_site/level_1.txt`) are restored on `main`.

---

## State 1: Failing or broken

| Item | Location | Problem |
|---|---|---|

---

## State 2: Helper-only or data-only (not wired into gameplay)

These items exist in code or data and pass unit tests, but no live server tick, planner, or screen calls them.

| Item | Location | What is missing |
|---|---|---|
| Railway geometry, repair, road crossings | `src/main/java/io/github/suhass3106/civilizations/sim/rail/RailMaintenance.java` | `migrateIfNeeded` runs in `CivServer.java`, but `isGradeAllowed`, `isCurveAllowed`, `archPillarsNeeded`, `crossesRoad`, and `repairBrokenBeds` have no callers outside `OpenItemsWiringTest`. |
| Craft models and textures (Plan 23) | `src/client/java/.../craft/CraftParts3d.java`, `assets/civilizations/textures/entity/` | All 43 craft use shared procedural `CraftParts3d` shapes and ~190-byte placeholder textures, with no Blender review mockups or author visual approval. |

---

## State 3: Partially wired (incomplete behaviour)

| Item | What is wired | What is not done properly |
|---|---|---|
| Cut-off town reports | `KnownVillages.sync` saves and updates `state.military.reports` across restarts and messenger updates. | Command output visibility for cut-off towns was not changed. |
| Kingdom rights enforcement (Plan 20 Task 1) | `Rights.has` is checked in `Members` (`INVITE`, `ROLES`) and `Roles` (`ORDER_ALL`, `ORDER_OWN`). | `RealmPayloads` and `RealmRequests` do not check `BUILD`, `TAXES`, `RESEARCH`, `TRAINS`, `RECRUIT`, `DIPLOMACY`, or `SUPPLIES`. |

---

## State 4: Not applied (from open items and Plans 20 to 24)

| Area | Missing items |
|---|---|
| Plan 20 Task 4 (Multiplayer UI) | Client screens and networking: `MembersSection.java`, `VoteScreen.java`, `VoteToast.java`, `MemberPayloads.java`, and `ArmySection` order-giver display. |
| Plan 20 Task 5 (8-player benchmark) | `ManyPlayersBench.java` and `docs/multiplayer-load-report.md`. |
| Plan 20 Task 6 & 7 (Abuse & live proof) | `HostileClientGameTest.java`, multiplayer test script in `docs/to-be-tested.md`, and live 2-player / 8-player server verification. |
| Plan 21 (Balance and texts) | The [plan](superpowers/plans/2026-12-26-war-engine-21-balance-and-texts.md) is written. It is not implemented. Tasks 1 to 6 can start now. |
| Plan 22 (Game tests & world soak) | `weaponCommandChangesTheGun`, `BrokenBlocks` game tests (`handBreaksABlockAndLosesReputation`, `bulletBreaksGlassWithTheSameLoss`, etc.), `WorldOfKingdomsTest` 3-minute check, and `runGameTest` / `docs/issues.md` updates. |
| Plan 23 Task 1, 5, 6, 7, 8 | Picture render script in `tools/`, era/kingdom-colour soldier clothes, missile/bomb/torpedo/parcel models, `dock` pit-fill removal, `large_field` check, review/upgrade of the 16 Step 14 to 19 structures, NPC king gate markers and `GateGameTest` tests (`gateOfAKingCloses`, `citizensUseTheOpenGate`, `ramBreaksTheGateOfAKing`), and `StructureGallery` + world-seed proof. |
| Plan 24 | No Plan 24 exists in `docs/superpowers/plans/`. |
| Remaining test & soak items | 240-soldier live server load test, fleet comparison test, Era 1 to 5 real-economy soak, and isolation of flaky `runGameTest` batches. |
| NPC sea attacks | No new sea-attack routing changes beyond existing `Landings`. |
