# Step 4: Military Core Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The simulation holds armies, squads, soldiers, craft, orders and wars of all eras as records and data, and saves them.

**Architecture:** `CivWorldState.military` is one new field with its own codec and version. Types come from data files through `MilitaryCatalog`. Four small registries hold the code kinds. A test pack with units of later eras proves that the model is data-driven.

**Tech Stack:** Java 25, Mojang codecs, JUnit, game tests.

**Spec:** M 2.1 to 2.7, 8.1, 8.2; D 1, 5, 10; S 7.1, 7.2, decision 4.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Squads: 5 to 12 soldiers, or 1 to 5 vehicles or aircraft, or one large ship.
- An unknown unit, weapon or order id never stops a load. An unknown order becomes `hold` with a message. A squad of an unknown unit becomes inactive, and its citizens go home.
- Numbers of data files are not copied into the save. Health is saved as a part of the maximum.
- No migration of old worlds.
- Switch defaults: `player_combat` = `hero`, `lone_capture` = `off`, `soldier_brain` = `rules`, `npc_portals` = `ruined`.

## Review Focus

- A citizen dies, leaves or moves to a new kingdom while it is a soldier: the squad loses it in the same step.
- The village of a soldier is annexed: the soldier record finds its citizen by the same id.
- A data pack removes a unit type between two starts: the world loads.
- Two players give an order to one squad in the same tick: the higher role wins, then the newest order.
- A kingdom disappears while it has an army or a war: no record points to it.

---

### Task 1: Records

**Files:** Create in `M/sim/military/`: `MilitaryState`, `Army`, `Squad`, `Soldier`, `SoldierId`, `SoldierState`, `CombatValues`, `Craft`, `Order`, `OrderTarget`, `SquadReport`, `Battle`, `BattleSide`, `Armies`. Modify `CivWorldState.java`. Tests: `T/sim/military/ArmiesTest.java`, `MilitaryStateTest.java`.

**Produces (all later plans use these names):**
- `record SoldierId(int villageId, int citizenId)`
- `Soldier`: `id`, `unitId`, `healthPart` (0 to 1), `position` (`Vec3d`), `experience`, `state` (`READY, WOUNDED, BROKEN, TRAPPED, MISSING, DEAD`), `ammunition`, `protectionTicks`, `lastDamage`, `attackCooldown`, `combat` (`CombatValues`)
- `record CombatValues(double maxHealth, double attackDamage, int attackInterval, double reach, String weaponId, double armour, double toughness, double knockbackResistance, double protection, double extraDamage, boolean shield)`
- `Squad`: `id`, `unitId`, `members`, `crafts` (ids), `leader`, `order`, `report`, `morale` (0 to 100), `fatigue`, `formation`, `strict`, `inactive`
- `Army`: `id`, `kingdomId`, `name`, `homeVillageId` (garrison, or null), `general`, `squads`, `strategyId`, `supplyDays`
- `Craft`: `id`, `name`, `typeId`, `kingdomId`, `motion` (`CraftMotion`), `partHealth` (map), `fuel`, `lightAmmunition`, `heavyAmmunition`, `crew` (seat to `SoldierId`), `homeVillageId`
- `record Order(String type, OrderTarget target, String formation, Limits limits, Giver giver, long tick)`; `Order.hold(Vec3d place)`
- `sealed interface OrderTarget`: `Place, Area, SquadTarget, CraftTarget, Settlement, Structure, Route, PlayerTarget`
- `record SquadReport(State state, String reason)` with `MOVING, IN_POSITION, FIGHTING, RETREATING, DONE, CANNOT`
- `Battle`: `id`, `sides` (2 `BattleSide` with army ids and reserve), `place`, `startStep`, `seed`, `near`
- `Armies.create`, `addSquad`, `enlist(state, squadId, SoldierId, unitId)`, `release`, `soldier(state, SoldierId)`, `daily(state)` (removes dead links)

- [ ] Tests: `copyIsEqualAndIndependent` for each class; `aCitizenIsInOneSquadOnly`; `squadRefusesAThirteenthSoldier`; `deadCitizenLeavesItsSquad`; `deadLeaderIsReplacedByTheLongestService`; `annexedVillageKeepsItsSoldiers`; `endOfAKingdomRemovesItsArmies`. Add `Job.SOLDIER`: `JobAssigner` never changes it, and `DailyStep` still feeds it. Commit.

### Task 2: Data files and registries

**Files:** Create `M/sim/military/type/`: `UnitType`, `WeaponType`, `WeaponClass`, `OrderType`, `EraType`, `MilitaryCatalog`, `Kinds`; `M/data/MilitaryDefinitions.java`, `M/persist/MilitaryTypeCodecs.java`; data in `civ_unit/`, `civ_weapon/`, `civ_order/`, `civ_era/`; test pack in `src/test/resources/data/testpack/`. Modify `WeaponDefinitions` (it moves into `MilitaryDefinitions`; `GunStats` becomes a part of `WeaponType`). Tests: `T/persist/MilitaryTypeCodecsTest.java`.

