# War engine: plan index

**Specs, the newest is correct:**

1. [Decisions of 2026-12-24](../specs/2026-12-24-war-engine-author-decisions.md) ("D" in the plans)
2. [Military master plan](../specs/2026-12-23-military-master-plan.md) ("M")
3. [Soldier AI](../specs/2026-12-23-soldier-ai-design.md) ("S")
4. [War engine decisions](../specs/2026-12-19-war-engine-decisions.md) ("W")

The step numbers are those of D 11. Read this file before each plan. Record progress and rulings at the end of this file, in the commit that completes a task.

## Plans of era 1

| Step | Plan `2026-12-24-war-engine-…` | Gives | Needs |
|---|---|---|---|
| 1 | No plan. In progress. | Clean test suite, first multiplayer test | none |
| 2a | `02a-load-test.md` | `SoldierBody`, a report for 240 soldiers | 1 |
| 2b | `02b-npc-economy.md` | NPC settlements that live for a year | 1 |
| 2c | `02c-musket.md` | A musket with flying bullets | 1 |
| 3 | `03-craft-test.md` | Aircraft, tank and ship as boxes, highest safe speed | 2a |
| 4 | `04-core.md` | Records, data files, orders, wars, saves, switches | 2a, 2c, 3 |
| 5a | `05a-far-battles.md` | Hit prediction, far battles, battle simulator | 4 |
| 5b | `05b-research.md` | Knowledge, research, tree screen | 4 |
| 5c | `05c-gun-table.md` | Gun table, attachments, enchantments, gunsmith | 2c, 5b |
| 6 | `06-soldier-ai.md` | Decisions of soldiers and squads, better guards | 4 |
| 7 | `07-near-battles.md` | Near battles, handover, calibration | 5a, 6 |
| 7b | `07b-brains.md` | Trained networks for soldiers and squads | 7 |
| 8 | `08-army-life.md` | Camp, pay, supply, marches, military complex, export | 7, 5b |
| 9 | `09-messengers.md` | Messengers, reports, frozen panels, sleep | 8 |
| 10 | `2026-12-26-war-engine-10-army-screens.md` | Command UI | 9 and the review of the author |
| 11 | `11-medieval-craft.md` | Medieval units and craft, siege weapons, gate, deposits | 3, 8 |
| 12 | `12-war.md` | War reasons, siege, occupation, peace, NPC commander | 2b, 9, 11 |
| 13 | `13-portals.md` | NPC portal rule, Nether road, portal guard | 9, 12 |

Steps that can run at the same time: 2a, 2b and 2c. Then 5a, 5b and 6. The larger settlements design must supply its lots before step 8.

## Plans of eras 2 to 5

The agent wrote these plans on 2026-12-25, before their gates opened, because the author asked for them. No code exists for them. The names of the files start with `2026-12-25-war-engine-`.

| Step | Plan | Content | Needs |
|---|---|---|---|
| 14 | `14-gunpowder-era.md` | Soldiers with guns, unit upgrades, arsenal, cannon, star fort, sailing warship | 11, 12, 13 |
| 15 | `15-industrial-era.md` | Claims of coal and oil, steel, machine guns, cover and trenches, telegraph, armoured train, ironclad, balloon | 14. Tasks 1 to 3 can start now. |
| 16 | `16-air.md` | Oil well, fuel, airfield, flight, missions, air fight, anti-air, radio | 15 |
| 17 | `17-tanks-and-modern-sea.md` | Vehicle path, tanks, bunkers, mines, submarine, carrier | 16 |
| 18 | `18-combined-operations.md` | Requests, battle plans, landings, paratroopers | 17 |
| 19 | `19-modern-era.md` | Radar, missiles, jets, helicopter, drone, modern ships | 18 |

Before you start one of these plans:

- Compare its class names with the code. The code can change before the gate opens.
- Read its section "Decisions of the agent". The author accepted these points for now on 2026-12-26.
- Correct the numbers of the work if the calibration of the first gun in step 14 takes more time than one task.

## Plans of 2026-12-26

The author answered 18 open questions on 2026-12-26 ([decisions](../specs/2026-12-26-author-decisions.md)). No code exists for these plans. The names of the files start with `2026-12-26-war-engine-`.

| Step | Plan | Content | Needs |
|---|---|---|---|
| 22 | `22-author-decisions.md` | Weapon config, weaker riflemen, wars and battles, ships, reputation, portals of kings, fabric, price of trains | Nothing. Do this first. |
| 10 | `10-army-screens.md` | Army tab, order bar, horn, map, reports, battle groups | Nothing. The concepts are approved. |
| 23 | `23-models-and-structures.md` | Models of all craft, missing levels of buildings | Nothing. The author approves each group. |
| 20 | `20-large-multiplayer.md` | Rights, votes, offline kingdoms, 8 players | Task 4 needs step 10 |
| 21 | `21-balance-and-texts.md` | War difficulty, strength of armies, fear of large kingdoms, balance and length of the eras, all texts | Tasks 1 to 6 can start now. Task 7 needs steps 10, 20, 22 and 23. |

Steps 22 and 23 have numbers after 21, but they do not wait for it. Step 21 ends after them, because its proof needs the full game.

No step of the build order waits for a plan.

**What protects these steps from a redesign:** the test pack of plan 4 contains a test tank, a test aircraft, a test ship and a unit with an unknown behaviour. It runs in each `./gradlew.bat build`. A step from 14 to 19 can add the classes and the changes that its plan names. If it needs a different change of the core in `sim/military/`, stop and report it to the author (M 10, step 17).

## Before you start

- On 2026-12-25 all war branches were merged into `main`. Make new branches from `main`.
- Make one branch for each plan: `war/<step>`. Merge a branch only when its proof passes.
- Step 2a and step 3 are gates. If 2a fails after all actions of M 8.3, stop and ask the author.

## Facts from the code (checked on 2026-12-24)

- Citizen ids are unique in one village only. A soldier id is thus the pair (village id, citizen id).
- `StateCodecs.CITIZEN` and `KINGDOM_CORE` have 16 fields. They are full. `STATE_RECORD` has 11 and `DIPLOMACY` has 8.
- `Mob.serverAiStep` is `final`. To remove its fixed work, a mixin is necessary.
- `LivingEntity.lastHurt` is protected. A hit in the protection time does `damage - lastHurt`, and does nothing if `damage <= lastHurt`.
- `NetherPortalBlock.entityInside` and `Entity.handlePortal` both ask `Entity.canUsePortal`.
- `kingdomSurvivesAYear` makes settlements with 12 citizens and no buildings. Plan 2b corrects this first.
- The era text "medieval" is a constant in six classes: `ResourceHud`, `CoronationScreen`, `PreCrownScreen`, `Theme`, `CivToast` and `ViewSync`.
- `Relations.WAR_AT` gives `RelationState.WAR`. `Annexation` reads it.

