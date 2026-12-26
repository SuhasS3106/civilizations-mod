# Step 22: Balance and Rules from the Author Decisions Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The game follows the decisions 3 to 9, 11, 13 and 14 of the author from 2026-12-26.

**Architecture:** A small file in the config folder changes the numbers of weapons on top of the data files. The other decisions are small changes to existing rules in `sim/`. Each task is independent, except that Task 2 needs Task 1.

**Tech Stack:** Java 25, Fabric, JUnit, game tests.

**Spec:** [Author decisions, 2026-12-26](../specs/2026-12-26-author-decisions.md).

**Gate:** None. This plan can start now, before steps 10 and 20.

`J` = `src/main/java/io/github/suhass3106/civilizations`, `T` = `src/test/java/io/github/suhass3106/civilizations`, `D` = `src/main/resources/data/civilizations`.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md): no comments in code, no Minecraft types in `sim/`, player texts in `en_us.json`, new saved fields are optional with a default.
- The code never compares the name of a unit or a weapon.
- Decisions 10 (the lava bucket is lost) and 12 (a Nether road replaces blocks) agree with the code. Do not change them.

## Decisions of the agent

- The limits for riflemen in Task 2 are first values. The author said only that 100 percent is too much.
- The price of a train, the quantity of fabric and the loss of reputation are first values.
- Fabric comes from wool. The mod has no fabric at this time.

## Review Focus

- The author writes a wrong number or a wrong name in the weapon file: the game starts, keeps the value of the data file, and tells the operator which line is wrong.
- A saved soldier has a gun whose numbers changed: the soldier uses the new numbers after the load.
- A battle has a pause of less than 3 minutes, for example a long climb: it does not end.
- A ship sinks in the middle of an ocean: no soldier swims an impossible distance.
- A player who owns the settlement breaks a block of it: no loss of reputation.

---

### Task 1: The weapon config

**Files:** Create `J/config/WeaponTuning.java`, `J/sim/military/type/WeaponChange.java`, `T/config/WeaponTuningTest.java`. Modify the loader that makes the `MilitaryCatalog`, `MilitaryCatalog`, `J/command/`.

**Produces:** `record WeaponChange(OptionalDouble damage, OptionalInt interval, OptionalDouble reach, OptionalInt shots, OptionalInt reloadTicks, OptionalDouble goodRange, OptionalDouble spreadAimed)` with `WeaponType applyTo(WeaponType weapon)`; `WeaponTuning.read(Path file, Consumer<String> error)`, which returns `Map<String, WeaponChange>`; `MilitaryCatalog.with(Map<String, WeaponChange> changes)`.

The file is `config/civilizations-weapons.json`:

```json
{ "civilizations:submachine_gun": { "damage": 2.5, "reach": 32, "good_range": 24 } }
```

- A field that is not in the file keeps the value of the data file. The game makes an empty file `{}` if none exists. Thus a later change of the data files still has an effect.
- `applyTo` multiplies each value of `hit_distances` by the new reach divided by the old reach.
- `/reload` reads the file again.
- `/civ war weapon <id>` shows the numbers. `/civ war weapon <id> <field> <value>` changes a number, writes it into the file and applies it immediately. `/civ war weapon <id> reset` removes the changes of this weapon. All need permission level 2.
- [ ] Write the tests: `missingFieldKeepsTheValue`; `hitDistancesFollowTheReach` (reach 48 to 32 changes 48 to 32 and 24 to 16); `wrongNumberKeepsTheDataValueAndReportsTheLine`; `unknownWeaponIsReported`; `emptyFileChangesNothing`; `soldiersUseTheNewDamageAfterAReload`. Run them. Expected: they fail.
- [ ] Write the code. Run the tests. Expected: they pass.
- [ ] Game test `weaponCommandChangesTheGun`: set the damage of the submachine gun to 1, fire at a target, and compare the lost health. Commit.

### Task 2: Weaker riflemen and correct bursts

