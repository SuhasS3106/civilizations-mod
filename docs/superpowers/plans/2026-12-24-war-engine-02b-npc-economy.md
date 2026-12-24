# Step 2b: NPC Economy Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Real NPC kingdoms live for 365 days with people, food and money, in 5 seeds.

**Architecture:** First the check becomes honest: it uses kingdoms that `Founding` makes from the world plan. Then NPC kings set job targets and buy what is missing. All rules are in `sim/`.

**Tech Stack:** Java 25, JUnit, worldgen check harness.

**Spec:** D 11 (step 2b), M 1.2 and 8 of M 10; rules 2 to 4 of `docs/superpowers/specs/2026-12-19-factions-territory-design.md`, 7.4.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- The limits of the check stay: no empty settlement, no negative treasury, mean approval above 35, a maximum of 8 settlements for each kingdom.
- NPC kings use the same economy as players. No free food, crowns or citizens.
- `kingdomTickCost` stays below 10 ms at p95.

## Review Focus

- All farmers die or strike: the king gives a new target the next day.
- A settlement has beds but no field: the king orders a field, and does not add people first.
- A very small settlement (4 adults): the targets are never more than the adults.
- A jump of 365 days gives the same result as 365 jumps of one day.
- A player takes the crown of an NPC kingdom: the king stops, and the targets of the player stay.

---

### Task 1: An honest check

**Files:** Modify `G/worldgen/KingdomChecks.java`, `docs/testing.md`.

The present check makes 12 citizens with no building. Without a field, `DailyStep.foodProduction` is 0. Thus the check fails for each economy, and its result says nothing about real kingdoms.

- [ ] Make the 5 kingdoms with `Founding.found`, as `TickBenchCheck.setup` does, from the first 5 cells that have sites.
- [ ] Each 30 days, add one line for each settlement to the report: citizens, food, produced, eaten, treasury, approval, jobs filled and need.
- [ ] Add a check `kingdomYearInOneJump`: `advance` for 365 days equals 365 calls of one day (`CivWorldState.equals`).
- [ ] Run seeds 1 to 5 with `"-PworldgenCheckFilter=kingdom[SY].*"`. Write the result and the first day on which each settlement fails into `docs/issues.md`. Commit: `test(kingdom): check the year with real settlements`.

### Task 2: The king sets the work

**Files:** Create `M/sim/kingdom/KingWork.java`, `T/sim/kingdom/KingWorkTest.java`. Modify `KingAi.java`, `KingOrder.java`, `KingOrders.java`.

**Produces:** `KingWork.targets(Village, SimConfig) -> EnumMap<Job, Integer>`; `KingOrder.SetTargets(int villageId, Map<Job, Integer> targets)`.

Order of the work for the living adults: farmers until production is at least 1.2 times consumption, or all field slots are full; guards, one for each 10 citizens; staff, `Staffing.required`; builders, 2 (capital 6). The rest stays idle and gathers wood. If food is less than 3 days, farmers come before all other jobs.

- [ ] Tests: `farmersFirstWhenFoodIsShort`, `targetsNeverExceedAdults` (4 adults), `tradersKeepTheirWork`, `guardForEachTenCitizens`, `playerKingdomGetsNoTargets`, `lostFarmerIsReplacedTheNextDay`.
- [ ] `KingAi.decide` adds one `SetTargets` for each village if the targets are different. `KingOrders.apply` writes them and calls `JobAssigner.assign`. Commit.

### Task 3: The king orders what is missing

**Files:** Create `M/sim/kingdom/KingBuilds.java`, `T/sim/kingdom/KingBuildsTest.java`. Modify `KingOrder.java`, `KingOrders.java`, `M/sim/growth/GrowthNeeds.java`, `M/sim/Simulation.java`.

`GrowthService` works only when the area is loaded. A far kingdom thus never builds, and it cannot get a new field.

**Produces:** `KingBuilds.next(Village, SimConfig, Function<String, Optional<BuildingDefinition>>) -> Optional<KingBuilds.Wish>`, `record Wish(String definitionId, int level)`; `KingOrder.UpgradeFar(int villageId, int buildingId)`.

- [ ] Rule for a far settlement: it does not place a new building, because the ground is not known. It upgrades an existing building of the type that `GrowthNeeds.need` names (house, field, warehouse), pays the cost and uses labour in the usual queue. The blocks appear through the backlog when the area loads.
- [ ] Before you write the code, read the Task 1 report. If no settlement fails because of missing buildings, do not do this task. Record that as a ruling in the index.
- [ ] Tests: `farSettlementUpgradesAFieldWhenFoodIsShort`, `noUpgradeWithoutCrowns`, `noUpgradeWhileTheQueueIsNotEmpty`, `noUpgradeAboveTheLastLevel`. Commit.

### Task 4: Pass the year

**Files:** Modify only the code that the report shows as the cause. Modify `docs/issues.md`, `docs/to-be-done.md`.

- [ ] For each remaining failure: find the cause in the 30-day lines, write a unit test in `T/sim/` that shows it with one settlement, correct it, and run the check again. Do not change a limit of the check.
- [ ] Run seeds 1 to 5, then `kingdomTickCost` alone. Close the entries for this check in `docs/issues.md` and `docs/to-be-done.md`. Commit.

**Proof:** `kingdomSurvivesAYear` and `kingdomYearInOneJump` pass with seeds 1, 2, 3, 4 and 5.
