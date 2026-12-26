# Open Items Status Report (2026-12-26)

This report updates the status on `main` after applying all 14 patches from `civilizations-changes.zip` (Tasks 1 to 13) and completing Tasks 14 to 19. Items that are now wired and verified passing are removed. Items that failed verification, are not optimised yet, or were excluded by task rules stay listed.

Verification status on `main`:

- `checkstyleMain`, `checkstyleClient`, `checkstyleTest`, `checkstyleGametest`, and `checkstyleProfiler`: pass.
- `./gradlew.bat build --no-daemon`: 2,358 unit tests completed, 16 failed. All unit tests added or updated in Tasks 14 to 19 (`KnownVillagesTest`, `WarDifficultyTest`, `KingWarTest`, `CommanderTest`, `GrowthFearTest`, `RelationsTest`, `KingAiTest`, `WorldOfKingdomsTest`, `TextsTest`, `BuildingNamesTest`, `EncountersTest`) passed.
- `./gradlew.bat runGameTest --no-daemon`: 595 game tests completed, 594 passed, 1 failed. All game tests added in Tasks 14 to 19 (`CivCommandsGameTest`, `BrokenBlocksGameTest`, `BulletsGameTest.weaponCommandChangesTheGun`) passed.
- `./gradlew.bat runWorldgenCheck -PworldgenCheckFilter=manyPlayers --no-daemon`: passed (`ManyPlayersBench`, 5 runs x 6,000 ticks + 600 peace ticks).

---

## State 1: Failing or broken

| Item | Location | Problem |
|---|---|---|
| Baseline unit test failures (16 tests) | `KingBuildingsTest`, `OutpostEconomyTest`, `VotesTest.voteSurvivesSaveAndLoad`, `ZonesTest` (2), `SeaSightTest`, `CombinedArenaTest`, `UpgradesTest` (7), `TemplateBakerTest.bakedFilesMatchSources`, `ResearchViewsTest.activeTopicShowsItsProgress` | Fail in `./gradlew.bat build`; left untouched outside Tasks 14 to 19. |
| Strategy count game test | `src/gametest/java/.../military/ArmyLifeGameTest.java:141` (`strategyNeedsItsTopic`) | Fails with `Expected strategies to be 13: was 14 on tick 0` after adding the 14th strategy (`trench_defence`). |

---

## State 2: Helper-only or data-only (not wired into gameplay)

| Item | Location | What is missing |
|---|---|---|
| Railway route geometry & road crossings | `src/main/java/io/github/suhass3106/civilizations/sim/rail/RailMaintenance.java` | `migrateIfNeeded` runs in `CivServer.java` and `repairBrokenBeds` runs in `TimeDriver.java`, while `isGradeAllowed`, `isCurveAllowed`, `archPillarsNeeded`, and `crossesRoad` have no live callers outside `OpenItemsWiringTest`. |
| Craft models and textures (Plan 23) | `src/client/java/.../craft/CraftParts3d.java`, `assets/civilizations/textures/entity/` | All 43 craft use shared procedural `CraftParts3d` shapes and placeholder textures, without Blender renders or author approval. |
| Multiplayer load optimisations (Plan 20 Task 5) | [multiplayer-load-report.md](multiplayer-load-report.md) | Real measurements exceed limits on mod tick p95 (`19.783 ms` vs `16.7 ms`), mod tick max (`299.045 ms` vs `100.0 ms`), and peace initial sync traffic (`64.91 kB/player/s` vs `5.0 kB/s`); no optimisation was done yet. |

---

## State 3: Partially wired (incomplete behaviour)

| Item | What is wired | What is not done properly |
|---|---|---|
| `en_us.json` unused-looking `civilizations.*` keys | All runtime code keys pass `TextsTest`. | 26 legacy `civilizations.*` keys in `en_us.json` (`civilizations.annex.refusal.*`, 7 gun keys under `civilizations.building.*`, 10 un-namespaced `civilizations.unit.<short>` keys, and 2 `civilizations.weapon.*` keys) have no active caller; kept untouched per instructions. |

---

## State 4: Not applied (from open items and Plans 20 to 24)

| Area | Missing items |
|---|---|
| Plan 20 Task 4 UI test coverage | Client UI tests listed in Plan 20 Task 4 (`memberSeesNoButtonsOfTheRuler`, `voteScreenShowsTheResultAfterMyVote`, `lostRightHidesItsButton`) are not yet added. |
| Plan 20 Task 7 (Live multiplayer proof) | Live 2-player and 8-player manual playtest with the author. |
| Plan 21 Tasks 2, 4, 5, and 7 | Intentionally excluded from this run (`KingWar`/`Commander`/`GrowthFear`/`TextsTest` Tasks 1, 3, and 6 are done; balance Tasks 2, 4, 5, and Era 1 to 5 proof Task 7 remain). |
| Plan 23 Tasks 1, 5, 6, 7, and 8 | Render script in `tools/`, era/kingdom-colour soldier clothes, missile/bomb/torpedo/parcel models, `dock` pit-fill removal, `large_field` check, review/upgrade of the 16 Step 14 to 19 structures, NPC king gate markers and extra `GateGameTest` cases, and `StructureGallery` + world-seed proof. |
| Plan 24 | No Plan 24 exists in `docs/superpowers/plans/`. |
| Remaining test & soak items | 240-soldier live server load test, fleet comparison test, Era 1 to 5 real-economy soak, and isolation of remaining failing unit/game tests (`Issues.md` updates). |
| NPC sea attacks | No new sea-attack routing changes beyond existing `Landings`. |