## Shared rules (each plan includes them)

- No comments in Java. Checkstyle fails on them.
- `sim/` imports no `net.minecraft`, `com.mojang` or `net.fabricmc` type (`CoreIsolationTest`).
- Each saved class has `copy`, `equals` and `hashCode` with all fields. Each new saved field uses `optionalFieldOf` with a default.
- The mod never loads or forces a chunk for a far battle, a march or a messenger.
- All numbers of units, weapons, orders and topics are in data files. Code never compares era names or unit names.
- No code contains an assumed size of a structure. It reads the template.
- All orders are server commands with a player, a kingdom and a role.
- Only Fabric API and owo-lib. Tabs for indents. ASD-STE100 for documents. No attribution lines in commits.
- A new game test class goes into `src/gametest/resources/fabric.mod.json`. A test that changes the clock or the military state has its own test environment (ADR 0009).
- Player texts go into `en_us.json`.
- Unit tests: `./gradlew.bat test --tests "<pattern>"`. Game tests: `./gradlew.bat runGameTest "-PgameTestFilter=civilizations-gametest:<name>*"`. Run them in the background and continue with an independent task.
- Each step is tested with two or more players. Add its manual checks to `docs/to-be-tested.md`. Do not wait for them.
- **Task cycle:** write the named tests, run them and see them fail, implement, run them and see them pass, run `./gradlew.bat build`, commit. The plans give the tests and the interfaces. They do not repeat this cycle.

In the plans, `M/` is `src/main/java/io/github/suhass3106/civilizations/`, `C/` is `src/client/java/io/github/suhass3106/civilizations/client/`, `T/` is `src/test/java/io/github/suhass3106/civilizations/` and `G/` is `src/gametest/java/io/github/suhass3106/civilizations/`.

## ADRs

| ADR | Plan |
|---|---|
| 0065 light soldier bodies that extend `Mob` | 2a |
| 0066 bullets are records, not entities | 2c |
| 0067 a craft is a record with a body that is not alive | 3 |
| 0068 unknown military ids do not stop a load | 4 |
| 0069 a war is a record, and -30 means hostile | 4 |
| 0070 the far battle predicts the near battle | 5a |
| 0071 Knowledge is calculated, research is a timer | 5b |
| 0072 a soldier body gets health and place from the record | 7 |
| 0073 trained networks are a part of the mod | 7b |
| 0074 far news travels with a messenger | 9 |
| 0075 one gate item covers its opening | 11 |
| 0076 an NPC never uses a portal of a player | 13 |
| 0077 armies start battles when they meet | 12 |

## Work of the author

**Changed on 2026-12-26:** the agent builds all structures and models. The author only approves them. The work is in step 23.

The code never waits for a model or a structure. It uses a box or a stand-in (`bakeStandIns`). A step is not complete if a box is still in the game (D 8). The [building list](../../building-list.md) contains the structures.

| Subject | State |
|---|---|
| Ram, catapult, supply wagon, cog, galley, gate | Approved on 2026-12-26 |
| Concepts 10a to 10d | Approved on 2026-12-26 |
| "Decisions of the agent" in the plans 14 to 19 | Accepted for now on 2026-12-26 |
| Models of the modern units, missing levels of buildings | The agent makes them in step 23. The author approves each group. |
| Numbers of the submachine gun | The author sets them with the config of step 22. |

## Progress and rulings

### Step 2a: battle load test

- **State: the server part is measured. The client part is open.** The step is complete when the author sees a frame p95 below 16.7 ms. See the [report](../../battle-load-report.md).
- **Result:** 240 light bodies pass all p95 limits of the server. One start tick of 468 ms in 10 blast runs is above the limit of 100 ms, and its cause is not known.
- The rulings of this step are in the report.

### Step 2b: NPC economy

- **Ruling: open places in a camp come before builders.** The king first gave work to each idle adult. No adult was then free to go to a camp, and two tests of `OutpostEconomyTest` failed. The king now keeps idle adults for the open places. The test town got one more adult, because one adult is now a guard.
- **Ruling: no upgrades of far settlements (task 3).** No settlement fails the check because of missing buildings, and the plan then says not to do the task. The settlements that a king founds do starve. See `docs/issues.md`.

### Step 3: craft test

- **Ruling: the tests of the author can wait.** The author said this on 2026-12-24. A step with an open manual test does not stop the next plan. The open tests are in `docs/to-be-tested.md`.
- **Ruling: branch `war/3` contains 2a, 2b and 2c.** Step 4 needs all of them. `main` is unchanged.
- **Ruling: the parts of a ship are normal entities.** Minecraft knows the parts of the ender dragon only by its class.
- **Ruling: an empty aircraft in the air goes away.** The rule for a crew is a part of step 16.
- **Ruling: one flight of 5,000 blocks for each speed and each seed, not five.** Five flights take approximately one hour for each seed. Repeat with `-Pflights=5` before a decision about jets.
- **Ruling: the landing box of the test is even ground.** It is 8 blocks high and 48 blocks long. The runway of step 16 replaces it.
- **Result of the flight test:** 2.0 blocks each tick is safe on the seeds 1, 2 and 3. Seeds 1 and 2 are safe up to 3.0, but seed 3 is not safe at 2.5. A jet thus flies at 2.0. Other builds used the computer during a part of seed 3, so the true limit can be higher. See `docs/craft-test-report.md`.

### Step 4: core

- **Result:** a save with 1,920 soldiers and 320 craft has a military part of 543 KB (limit: 1 MB).
- **Ruling: there is no `Armies.daily`.** `Armies.removeDeadLinks` runs at the end of each simulation step. A dead citizen or an annexed kingdom thus never leaves a wrong link.
- **Ruling: the armies of an annexed kingdom go home.** The new kingdom does not get them.
- **Ruling: a weapon file has a part `gun`.** The musket of step 2c reads it. `MilitaryDefinitions` replaces `WeaponDefinitions`.
- **Ruling: a broken squad is a squad with a broken soldier and no ready soldier.** One ready soldier can still take an order.
- **Ruling: a kingdom that is an ally of the two sides stays out of the war.**
- **Ruling: a guard is a fighter.** An attack on an enemy guard in a war does not cost reputation.
- **Ruling: `/civ war declare|end` is also in this step.** Tests need a war before the NPC kings can start one.
- **Open:** no command gives a player a role. The army screens of step 10 add this.

