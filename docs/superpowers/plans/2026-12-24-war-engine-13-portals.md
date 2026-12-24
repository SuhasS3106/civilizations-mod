# Step 13: Portals Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** NPCs never use a portal of a player, they can use a Nether road, and a portal guard protects a capital. Era 1 is then complete.

**Architecture:** One mixin on `Entity.canUsePortal` stops NPCs and each vehicle with an NPC. An NPC changes the dimension only through a call of the journey code. The portal guard checks portal lighting and portal exits.

**Tech Stack:** Java 25, mixins, game tests with two dimensions, JUnit.

**Spec:** D 9 (all), D 1 (switch `npc_portals`).

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- For an NPC, the portal of a player does not exist. It goes through the blocks, and nothing occurs. A push into a permitted portal also does nothing.
- A vehicle with an NPC does not teleport, and the NPC stays in it.
- Portal guard: radius 128 blocks. "Enemy" is each player that is not a ruler or an ally. No protection when the building is destroyed or not repaired.
- The Nether has no claims, settlements or complexes. Only soldiers, messengers, horses and wagons use the road.

## Review Focus

- A player and an NPC sit in the same boat: the boat does not teleport. The player can leave it and go alone.
- An NPC on a lead, and its player goes through the portal.
- Two portal guards of enemies overlap, or the radius covers all exits: the enemy still gets a safe exit, or the portal does nothing with a message.
- The Nether is off in the server settings: no journey, no error.
- A Nether road is broken in the middle while a messenger is in it.

---

### Task 1: NPCs and portals

Checked in Minecraft 26.2: `NetherPortalBlock.entityInside` calls `canUsePortal(false)` before it calls `setAsInsidePortal`. `Entity.handlePortal` calls it again before the teleport. `LivingEntity` has its own version that calls `super`. `Entity.teleport` takes the passengers with the vehicle and does not ask them.

**Files:** Create `M/mixin/EntityPortalMixin.java`, `M/military/portal/NpcPortals.java`, `G/military/NpcPortalGameTest.java`, `docs/adr/0076-npcs-and-portals.md`. Modify `civilizations.mixins.json`.

**Produces:** `NpcPortals.isNpc(Entity) -> boolean` (`CitizenEntity`, `SoldierBody`, guards, messengers); `NpcPortals.blocked(Entity) -> boolean` (the entity or one of its indirect passengers is an NPC).

- [ ] Before the code, read `EndPortalBlock`, `EndGatewayBlock` and `Leashable` for a second way that does not ask `canUsePortal`. Record the result in the ADR.
- [ ] Game tests, each with a lit portal and 400 ticks (a mob needs no waiting time, a vehicle has a cooldown of 300): `walkingNpcStays`, `pistonPushStays`, `waterStays`, `knockbackStays`, `boatStays`, `minecartStays`, `horseStays`, `leadStays`, `soldierStays`, `messengerStays`, `endPortalStays`. Each asserts: the same dimension, alive, and still in its vehicle.
- [ ] Control tests: `emptyBoatStillTeleports`, `playerStillTeleports`, `playerCanLeaveABoatWithAnNpcAndGoAlone`, `villagerOfMinecraftStillTeleports`. Commit.

### Task 2: Journeys

**Files:** Create in `M/sim/military/portal/`: `PortalLink.java`, `PortalLinks.java`, `NetherJourney.java`; `M/military/portal/Journeys.java`, `RuinedPortals.java`; tests. Modify `MarchRoute`, `Marches`, `Messages`, `MilitaryState`.

**Produces:** `PortalLink(int id, int kingdomId, Pos overworldA, Pos overworldB, Pos netherA, Pos netherB, boolean roadReady)`; `Journeys.change(SoldierBody or CitizenEntity, PortalLink)` (it calls `teleport` direct and does not use the portal block); `RuinedPortals.permitted(state, Pos)`.

- [ ] Tests: `switchRuinedPermitsOnlyRepairedRuins`; `switchBuildingPermitsOnlyThePortalBuilding`; `routeUsesTheRoadWhenItIsFaster` (one eighth of the distance); `messengerNeedsTheFirstTopic` and `armyNeedsTheSecond`; `wagonAndHorseCanGo`; `catapultShipAndAircraftCannot`; `closedNetherMeansNoLink`; `journeyWithoutAPlayerIsANumber`; `brokenRoadStopsTheJourneyWithAReason`. Commit.

### Task 3: The Nether road

**Files:** Create `civ_building/portal_building.json`, `M/sim/military/portal/NetherRoad.java`, `M/construction/NetherRoadBuilder.java`; tests. Modify `ExecutionSettings` or the rail work queue to accept a dimension, `CitizenBodies`, `SoldierBodies` (bodies in the Nether for a journey only).

**Produces:** `NetherRoad.plan(Pos a, Pos b) -> List<RoadPart>` with straight parts and corners of the real template size.

- [ ] Before the code, list each place that uses only `server.overworld()` for bodies and work. Record the list in the index.
- [ ] Tests: `partsConnectWithNoHole`; `cornerTurnsTheRoad`; `roadGoesThroughLavaAndIsClosed`; `workContinuesOnlyInLoadedChunksOrAsANumber`; `noClaimInTheNether`; `battleInTheRoadIsNarrow`; `ambushStopsAMessenger`. Commit.

### Task 4: Portal guard

**Files:** Create `civ_building/portal_guard.json`, `M/military/portal/PortalGuards.java`, `M/mixin/PortalShapeMixin.java`, `M/mixin/NetherPortalBlockMixin.java`, `G/military/PortalGuardGameTest.java`.

**Produces:** `PortalGuards.guarding(state, Pos, PlayerRef) -> Optional<Village>`; `PortalGuards.exit(ServerLevel, BlockPos wanted, PlayerRef) -> Optional<BlockPos>`.

Checked: a fire block makes the portal in `BaseFireBlock.onPlace` through `PortalShape.findEmptyPortalShape`, and the fire does not know the player. `NetherPortalBlock.getExitPortal` finds the nearest portal in 128 blocks (overworld), or `PortalForcer.createPortal` makes one.

- [ ] Remember the player that lights a fire in the same tick (item use, fire charge, projectile owner). If nobody is known, an unknown cause counts as an enemy.
- [ ] Game tests: `enemyCannotLightAPortalInTheRadius` with a message; `rulerAndAllyCan`; `dispenserCannot`; `exitMovesOutsideTheRadius`; `portalOfTheOwnerIsNoWayAroundTheGuard`; `validInPeace`; `destroyedGuardProtectsNothing`; `damagedGuardProtectsNothing`; `exitIsSafeGround`; `rulerArrivesAtTheUsualPortal`; `twoGuardsMoveTheExitOutsideBoth`. Commit.

### Task 5: Era 1 is complete

- [ ] Run each proof of plans 2a to 13 again: full game tests, `kingdomSurvivesAYear` and `twentyKingdoms200Days` for 5 seeds, the pairs of plan 7, the bench, `kingdomTickCost`.
- [ ] Search the game for boxes: each era 1 unit, craft and building has its model or structure. List what is missing in `docs/building-list.md`.
- [ ] Two players play from day 1 to the topic Powder. Record the problems in `docs/issues.md`.
- [ ] Update the index, `docs/state-of-the-mod.md` and `docs/to-be-tested.md`. Write the plan of step 14. Commit.

**Proof:** all portal tests pass, no box is in era 1, and the author accepts era 1 for the first public release.
