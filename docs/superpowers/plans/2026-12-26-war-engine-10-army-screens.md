# Step 10: Army Screens Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player commands armies from a map in the Royal screen and from a horn in the field, without commands.

**Architecture:** The server sends the armies that the kingdom may see as a new `ViewPart`. One client class, `OrderBar`, holds the nine orders. The Army tab, the horn and the raised map all use it, and all send the same payload. The server checks each order with the existing `Orders.give` and `Roles`.

**Tech Stack:** Java 25, Fabric, JUnit, game tests.

**Spec:** M 9 of the [master plan](../specs/2026-12-23-military-master-plan.md); the pictures [10a to 10d](../mockups/2026-12-23-military-ui/), approved on 2026-12-26 ([decision 1](../specs/2026-12-26-author-decisions.md)); D 10.

**Gate:** Open. The author approved the pictures.

`J` = `src/main/java/io/github/suhass3106/civilizations`, `C` = `src/client/java/io/github/suhass3106/civilizations/client`, `T` = `src/test/java/io/github/suhass3106/civilizations`.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- **The pictures decide the layout.** Compare each screen with its picture at 1920 × 1080 and GUI scale 4.
- The order bar always has nine slots. Slots 1 to 5 always mean go there, stay, attack, go back, with me. If squads of different types are selected, only slots 1 to 5 are active.
- An era changes the look of the screens, never the places or the keys.
- The client gets only what the kingdom can see. An enemy shows its approximate size and the age of the news, as in step 9.
- Colours are not sufficient: each type and each state also has a sign.
- The client sends a wish. The server decides. A refused order shows the reason of `Orders.Result`.

## Decisions of the agent

- F changes between the weapon and the horn, M raises the map, the wheel selects the squad. This is the proposal of the README of the pictures, which the author approved with 10b and 10c.
- The squad list has the parts Land, Air and Sea, and hides an empty part. Battle groups: a maximum of six groups. The wheel moves between groups if an army has more than four squads. Shift and the wheel moves between the squads of a group.
- The horn look changes with `command_tool` of the era: horn, horn and flags, field telephone, radio, data link. Out of `command_range`, slots 3, 4 and 5 are grey.
- Commands stay for tests. No screen depends on them.

## Review Focus

- The army is destroyed or its role is taken away while its screen is open: the selection goes away with a message, and no order is sent to a wrong squad.
- The player uses the number keys with the sword in the hand: the normal hotbar works.
- The player takes damage with the raised map: the map closes and the player can fight at once.
- 24 squads in one army, long names and the smallest window (854 × 480, GUI scale 2): nothing overlaps, and the list scrolls.
- The enemy leaves the view while it is selected as the target: the target becomes its last known place, with its age.

---

### Task 1: Army data for the client

**Files:** Create `J/ui/view/ArmyViews.java`, `T/ui/view/ArmyViewsTest.java`. Modify `ViewPart`, `RealmView`, `RealmViews`, `RealmModel`, `ViewDiff`, `RealmPartCodec`, the test that counts the parts.

**Produces:** in `ViewPart`: `record ArmiesPart(List<ArmyRow> own, List<SeenArmy> seen, List<ReportRow> reports)`; `record ArmyRow(int id, String name, String leader, Vec3d place, List<SquadRow> squads, double payDays, double supplyDays, Optional<Vec3d> target, List<Vec3d> route, long marchTicks, boolean canOrder)`; `record SquadRow(int id, String name, String unitId, Domain domain, int count, double morale, String state, String order, List<String> slots, double ammunition, double fuel)`; `record SeenArmy(int kingdomId, Vec3d place, int roughSize, String unitId, long ageTicks)`; `ArmyViews.of(CivWorldState state, MilitaryCatalog catalog, Kingdom kingdom, PlayerRef player, long tick)`.

- `slots` has nine entries: the order id or an empty text. `ArmyViews` makes them from the order set of the unit and the table in M 9.1.
- [ ] Tests: `ownArmyShowsAllValues`; `enemyShowsOnlyARoughSize` (rounded to 5); `unseenArmyIsNotSent`; `oldNewsHasItsAge`; `captainCanOrderOnlyItsArmy`; `memberCannotOrder`; `slotsOneToFiveAreTheSameForEachType`; `aSmallChangeSendsOnlyThisPart`; codec round trip. Commit.

### Task 2: One payload for orders

**Files:** Create `J/network/ArmyPayloads.java`, `J/military/ArmyOrders.java`; `src/gametest/.../military/ArmyOrdersGameTest.java`. Modify `CivPayloads`, `ArmyCommands`.

**Produces:** `record OrderSquads(List<Integer> squadIds, String orderId, TargetWish target)` with `TargetWish(Kind kind, int id, double x, double y, double z)`; `ArmyOrders.give(CivServer civ, ServerPlayer player, OrderSquads wish)`. `ArmyCommands` calls the same method.

- An order with a distance above `command_range` of the era is refused for slots 3, 4 and 5. A move or a march from the Army tab has no limit of range.
- `SquadMind.post` knows only a place and an area as a target now. An order with a different target is accepted, but the squad does not go there (`docs/issues.md`, step 11). Give a squad, a craft, a settlement, a player and a structure a place, and use the last known place if the target is not in view. Without this, a click on an enemy squad does nothing.
- [ ] Unit tests in `SquadMindTest`: `squadGoesToAnEnemySquad`; `squadGoesToACraft`; `squadGoesToASettlement`; `squadFollowsAPlayer`; `lostTargetUsesItsLastPlace`.
- [ ] Game tests: `rulerGivesAnOrder`; `strangerIsRefused`; `captainOfAnotherArmyIsRefused`; `chargeIsRefusedOutOfRange`; `marchWorksAtEachDistance`; `lostSquadIsRefusedWithAReason`; `tooManyOrdersInOneSecondAreRefused` (20 is the maximum). Commit.