### Step 5a: far battles

- **State:** tasks 1 to 5 are complete. `kingdomTickCost` now has one far battle for each four kingdoms.
- **The arena:** 12 against 12 take 3.7 ms (limit: 5 ms). All hits of one tick land together, so the first side has no advantage. The rules find the way around a wall, and the mind selects only the action.
- **Added:** `/civ army battle <army> <enemy>` starts a far battle.
- **Result:** one step with 240 soldiers and 20 craft takes 0.08 to 0.09 ms (limit: 0.2 ms). All 200 hit combinations agree with Minecraft.
- **Ruling: the far battle uses 12 against 14 for the test of the narrow front.** 12 never win against 18, with or without a narrow front. In open ground, 12 win 0.35 percent against 14. In a front of 5 blocks, they win 2.7 percent.
- **Open for step 7:** the far battle has little luck, because one more soldier has a large effect. Compare this with near battles before you change it.
- **Open for step 7:** `iron_sword.json` has a damage of 6. The current `SoldierBody` adds the sword to a fist of 3. The body must use the value of the file.
- **Open for step 7:** the attack log does not show which target has a shield. The tool thus does not change `shield_share`. Add a column.
- **Ruling: a soldier with no ammunition fights with a damage of 3**, as a Minecraft monster without a weapon does.
- **Ruling: when a craft is destroyed, each crew member lives with a chance of 50 percent.** Step 16 can change this for aircraft and ships.

### Step 5b: research

- **State:** tasks 1 to 4 are written. The author has not seen the research screen in the game.
- **Result:** the mod tick has a p95 of 1.41 ms (limit: 10 ms) with 26 kingdoms, 95 villages and 17 far battles (seed 1). One tick took 49 ms. The year check and the jump of one year pass. After one year, each of the five kingdoms in the report has one to four topics.
- **Ruling: one topic file for each era.** There are 50 topics: 11, 8, 11, 11 and 9.
- **Ruling: one ladder for the buildings.** Levels 1 to 3 are the library, 4 to 6 the university, and 7 to 9 the laboratory.
- **Ruling: the last topic of an era needs all the other topics of the era.** The data does not repeat them.
- **Ruling: the hours are hours of the game.** One hour is 1,000 ticks.
- **Ruling: a captured library counts only if the approval of its settlement is 50 or more.** Step 12 fills the list of captured settlements.
- **Ruling: the topic tree shows icons, and a card shows the name.** A column is too narrow for the names.
- **Ruling: the help of an ally shows only for the topic that you research.**
- **Ruling: the year check gives each capital a library of level 3.** Without a structure, no kingdom can build one.
- **Open:** some topics need buildings that do not exist yet. The kingdom thus cannot complete these topics before the later steps add the buildings.
- **NPC kings build a library.** The structure of level 1 exists since 2026-12-25. Levels 2 and 3 do not exist. See `docs/issues.md`.

### Step 6: soldier AI

- **Ruling: a garrison is an army with the flag `garrison`.** Far battles and `/army list` do not use it. The era file gives its units: one archer for each three guards. A guard keeps the weapon when a different guard dies.
- **Ruling: monsters do not raise the alarm.** An enemy soldier or a hostile player in sight raises it. An attack on a citizen also raises it. It ends when the squad knows no more enemies.
- **Ruling: guards hear an enemy at 16 blocks**, with a height difference of 3 blocks or less, also without sight.
- **Ruling: a soldier with no enemy to attack supports at 6 blocks.** The places are 25 degrees apart.
- **Ruling: the patrol continues when no enemy can be reached.**
- **Ruling: an enemy has room for one hit each 10 ticks.** Each attacker uses a part of this room that agrees with the attack interval of the weapon. Two swords or four bows thus fill it.
- **Ruling: a hit waits for the end of the protection time of the target.**
- **Ruling: a failed way is remembered for each start block.** Only a changed block at 8 blocks or less from the way, an enemy that moved 1.5 blocks, or 200 ticks permit a new search.
- **Ruling: a claim that a soldier has gets a bonus of 6.** Without it, soldiers change the enemy too frequently.
- **Ruling: morale recovers 0.5 at each plan without an enemy in sight.**
- **Ruling: the interval of a bow is 40 ticks**, from the weapon file. The old guards used 25.
- **Ruling: `Senses.NONE` until step 7b.** The rules do not read the senses. Only a trained mind does.
- **Open for step 7:** `SoldierDriver` takes each `Mob`, but only citizens are friends in `isFriend`. The light body needs this also.

### Step 2c: musket

- **Ruling: gravity is 0.04, not 0.03.** With 0.03, the bullet falls less than 1.5 blocks at 60 blocks. The plan says to correct the value and not the test.
- **Ruling: no test `glassInAProtectedSettlementCostsTheUsualReputation`.** The mod has no reputation cost for a player who breaks a block of a settlement. See `docs/issues.md`.
- **Ruling: `BulletFired` also contains the shooter and the recoil.** The client of the shooter needs them for the movement of the camera.
- **Ruling: the stock recipe has the shape of an L.** Three planks in a line are the slab recipe of Minecraft.
- **The author tested the musket on 2026-12-24.** The first version had too much smoke, and the gun did not point at the crosshair. Changes: the shooter sees only a small puff, and other players see the full cloud. The gun moves to the eye when the player aims. The bullet is a bright line that starts at the end of the barrel, also in third person. The recoil is 2.5 and not 6. The author accepted the look in third person. The author has not tested the musket with two players or with a delay.
- **Ruling: the musket uses sounds of Minecraft.** The author has not approved sounds or gun models. The models are boxes.

### Step 5c: gun table and gunsmith