**Produces:**
- `UnitType` with the fields of M 2.2; `WeaponType(String id, WeaponClass weaponClass, double damage, int interval, double reach, List<Double> hitDistances, Optional<GunStats> gun, Optional<Blast> blast, String ammunition, int ammunitionPerShot)`
- `EraType(String id, int order, String theme, String commandTool, int commandRange)`; eras `medieval` 1, `gunpowder` 2, `industrial` 3, `machine` 4, `modern` 5
- `interface MilitaryCatalog { Optional<UnitType> unit(String id); Optional<WeaponType> weapon(String id); Optional<OrderType> order(String id); EraType era(String id); Collection<UnitType> units(); }`
- `Kinds.MOVEMENT`, `ORDER`, `BEHAVIOUR`, `BODY`: each `register(String, T)` and `get(String) -> Optional<T>`
- Real files: units `guard`, `swordsman`, `archer`; the 17 orders of M 2.3; the 5 eras

- [ ] Tests: `realFilesLoad`; `unitWithAnUnknownBehaviourLoadsAndHolds`; `unitWithAnUnknownWeaponIsSkippedWithAnError`; `orderOutsideTheOrderSetIsRefusedWithAReason`; `erasAreComparedByOrderOnly`.
- [ ] Replace the constant "medieval" in the six classes of the index with the era of the kingdom. A missing theme uses `medieval.json`. Commit.

### Task 3: Save

**Files:** Create `M/persist/MilitaryCodecs.java`, `T/persist/MilitaryCodecsTest.java`, `docs/adr/0068-unknown-military-ids.md`. Modify `StateCodecs.java` (`STATE_RECORD` gets `military`, through `Codec.lazyInitialized`).

- [ ] Tests, in JSON and NBT: `fullMilitaryRoundTrip`; `saveWithoutMilitaryLoadsEmpty`; `unknownOrderBecomesHold`; `unknownUnitMakesTheSquadInactiveAndSendsPeopleHome`; `brokenHealthValueStillStopsTheLoad` (the strict rule stays for all other values); `sizeOf1920SoldiersAnd320Craft` (below 1 MB before compression, report the value). Commit.

### Task 4: Wars and sides

**Files:** Create `M/sim/military/War.java`, `Wars.java`, `Sides.java`, `T/sim/military/WarsTest.java`, `docs/adr/0069-war-is-a-record.md`. Modify `RelationState` (`WAR` becomes `HOSTILE`), `Relations` (`WAR_AT` becomes `HOSTILE_AT`), `Annexation`, `AnnexRefusal`, `DiplomacySection`, `KingdomCommands`, `en_us.json`.

**Produces:** `War(int id, Set<Integer> attackers, Set<Integer> defenders, String reason, long startTick, Map<Integer, Integer> score, Set<Integer> occupied)`; `Wars.declare(state, attacker, defender, reason, tick) -> War`, `atWar(state, a, b)`, `end(state, warId)`; `Sides.relation(state, kingdomA, kingdomB) -> SELF, ALLY, NEUTRAL, ENEMY`.

- [ ] Tests: `relationOfMinus100IsNotAWar`; `alliesOfTheDefenderJoin`; `alliesOfTheAttackerDoNotJoinAutomatically`; `sameTwoKingdomsHaveOneWar`; `endOfAKingdomLeavesNoWarWithIt`; `annexationIsRefusedInAWar` and `annexationIsRefusedWhenHostile`; `enemySoldierCostsNoReputationInAWar` and `civilianStillCostsReputation`. Commit.

### Task 5: Orders, roles, switches and commands

**Files:** Create `M/sim/military/Roles.java`, `Orders.java`, `PlaytestSwitch.java`, `M/command/ArmyCommands.java`; tests `OrdersTest`, `PlaytestSwitchTest`, `G/military/ArmyCommandsGameTest.java`. Modify `MilitaryState` (roles, switches), `CivCommands.java`, `StateCodecs`.

**Produces:** `Orders.give(state, catalog, Giver, int squadId, Order) -> Result` (`Accepted`, `Refused(String reasonKey)`); `Roles.of(state, kingdomId, PlayerRef) -> RULER, GENERAL, CAPTAIN, MEMBER, NONE`; `PlaytestSwitch.value(state)`; commands `/civ playtest <switch> [value]`, `/civ army create|list|order|disband`, `/civ army spawn <unit> <count>` (operator, for tests).

- [ ] Tests: `memberCannotOrderASquad`, `captainOrdersOnlyTheirArmy`, `higherRoleWinsInTheSameTick`, `newestOrderWinsForTheSameRole`, `brokenSquadRefusesOrders`, `switchDefaults` (the four values of Global Constraints), `switchIsSaved`, `playerOfAnotherKingdomIsRefused`. Commit.

### Task 6: The proof

**Files:** Create `T/sim/military/TestPackTest.java`.

- [ ] With the test tank, test aircraft, test ship and unknown-behaviour unit: load, create, give each order of the order set, save, load, compare. Then remove the types from the catalog and load the same save: no error, squads are inactive, citizens are at home. Plan 5a adds "fight in a far battle", and plan 10 adds the screens. Commit.

**Proof:** `TestPackTest` passes in `./gradlew.bat build`.