**Files:** Modify `J/sim/military/battle/FarBattle.java`, `Fighter.java`; `D/civ_weapon/rifle.json`; `D/civ_calibration/default.json`. Create `T/sim/military/battle/FarBulletsTest.java`. Modify `AllErasTest`.

**Produces:** `HitResult Fighter.takeBullet(double damage, int tick, boolean shieldRaised)`. If `protectionTicks` is more than `HitRules.PROTECTED_ABOVE` after `rest(tick)`, the hit has the damage `lastDamage + damage`. `FarBattle` calls it for each shot of the class `FIREARM`.

- [ ] Write `FarBulletsTest`: three bullets of 3.5 at ticks 0, 3 and 6 take 10.5 health; two equal blows at ticks 0 and 3 count one time; a bullet at tick 12 starts a new total. Expected: the first test fails with 16.5 health and not 9.5.
- [ ] Add `takeBullet`. Expected: the tests pass, and `MixedEraTest.medievalAmbushCanStillWin`, `HelpRequestsTest.shipNearTheCoastBombards` and `ZonesTest.helpWorksInAFarBattle` fail. This occurred in the trial of 2026-12-26.
- [ ] Correct the hit chances of the class `firearm` in the calibration until these three tests pass again. Do not change the tests. Add the ground `forest` for firearms if it is missing.
- [ ] Add `riflemenDoNotCrushLaterInfantry` to `AllErasTest`, with 24 against 24 soldiers without guns, 200 battles for each pair. Limits: riflemen win a maximum of 45 percent against the assault infantry, a maximum of 35 percent against the mechanised infantry, and a minimum of 70 percent against musketeers. Expected: it fails.
- [ ] Decrease the numbers of the rifle until it passes. Try in this order and stop at the smallest change: damage 12, 10, 8; interval 16, 20, 24; reach 100, 80, 64. Scale `hit_distances` with the reach. Do not change the submachine gun or the assault rifle: the author sets the submachine gun by hand.
- [ ] Run all tests in `sim.military.battle` and the full `AllErasTest`. The later era must still win with guns in all 10 pairs. Write the old and the new numbers in the index. Commit.

### Task 3: Reasons for war and battles without an end

**Files:** Modify `J/sim/kingdom/war/WarReason.java`, `J/sim/military/Battle.java`, `J/sim/military/battle/Battles.java`, `J/persist/MilitaryCodecs.java`; tests.

- `WarReason.EASY_VICTORY` changes from 0.8 to 0.75.
- `Battle.lastHurtTick` is a new saved field, optional, with the start of the battle as its default. Each loss of health in a near or a far battle sets it. A battle ends with `BattleReport.NOBODY` when `tick - lastHurtTick` is 3600 or more. Both armies then stop their attack order and stay apart for one day, so that the same battle does not start again immediately.
- [ ] Tests: `aChanceOf75PercentIsAReason`; `aChanceOf74PercentIsNot`; `battleWithoutAHitEndsAfterThreeMinutes`; `aHitStartsTheTimeAgain`; `nearBattleEndsWithTheSameRule`; `theSameArmiesDoNotStartAgainOnTheSameDay`; `lastHurtTickSurvivesSaveAndLoad`; `oldSaveHasNoImmediateEnd`. Commit.

### Task 4: Ships that sink and routes that close

**Files:** Modify `J/sim/military/battle/SeaBattles.java`, `J/sim/military/craft/SeaRoute.java`, `J/sim/military/march/SeaMarch.java`, `SeaLookout.java`, `Marches.java`; replace ADR 0083 with a new ADR; tests.

- When a ship sinks within 48 blocks of a coast, each passenger lives with a chance of 0.5 and stands on the nearest dry place. Farther from a coast, the chance is 0.1. A free ship of the same fleet within 48 blocks takes the soldiers who live, if it has space. If no coast is within 200 blocks and no ship has space, all passengers die.
- When a wall closes the route, the army lands at the nearest free coast that it can reach and that `LandingSearch` accepts, and continues on land. If no land route to the target exists there, it lands at the coast nearest to its home and goes home. It never waits without a limit.
- [ ] Tests: `soldiersNearACoastSwim`; `mostSoldiersDrownFarFromACoast`; `anotherShipSavesSoldiers`; `noArmyWalksOnWater`; `closedRouteLandsAtTheNearestCoast`; `armyGoesHomeWithoutALandRoute`; `coastOfAFriendIsNotAnAttack`; `farFleetAndNearFleetDecideTheSame`. Commit.