- **State:** tasks 1 to 5 are written, and their tests pass. The author has not seen the screens, the models or the shop in the game.
- **Ruling: copper is an attachment file with the slot `metal`.** All barrels of one gun must have one metal.
- **Ruling: the table opens for all players.** To assemble a gun or attach a part, the kingdom must have the topic. To take off a part, or to change the name or colour, is free.
- **Ruling: a bayonet stabs only when the gun is empty.**
- **Ruling: the additional slot of a masterwork takes each attachment that is not on the gun.**
- **Ruling: a worn gun does not fire and does not break.** An iron ingot repairs it.
- **Ruling: the cooldown of Ender Round stops only the teleport.** The gun continues to fire. Only the first ball of a shot carries the player.
- **Ruling: Ender Round does not enter a settlement of a different kingdom without a war.** The area is the build radius. Step 12 can make it larger.
- **Ruling: Frostbite is Slowness II.** Hellfire and Frostbite operate only when the hit does damage.
- **Ruling: the powder factory and the refinery share the ore in the order of the building numbers.** The two leave 64 wood in the storage. The class is `FactoryStep`.
- **Ruling: a ruler takes powder on the resources screen, in the settlement only.** The explosion of stored powder is step 12.
- **Ruling: the shop is one data file, `civ_gunsmith/shop.json`.** It has the levels, the offers, the prices and the names of the masterworks. All these are first values.
- **Ruling: a gunsmith makes two guns each day from metal and wood of the settlement.** He stops at 8 guns in the storage. Each gun and each order gives experience.
- **Ruling: the shop uses the trade screen of Minecraft.** Repairs and ready orders are offers in the list. The price is in emeralds.
- **Ruling: an order is a paper that the player keeps.** Each gunsmith of the settlement gives the gun for it. If the player loses the paper, the gun is lost.
- **Ruling: the daily limits of the shop are not saved.** They start again when the body of the gunsmith loads again. The gunsmith never buys, so a player gets no profit from this.
- **Ruling: a gunsmith makes a new masterwork only after a player buys the last one.** Thirty days must also pass.
- **Moved to step 14:** the equipment of a full squad and the work in an arsenal, because soldiers get guns there.
- **Open:** the shop and the factory need structures from the author. The sizes are in `docs/template-dimensions.md`.

### Step 7: near battles

- **State:** tasks 1 to 3 are written. The author has not seen a near battle or the distant soldiers in the game. Task 4 (recorder and calibration) is done for open ground. Task 5 is not closed: one of six pairs is in all limits, and the other five miss one limit each. The table is in `docs/battle-load-report.md`. Forest, narrow place, town, a gate and `changedPairs` are not done.
- **Ruling: a squad counts its dead one by one.** Before this, four soldiers who died in one step of a far battle cost less morale than four who died one after the other. Far battles were thus too bloody.
- **Ruling: no class `BodyShares`.** `Battles.front` and `FarBattle.places` already divide the bodies for the far battle. The near battle uses the same code.
- **Ruling: distant soldiers are one mesh for all squads, not one for each squad.** One mesh has fewer draw calls.
- **Ruling: `visibleSoldiers` hides the soldiers that are farthest away.** The default is 320, the same as the server limit.
- **Ruling: an army without a battle also gets bodies near a player.** A garrison at home does not. Its guards stay citizens.
- **Ruling: a band selects a retreat place that one of its soldiers can walk to.** It examines this again each 200 ticks. If no place is good, the band retreats to its own position.
- **Ruling: a soldier in the air does not search a path.** Minecraft gives no path then. Before this, each hit could make a soldier "trapped" for 200 ticks, and a full side could lose with no dead soldier. The guards of step 6 had the same fault.
- **Ruling: a soldier raises the shield only against an archer that shoots soon.** Before this, a raised shield of the enemy was sufficient. Two lines of shields then waited forever.
- **Ruling: a soldier walks to its enemy behind the raised shield.** Before this, it stopped each time an archer aimed at it. Ten archers won all battles against ten soldiers with shields.
- **Ruling: the attack log has the distance of the shot, not the place where the arrow lands.** A missed arrow flies past its target, and the old value made far shots look worse.
- **Ruling: the tool also measures how frequently a shield stops a hit.** Contact and the time to close are not in the log. They are set by hand, so that the duration agrees with near battles.
- **Difference from the design:** a soldier is "trapped" when it has no path to the retreat place. The design also asks for no path to the squad. See `docs/issues.md`.

### Step 8: army life

- **State:** pay, recruitment, marches, supply, strategies, the four camp buildings and the structure export are written. The author has not tested them in the game. The military complex (task 5) is not started.
- **All control is by command** (`/civ army ...`) until the screens of step 10.
- **Ruling: a march finds its supply in reach of an own settlement or a linked depot with food.** The army takes no additional food. Ammunition really moves. Water and troop trains are not done.
- **Ruling: a step of a strategy has an action and a condition, not a full order.**
- **Ruling: a squad that comes around costs the enemy the "two sides" morale one time.**
- **Ruling: experience decreases fear by a maximum of 15 percent.**
- **Ruling: a recruit keeps the citizen body until the training ends.** A guard cannot become a recruit.
- **Not measured:** the plan asks for a test that the flank strategy wins more than 50 percent against hold. This test does not exist.
- **Open:** the four buildings need structures from the author. The game uses boxes until then.

### Step 9: news

- **State:** all tasks are written: messengers, their bodies, the message item, the panels with the last report, the sight of a squad, fatigue and sleep. The author has not tested them in the game.
- **Ruling: a player sees the statistics of the squad that they look at, to 64 blocks.** The size is rounded to 5. It is exact for an own squad, or when an own scout is within 96 blocks. The key is K.
- **Ruling: a killed messenger drops the message as an item.** Each player can read it. A player who is not an enemy gives it to the kingdom in one of its settlements. A ruler gets the news at each place.
- **Ruling: a settlement is cut off when its siege is closed or when a battle is at it.** The panel and the resource bar then show the settlement as it was before. A ruler who is at the settlement sees the truth.
- **Difference from the design:** the age of the report is a chat message when the screen opens. It is not in the panel. The dark edges of the screen of a tired player are written, but the author has not seen them.
- **Ruling: the carrier keeps their job.** There is no job "messenger". A message from a place far from a settlement has no named carrier.
- **Ruling: news follows straight lines or working links, not the terrain.** A train is 3 times faster. A road is 1.0, and open land is 0.7.
- **Ruling: only news of battles travels.** Late orders and answers wait for the screens of step 10. The loss of a settlement and an offer of peace arrive at once.
- **Ruling: sleep stops only when the player knows about the attack.** The player can stay near the bed for 1,200 ticks to rest.

### Step 11: deposits and foot units (tasks 7 and 3)