### Task 3: The order bar and the map with a free size

**Files:** Create `C/military/OrderBar.java`, `C/military/ArmySelection.java`, `C/map/ArmyLayer.java`; `T/ui/OrderSlotsTest.java`. Modify `C/screen/MapComponent.java`, `C/screen/section/RealmSection.java`, `topic_icons.json` or the atlas that has the unit signs.

**Produces:** `OrderBar.draw(GuiGraphics, int x, int y, ArmySelection)`, `OrderBar.press(int slot)`; `ArmySelection` with the selected squads, the target and the group; `MapComponent(int width, int height)`, which replaces the square with a limit of 160 pixels.

- `ArmySelection` and the state of the slots have no Minecraft types, so unit tests can use them. Put this part in `J/ui/view/OrderSlots.java`.
- [ ] Tests: `mixedTypesUseOnlyFiveSlots`; `lostSquadLeavesTheSelection`; `wheelMovesThroughTheSquads`; `sixGroupsAreTheMaximum`; `lostTargetBecomesItsLastPlace`. Then compare the Realm map with its old look: no change. Commit.

### Task 4: The Army tab (picture 10a)

**Files:** Create `C/screen/section/ArmySection.java`. Modify `Sections`, `RoyalScreen`, `en_us.json`.

- Left: the map (182 × 142) with the order bar below it. Right: the name, the size and the leader, the squad list, pay, supplies, target, march time, and the buttons Escort, Besiege and Cut road.
- A click on the map selects the target, and slot 1 or a double click sends the march. The route shows as dots. A place without a supply line shows "No supply line there".
- Buttons for a new army, recruitment, strategy, landing, drop and suggested plans open small panels. Each one uses the service that its command uses today (`ArmyLifeCommands`, `AirDropCommands`, `PlanCommands`).
- [ ] Unit tests for the texts and the empty states: no army, no pay, no supply, an army of an ally.
- [ ] Make a picture with the existing screenshot tool or ask the author for one, and compare it with 10a. Commit.

### Task 5: The horn in the field (picture 10b)

**Files:** Create `C/hud/CommandHud.java`, `C/hud/SquadMarkers.java`, `J/military/HornItem.java`; item model and texture; `T/ui/HornRulesTest.java`. Modify `CivKeys`, `CivItems`, `SquadStatsHud`, the mixin of the hotbar.

- The horn is in the other hand. F swaps. With the horn in the main hand, the order bar replaces the hotbar, keys 1 to 9 give orders at the place or the squad that the player looks at, and the wheel selects the squad.
- Above the hearts: four small boxes with sign, number and morale. The small map (76 × 76) is in the corner at the bottom right. A yellow marker shows the target in the world and on the map.
- The horn plays its sound for players and soldiers in the range. The ruler and each captain can craft it: 1 horn of a goat and 2 copper.
- [ ] Tests: `swordKeepsTheHotbar`; `hornReplacesTheHotbar`; `lookAtAnEnemySquadTargetsTheSquad`; `lookAtTheSkySendsNothing`; `farPlayerSeesGreyFieldOrders`. Commit.

### Task 6: The raised map (picture 10c)

**Files:** Create `C/hud/RaisedMap.java`. Modify `CivKeys`, `C/map/`.

- M raises the map (138 × 158) at the right. The mouse is free, W A S D walk, and a click sends the selected order. M, Escape, damage and death close it.
- [ ] Tests of the state: `damageClosesTheMap`; `clickSendsOneOrder`; `mapKeepsTheSelection`; `openScreenClosesTheMap`. Commit.

### Task 7: Reports, war and peace (picture 10d, pictures 07 to 09)

**Files:** Create `C/screen/BattleReportScreen.java`, `C/screen/WarScreen.java`, `C/screen/PeaceScreen.java`. Modify `DiplomacySection`, `ArmyPayloads`, `J/persist/` for the saved reports.

- The report shows the result, the reasons, losses for each squad, the dead by name, lost craft and used goods. The last 20 reports of a kingdom are saved. A report opens from a toast and from the Army tab. It comes with the message, not before it.
- Declaring a war shows the reason, the strength from known news and the allies. It asks for a confirmation. The peace screen uses the terms of `PeaceCommands`. Reserve and roles (`ReserveCommands`, `RoleCommands`) get their buttons here.
- [ ] Tests: `reportComesWithTheMessage`; `oldestReportGoesAway`; `declarationNeedsTheRuler`; `peaceOfferShowsEachTerm`; `reportSurvivesSaveAndLoad`. Commit.

### Task 8: Later eras and the proof

**Files:** Modify `CommandHud`, `ArmySection`, `ArmyLayer`; textures of the field telephone, the radio and the data link.

- The Land, Air and Sea parts, fuel, ammunition, gun range, mission circles, radar contacts and the values inside a craft (speed, height, direction, fuel, damage, seats) from M 9.2.
- [ ] Tests: `eachEraHasItsTool`; `airPartShowsAircraftOfAnAirfield`; `emptyPartIsHidden`; `eachTextHasATranslation`.
- [ ] Full build and all game tests. Two players on one server: one ruler and one captain give orders to the same squad, and the higher role wins.
- [ ] Add the steps of picture 10d to `docs/to-be-tested.md`. Update the index. Commit.

**Proof:** a player recruits an army, marches, fights, uses the horn, raises the map and reads the report, and does not type a command.