### Task 5: Reputation for broken blocks

**Files:** Create `J/construction/BrokenBlocks.java`. Modify `J/config/ReputationAmounts.java`, `CivConfigModel.java`, `ConfigMapping.java`, `J/military/gun/Bullets.java`; game tests.

- A player who breaks a block that belongs to a building or a wall of a settlement of a different kingdom loses 1 point of reputation. A maximum of 5 points is lost for each settlement and day. The amount is `brokenBlock` in the config.
- Hands use `PlayerBlockBreakEvents.AFTER`. Bullets of a player use the same method `BrokenBlocks.broken(...)`.
- No loss occurs for the own kingdom, for an ally who has permission, in a war between the two kingdoms, and for wheat and other crops that existing rules already count.
- [ ] Game tests: `handBreaksABlockAndLosesReputation`; `bulletBreaksGlassWithTheSameLoss`; `ownerLosesNothing`; `warCostsNoReputation`; `dailyLimitStopsTheLoss`; `naturalGroundCostsNothing`. Commit.

### Task 6: NPC kings build portal buildings

**Files:** Modify the topic in `D/civ_topic/` that gives the portal building (add it to `king_builds`), `J/sim/kingdom/KingBuildings.java`; tests.

- A king asks for one portal building in the capital when the kingdom has the topic and has a different settlement or an ally more than 1,000 blocks away. The switch `npc_portals` keeps its two values and its default.
- [ ] Tests: `kingBuildsAPortalForAFarSettlement`; `kingBuildsNoPortalWithoutAFarPlace`; `kingBuildsOnlyOne`; `portalOfAKingOpensANetherRoad`; `KingAllErasTest` still passes. Commit.

### Task 7: Fabric and the price of a train

**Files:** Modify `J/sim/economy/Goods.java`, `D/recipe/`, `D/civ_building/field_camp.json`, `hospital.json`, `J/command/CivCommands.java` (`buyTrain`), the service that it calls, `CivConfigModel`; lang and icon; tests.

- New good `civilizations:fabric`. A worker makes 1 fabric from 2 wool in the refinery. An NPC town gets wool from the existing pasture work if it exists. If no such work exists, each stable or large field makes 2 wool each day.
- A field camp costs 10 fabric. A hospital costs 40 fabric. The existing costs stay.
- Light armour: a leather armour part for a soldier costs 1 fabric and not leather, where a unit has leather armour in its data. A shortage never stops the recruitment of militia.
- A train costs 200 crowns for the locomotive and 50 crowns for each car. The treasury of the settlement that orders it pays. The prices are in the config. A train that exists keeps its owner and costs nothing.
- [ ] Tests: `fieldCampNeedsFabric`; `hospitalNeedsFabric`; `townMakesFabricFromWool`; `npcTownGetsAHospitalInAYear` (`GrowingWorld`); `marchingArmyWithoutFabricMakesNoCamp` with a clear report; `trainCostsCrowns`; `poorSettlementGetsNoTrain`; `oldTrainStays`. Commit.

### Task 8: Proof

- [ ] `./gradlew.bat build`. Expected: exit 0.
- [ ] `./gradlew.bat runGameTest`. Expected: all required tests pass.
- [ ] `WorldOfKingdomsTest`: each war ends, and no battle is open for more than 3 minutes without a hit.
- [ ] Add the checks for a person to `docs/to-be-tested.md`: the weapon command, a ship that sinks near a coast, a tent camp, the price of a train. Close the related items in `docs/issues.md`. Write the results and the rulings in the index. Commit.