- **State:** the realm map shows coal and oil on explored land, from the era in `civ_deposit/*.json`. A kingdom cannot claim a deposit.
- **Structures and sieges (tasks 4 to 6, without models):** buildings, walls and gates have health. Damage shows in three stages, and builders repair it. The home town feeds a besieging army.
- **Energy (task 2):** `civ_energy/*.json` gives the energy of each fuel. The refinery uses it.
- **Foot units:** the spearman, the militia and the scout are data files. A spear has a reach of 4 blocks, and a sword has 2.5. A scout sees two times as far. The army camp trains all three.
- **Production:** a player orders a craft with `/civ army build <unit>`. There is no screen for it.
- **Ruling: one worker does 10 labour each day.** The goods are paid at the start. A lost workshop gives them back. Each craft needs a parking place (`parking` in the effects of a building).
- **Cavalry:** the knight is a data file, and the stable trains it. The part `mount` in the movement data gives the health of the horse and the speed on foot. The record of each soldier has the health of the horse. A knight without a horse walks and fights on foot. A town with a stable heals a horse by half each day, and also gives a new horse.
- **Ruling: a Minecraft horse carries the knight near players (`SoldierHorse`).** The path search of the horse replaces the path search of the rider. The horse is not saved. If the rider dies, the horse goes away after 10 seconds.
- **Ruling: half of the hits on a rider hit the horse.** This is the same in far battles and for the close hits of soldiers near players. In a far battle, riders attack the archers first.
- **Ruling: each building counts only the soldiers that it trains.** A full army camp thus does not block the stable.
- **Siege craft and the gate (tasks 4 and 6):** the ram, the catapult, the supply wagon and the gate operate in the game, with models, unit tests and game tests (ADR 0075, ADR 0081). The author has not approved the models and has not tested them.
- **Ships and docks (task 5):** a dock, a cog and a galley are data files. An army marches to a ship, sails and lands (ADR 0082). The game draws the two ships with their models. A ship goes around a wall or waits in front of it (ADR 0083). No game test has an army at sea.
- **Ruling: `/civ army march` uses the sea only when there is no route on land.** `/civ army sail` always uses the sea.
- **Ruling: NPC kings train no militia and no scouts.** The value is `npc_share` in the data of the unit.
- **Not measured:** there are no scenes for the three new units, and the spear uses the calibration of close combat.
- **Ruling: a deposit is one chunk.** Its key is `d:<tile>:<tile>:<kind>`.
- **Ruling: rocky land has coal in 70 percent of the tiles, and other land in 10 percent.** Each square of 6 by 6 cells has one certain oil deposit, and other tiles have oil in 1 percent.

### Step 13: portals

- **State:** citizens and soldiers do not go through a portal, also not in a boat (task 1, ADR 0076). The game tests use a real Nether portal with a soldier and with a soldier in a boat. The tests of the plan for pistons, water, a lead, a minecart, a horse and the End portal are not written, because all of them use the same rule.
- **Portal guard:** written (task 4, ADR 0079), with unit tests and game tests. The topic "Portal messengers" unlocks it. Not written as tests: an ally, a damaged guard and the message.
- **Journeys and the Nether road:** written (tasks 2 and 3, ADR 0080), with unit tests and game tests. The author has not tested them in the game.
- **Ruling: `npc_portals` has the default `ruined`.** A town then needs a repaired ruined portal within its build radius plus 48 blocks. The other value is `building`: the town needs the portal building.
- **Ruling: a kingdom gets its roads without a command.** The capital is the centre, and each other town with a permitted portal gets one road to it.
- **Ruling: each builder makes 4 road parts each day, with no extra cost.** A part is 8 blocks. These are first values.
- **Ruling: a part is broken when 4 blocks are missing or in the way.**
- **Ruling: soldiers in the Nether walk, also riders.** Their speed in the march does not change. The horses are not shown.
- **Not written as tests:** pistons and leads with an NPC, and a battle between armies in the road. The second cannot occur.
- **Places that use only `server.overworld()`:** bodies of citizens and soldiers were changed for journeys. Building work, garrisons, near battles, ruins, rail, trains, territory and the capture clock stay in the overworld on purpose.

### Step 12: war and peace

- **State:** the clock at the town hall, the capture, the war score, the peace, the offers of NPC kings, demands, raids, prisoners, the weapon limit, the approval after a war, sieges and slow factories are written, with unit tests. The commands are `/civ peace ...`. The author has not tested them in the game. This part was made before steps 10 and 11, because it does not need them.
- **NPC kings:** a king with an army camp recruits, pays the soldiers, starts wars and sends each army to the nearest town of the enemy. The class is `KingWar`. The capital of an NPC king builds an army camp and a library (`KingBuildings`), with the structures of the author. In a test with generated kingdoms, a king has his army before day 20, and an aggressive king attacks a neighbour without an army. Kings of equal strength start no war (`docs/issues.md`).
- **Ruling: the king and the town take turns.** The king asks for one building each day: the library, then the camp. The next day is for the wishes of the town. Food is always first.
- **Ruling: a town does not build through its wall.** Without this rule, the camp was in the wall in 22 of 50 generated capitals.
- **Commander:** it selects strategies for the armies of NPC kings, and of players who are offline. The scores are in the `appeal` part of each `civ_strategy` file. An army of a player does not retreat on its own. Garrisons have no commander.
- **Reason "land":** an aggressive king wants an enemy outpost with a resource that the king does not have, within 1,500 blocks of the capital.
- **Combat switch:** `/civ playtest player_combat counter`. Soldiers use an axe against a raised shield, slow and push a strong player, walk behind their shields, and archers share the strong player as a target. `hero` is the default and does not change.
- **Not done:** the protection of supply lines, a strategy for a siege, and all screens. There is no test for `counterUsesShields`, and the shared target has only a unit test.
- **Ruling: enemy armies fight when they meet.** A battle starts at 40 blocks. The guards of a town form a garrison when an enemy comes within 96 blocks, also with no player near. See ADR 0077.
- **Ruling: broken soldiers become steady again.** Morale increases each day by 15 in the field and by 40 at home. Hungry or unpaid soldiers get nothing.
- **Ruling: an NPC king demands 64 of one good.** The answer can take 2 days. If no payment comes, the king raids and takes 20 percent of the good. The third time is a war. A payment gives 10 quiet days.
- **Ruling: broken squads surrender when the winners are three times as many.** Prisoners go home at the end of the war. The term "free the prisoners" is thus not necessary.
- **Ruling: a weapon limit stops the recruitment for 30 days.** It costs 15 points.
- **Ruling: approval changes with a war.** The attacker gets -10 at the start. A lost war is -20, a won attack +5 and a won defence +15. After 10 days, a war costs more each day, to a maximum of -20.
- **Ruling: 10 healthy soldiers close the ring of a siege.** They must be within the build radius plus 100 blocks, and not fewer than the guards. An army of the owner or of an ally at the same place opens the ring.
- **Ruling: a closed town makes no food and gets no goods by road or rail.** It surrenders after 4 to 10 days. The number comes from its stored food at the start.
- **Ruling: the owner gets no news that a siege started.** "No news from" is the only sign.
- **Ruling: an NPC king besieges a town when the chance to storm it is 0.4 or more, but too low for an attack.**
- **Ruling: a captured factory works at 25 percent for 5 days.** After that, its work increases with the approval, until the approval is 40.
- **Ruling: the probable victory is a formula, not 50 simulated battles.** It is own² / (own² + enemy²), with the healthy soldiers of each side. The enemy side includes its allies and the guards of the town.
- **Ruling: a king needs 10 soldiers for a war, and he is in only one war that he starts.** The town of the enemy must be in 4,000 blocks.
- **Ruling: "shortage" is less than 20 wood or metal in the own capital, and 200 or more in the capital of the enemy.** "Revenge" is events of -20 or less.
- **Ruling: a captured settlement changes its owner at once.** It does not wait for the peace. A peace does not give it back, unless it is a term.
- **Ruling: a captured settlement needs one soldier for 15 citizens.** After 5 days with fewer soldiers, it goes back to its old kingdom. The danger ends when its approval is 40 or more. The only settlement of a kingdom does not rebel.
- **Ruling: the clock starts again when no attacker is at the hall.** A defender only stops it.
- **Ruling: between two NPC kingdoms the clock also counts skipped time.** If not, no NPC king could win a settlement in a world without players near.
- **Ruling: a battle gives 10 points, a settlement 25, and a capital 40.** The score of a side is its points minus the points of the enemy, from 0 to 100.
- **Ruling: one point of the score is worth 20 crowns or 50 goods.** These are first values.
- **Ruling: a peace between two kingdoms ends the full war, also for their allies.** An ally can thus end the war for all. The author can change this.
- **Ruling: the last settlement of a kingdom cannot be a term.** Only a capture can end a kingdom.
- **Ruling: citizens of a captured settlement who are soldiers stay in their old army.**

Rulings for the buildings of NPC kings (2026-12-25):

- **Ruling: an NPC king buys metal.** The king buys 10 metal each day for 20 crowns each, until the capital has 200 metal. The king keeps 1,000 crowns. These are first values.
- **Ruling: a king upgrades the army camp when it is full.** A trader does not upgrade it. A king asks for a higher level of the library when all open topics need it, and for a stable when the topic "Cavalry" is finished.
- **Ruling: "the army is away" is an army on a march, and "low approval" is below 40 in the capital.** A chance to win of 80 % is also a weakness. The author can change these values.
- **Ruling: a fletcher stops when the store has ammunition for 10 days.** Before, the store of a capital filled with ammunition and had no place for wood.
- **Ruling: a king starts a siege only if at least 10 soldiers stay until the town surrenders.** The calculation uses the food of the town and the soldiers who leave because of hunger. An army that is already there stays.
- **Ruling: a rider near a player goes first to an archer and last to a spear.** An archer counts as 12 blocks nearer, and a spear as 10 blocks farther away.
- **Ruling: the library has five levels.** The library levels 4 and 5 count as research levels 4 and 5. Their first costs are 2,000 and 4,000 crowns. The university still counts from 4.

Step 14, gunpowder era (branch `war/14`, 2026-12-25). The code of tasks 1 to 7 is complete. These parts are open: the calibration of the classes `firearm` and `bomb`, the pairs with muskets in `BattlePairsCheck`, the limits of M 8.4 with 240 muskets, and the checks in `docs/to-be-tested.md`. All numbers are first values.

- **Ruling: the unit families are archer to musketeer, spearman to pikeman, and knight to dragoon.** An upgrade costs the difference of the goods and half a day in a camp.
- **Ruling: a topic has `king_builds` and `king_answers`.** With the first, all kings build the building after the topic. With the second, a king builds it only when a kingdom that is hostile or at war knows a given topic. Traders also upgrade the camp, because the next era needs it.
- **Ruling: the aim of a gun is in the file of the weapon (`aim`: arc, sides, bodies).** The plan had it in the file of the unit.
- **Ruling: a cannon post owns one cannon and shoots at a siege army also when no player is near.** One of three shots hits.
- **Ruling: stones and balls can now hit craft, and the hull parts of a ship take damage.**
- **Ruling: a powder store that becomes a ruin burns all the powder of its settlement.**
- **Ruling: `StarFort` is in `sim/world`, not in `sim/construction`.** It uses the same ring as the town wall.
- **Ruling: a star fort has three building definitions: wall, bastion and gate.** The town builds one part after the other. The old wall stays. A part that would stand on a building is not built, and the log of the settlement gives the number of these parts. In 4 of 12 test capitals, 3 to 6 parts are not built.
- **Ruling: each bastion is a cannon post, and a player hangs the gates with the gate item.**
- **Ruling: `SeaFight.course` returns a course (yaw and power), not `Heading`.** `Heading` is a class of helper functions.
- **Ruling: a sea fight is not a normal battle.** `SeaBattles` lets ships and posts shoot at each other when no player is near. A fleet with an armed ship stops while an armed enemy is in its reach. A fleet without one sails on.
- **Ruling: a sunk ship kills each passenger with a chance of 50 %.** The craft on the ship are lost.
- **Ruling: "the factory stops" means that production needs its building and its goods.** There is no additional check of the key buildings of an old era.
- **Ruling: the three levels of the university use the same template.** The author can give each level its own file.
- **Ruling: brain level 2 for drilled soldiers waits.** The game does not use trained networks yet.
- **Measured:** an NPC king without neighbours reaches the gunpowder era on day 108.

Step 15, industrial era (branch `war/14`, 2026-12-25). Complete: tasks 1 to 4. Complete in part: tasks 5 to 10. All numbers are first values.

- **Open in task 5:** `TrenchLine`, the building `trench`, the unit `engineer`, barbed wire and trenches in a far battle. The search for cover is complete.
- **Open in task 6:** a gun that moves after enemy fire, and the strategy that puts guns behind trenches.
- **Open in task 7:** the poles in the world and the state of the wire on the map.
- **Open in task 8:** the armoured train, `TrainMarch` and the rail depot. The truck is complete.
- **Open in task 9:** models, ships in construction that a player can see, and kings that order a shipyard.
- **Open in task 10:** the balloon, `TetherMovement`, the strategy `trench_defence` and the brain level of veteran soldiers. The laboratory and the colours of the era are complete.
- **Ruling: a king claims a deposit only when the area is loaded.** The game must examine the ground. A far king waits. If this is wrong, far kingdoms get to the industrial era late.
- **Ruling: coal for recipes stays in the store.** A power station burns only the coal that the recipes do not need.
- **Ruling: suppression belongs to the squad.** One bullet in 2 blocks adds 0.06, and veterans get half. Full suppression gives half the speed and 2.5 times the spread. It ends in 100 ticks. The damage does not change.
- **Ruling: a soldier kneels, and does not lie down.** The body has no model for a soldier that lies down.
- **Ruling: a gun with a short interval sweeps.** It fires at a different enemy in 8 blocks of its target for each shot. No code compares the name of the gun.
- **Ruling: `stand_ticks` in the weapon file.** A soldier must stand still for that time. A player must crouch on the ground.
- **Ruling: `observed` in the aim of a weapon.** A field gun and a howitzer fire only at a place that a friend can see from 48 blocks or less.
- **Ruling: `fuel` and `tank` in the supply of a unit.** A craft with an empty tank moves at one quarter of its speed, so that no fleet stops for ever at sea. A craft that a player drives keeps its full speed.
- **Ruling: a telegraph line is a road or a railway between two settlements with an office.** It needs no saved state. A broken road cuts the wire, and the repair of the road repairs the wire.
- **Ruling: the topic `field_guns` also gives the howitzer, and the topic `ironclad` also gives the shipyard, the gunboat and the steamer.** No topic exists for them.

Steps 16 and 17 (branch `war/14`, 2026-12-25). Complete in part. All numbers are first values:

- **Complete in step 16:** oil well, fuel works, the good `civilizations:fuel`, radio mast, aircraft works, airfield with a runway, flight without a player, the missions patrol, intercept, strike and transport, air fight, bombs, anti-air post, aircraft of NPC kings, the command `/civ army fly`, colours of the era. The radio itself already existed as the speed of messages in the machine era.
- **Complete in step 17:** tank, self-propelled gun, bunker with a gun, coast battery, destroyer, cruiser, landing ship, path and driver for near vehicles, assault infantry with the submachine gun, submarine with torpedoes, minefields of a player, the strategy `tank_breakthrough`.
- **Open in step 16:** trade of goods between kings, scout, escort and support missions, fire of aircraft at soldiers, movement of aircraft between their place and the runway, parachutes, and speed, height and fuel on the screen.
- **Open in step 17:** `VehicleMind`, sniper, rockets and the anti-tank crew, armoured car, half-track, engineers that clear mines, NPC kings that lay mines, depth charges, a torpedo that runs under water, a submarine that dives in the world, the carrier, and kings that order a shipyard or a coast battery.
- **Ruling: an airfield is a building of a settlement.** It needs a flat place of 96 by 48 blocks. The plan had an outpost with a road. The places of the runway are in the file of the building.
- **Ruling: the workers of the airfield are the pilots.** No soldier flies, and no pilot dies.
- **Ruling: air fights and anti-air fire are calculated, also near a player.** No bullets show. Bombs near a player are real.
- **Ruling: a damaged airfield stops take-off, not landing.** Aircraft in the air are lost only when the airfield is gone.
- **Ruling: a near vehicle drives its own path to the place of its driver.** If the place is more than 24 blocks away, it moves there directly, as before. On a narrow way, the vehicle with the higher number goes back.
- **Ruling: a submarine is hidden from the guns of the enemy.** An enemy sees it for 60 seconds after each shot, or when a destroyer is within 64 blocks. Near a player, its body still shows at the surface.
- **Ruling: a minefield is a circle that a player lays with `/civ army mine <weapon> <count>`.** The weapon file `land_mine` gives the radius, the damage and the price in heavy ammunition. The nearest settlement in 256 blocks pays. A mine kills a soldier and hits the engine of a vehicle. A field goes away when its owner has no more wars after a treaty.
- **Ruling: only a unit with `leads` goes first in `tank_breakthrough`.** In all other strategies, tanks stay behind the front as guns do.
- **Ruling: the topic `tanks` also gives the assault infantry and the submachine gun.** No topic exists for them.
- **Ruling: the topic `bunkers` also gives the coast battery, the topic `tanks` also gives the self-propelled gun, and the topic `submarine` also gives the destroyer, the cruiser and the landing ship.** No topic exists for them.

Step 18, combined operations (branch `war/18`, from `war/14`, 2026-12-26). Tasks 1 to 6 are complete. All numbers are first values. The checks by a person are in `docs/to-be-tested.md`.

- **Proof of era 4:** in 400 far battles between equal armies, the side with help requests won 373 (93 percent) against a side without them. The limit was 65 percent. The first versions won 50 to 61 percent. Three errors caused this: helpers aimed at the nearest enemy and not at the kind of the request, helpers answered that could not hurt the target, and many squads asked for the same craft.
- **Proof of the world:** 20 kingdoms of the machine era ran for 200 days with patrols, interceptions, bombings and drops. 34 wars started and all ended. The longest took 29 days.
- **Ruling: step 18 started although step 17 has open parts.** The user ordered this. The carrier stays open in step 17.
- **Ruling: a request is answered by a squad or by a craft.** The pilots are workers of the airfield, so an aircraft has no squad.
- **Ruling: gunners keep their order and only change their target.** Soldiers on foot get an order to attack.
- **Ruling: the mission `SUPPORT` is new.** Step 16 left it open.
- **Ruling: the grenadier, the assault infantry and the ram answer a request at an obstacle.** No engineer exists. An obstacle is a gate or a building of the enemy town, not a part of a wall.
- **Ruling: one request for each enemy craft.** A helper must be able to hurt this craft. A squad that is under heavy fire replaces its request against a craft with a request against the soldiers.
- **Ruling: the file of a weapon has `zones`.** Without this field, the calibration decides.
- **Ruling: guns stand in the rear zone only while own soldiers fight.** Ships fight only when the battle is in reach of their guns.
- **Ruling: the test of far and near battles compares the zone rules of each weapon.** It does not compare complete near battles, because the near arena has no craft.
- **Ruling: a king sees unknown defenders of a coast only from 160 blocks.** It always knows the coast batteries. The strategy `scout_bombard_land_camp` already existed.
- **Ruling: only an army of paratroopers jumps.** A transport plane carries 24. A drop is refused above a town that is not at war with the kingdom. Soldiers fall 60 blocks at 0.25 blocks each tick. A parcel gives food for one day and ammunition.
- **Ruling: paratroopers of a king get their own army.** The king drops them when the strength of all its armies at the target is sufficient.
- **Ruling: a king sends each second fighter above the enemy town.** The other fighters stay at home. The bombers start when no enemy aircraft flies within 500 blocks of this patrol. A king without fighters bombs at once.
- **Ruling: a king of an earlier era attacks a kingdom of a later era only with a chance of 90 percent.** It asks for peace after 5 days. The search for allies and the purchase of weapons are in `docs/issues.md`.
- **Ruling: suggested plans are the command `/civ war plans`.** It shows a maximum of three plans, each with a reason and a chance. It uses only enemies that the kingdom sees.
- **Ruling: `Generals` did not change.** The commander already selects the plan.
- **Commands:** `/civ army land`, `/civ army drop`, `/civ army feed` and `/civ war plans`.

Step 19, modern era (branch `war/19`, from `war/18`, 2026-12-26). Tasks 1 to 8 are complete, except for the open parts below. All numbers are first values. The checks by a person are in `docs/to-be-tested.md`.

- **Proof of all eras:** two far armies of 24 infantry soldiers, each with one gun or tank of its era, fought 40 battles for each of the 10 pairs of eras. The later era won between 82 and 100 percent in all pairs.
- **The infantry of era 3 is too strong without guns.** Riflemen won 100 percent against the assault infantry of era 4 and 77 percent against the mechanised infantry of era 5. The numbers of these guns are decisions of the author, thus they did not change. See `docs/issues.md`.
- **Proof of the research:** a king of each personality goes from era 1 to era 5 and finishes each topic. The modern era starts after approximately 150 days. This test gives the king sufficient money and goods, and it builds each building one day after the king asks for it. It does not prove the economy.
- **Proof of the world:** 20 kingdoms, 5 of them with modern infantry, ran for 200 days. 38 wars started and all ended. The longest took 10 days.
- **Proof of the build:** the full build passes with 2,210 unit tests, and all 556 game tests pass.
- **Proof of the load:** a far battle of 120 against 120 takes approximately 4 milliseconds for each step.
- **Ruling: the core changed.** The plan expected only new data and told the agent to stop and report. The user ordered the agent not to stop. The changed files are in the table below.
- **Ruling: a power station takes its fuel one time each day before all factories.** A new building gets electricity on the next day. Levels 2 and 3 use the structure of level 1.
- **Ruling: radar looks each 100 ticks and forgets a contact after 600 ticks.** It has a range of 2,000 blocks and does not see land units.
- **Ruling: a missile flies at 4 blocks each tick and aims ahead.** A lost missile bursts in the air. A missile that has no body is calculated to its end at once.
- **Ruling: the missile destroyer does not start its own missiles against a missile.** Each ship or aircraft in 96 blocks gets a chance of 60 percent that a missile does not hit.
- **Ruling: a drone has no seats.** The staff of the pad controls it, and it must stay in the range of a radio mast.
- **Ruling: soldiers ride in a carrier only on a march.** They get off when a battle starts or when the carrier is lost.
- **Ruling: a craft can become a newer craft of its family.** The price is for each craft, and the works of the new craft must be in the town. This also applies to the older eras.
- **Ruling: a king with the topic `air_strike_first` bombs radar first, then runways, then the middle of the town.**
- **Ruling: units without a topic of their own.** `battle_tanks` also gives the infantry carrier, the mechanised infantry, the mobile anti-air and the assault rifle. `jet_fighters` also gives the jet bomber. `missile_destroyer` also gives the modern submarine. `helicopters` also gives the special forces.
- **Open: the jet carrier, and helicopters on a ship.** The carrier of step 17 does not exist.
- **Open: brain level 4 for `professional_soldiers`.** No code of the game uses `BrainLevel` at this time. The topic can be researched, but it has no effect on the brain.
- **Open: the comparison of a far fleet with a near fleet.** The test `farFleetAgreesWithTheNearFleet` does not exist.
- **Open: a battle tank that fires more exactly in motion than a tank.** The test compares only the data, because the near guns have no rule for motion.

| Changed files in `sim/military/` | Reason |
|---|---|
| `air/Airfield`, `Flight`, `Strip`, `AirDrop`, `AirFire`, `Mission`, `Missions`, `KingAir`; new `HoverFlight`, `LandingGround` | Speed and runway from data, helicopters, pick-up, scouting, missiles, the target of an air strike |
| `craft/CraftKind`, `CraftMotion`, `CraftShape`, `SampleCraft`; new `HoverMovement` | A craft that hovers |
| `battle/Encounters`, `FarBattle`, `Line`, `SeaBattles`; new `Guidance`, `MissileFlight` | Sight at night, guided weapons, soldiers in a carrier |
| `type/Aim`, `Kinds`, `UnitType`, `WeaponClass`, `WeaponType` | New fields for the data |
| `news/SquadSight`; new `Radar`, `Radio`, `DataLink` | Contacts and orders at a distance |
| `siege/Posts` | A site needs electricity |
| `ArmyLife`, `Squad`, `march/Marches`; new `Riders` | Soldiers in a carrier |
| `Upgrades`, `Craft` | The type of a craft can change |
| `MilitaryState` | Contacts of the radar |

Rulings for craft (2026-12-25). All numbers are first values:

- **Ruling: an empty craft is captured after 10 seconds.** An enemy soldier must be within 4 blocks, and no soldier of the owner or an ally. The capturers then get in.
- **Ruling: a crew repairs a broken part to 30 % in 2 minutes.** It uses 5 % of the metal of the craft. A workshop repairs 25 % each day for 10 % of the metal.
- **Ruling: upkeep that is not paid decreases the condition by 10 % each day.** At condition 0, the craft has half of its speed. A paid day gives 10 % back.
- **Ruling: a craft in reserve pays each fifth day.** This is 20 %. A kingdom at war cannot put a craft into reserve. NPC kings put empty craft into reserve in peace.
- **Ruling: each member of the crew survives a destroyed craft with a chance of 50 %.**