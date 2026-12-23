# Soldier AI: design

Status: Draft, waits for the author. Date: 2026-12-23. Branch: `plan/soldier-ai`.

This document plans how soldiers think, move and fight. It is a part of the war engine (part 2). The author agreed many rules of part 2 in [war engine decisions](2026-12-19-war-engine-decisions.md). There is no full design of part 2. This document does not replace it.

- **Agreed** means that the author decided it. The source is given.
- **Proposed** means that the agent proposes it here. All numbers here are proposed, unless a source is given.

## 1. Intent

A player who watches a fight sees soldiers who know what they do. They fight as a group. When a way is closed, they do something else that makes sense. When the player leaves, the same soldiers continue the same fight as numbers. When the player comes back, the result is one that the player can believe.

The author said that the builders are "insanely dumb", and that a teleport after a timeout is a cop-out. This design uses the same standard for soldiers. It also uses the approved ideas of [smarter builders](2026-12-23-smarter-builders-design.md) (branch `feat/smarter-builders`): each citizen selects open work for itself, a claim prevents double work, and tests measure stupid behaviour.

## 2. Goals, non-goals and anti-goals

### Goals

- Each soldier always has a task, or a clear reason to hold its position.
- Soldiers divide the enemies between them.
- A squad can hold, move, charge and retreat as one group.
- A soldier that cannot reach its goal selects a different action.
- Near and far fights use the same soldiers, the same health and the same orders.
- Tests measure idle time, blocked time and wasted hits.
- Guards become better first, before armies exist.

### Non-goals

- Recruitment, equipment cost, supply, camps, siege rules, conquest and peace. The full design of part 2 contains them.
- New models and animations.
- Cavalry, siege crews and scouts in the first version. The design must have space for them.
- Fights outside the overworld. `CitizenBodies.tick` makes bodies only in the overworld.

### Anti-goals

- A teleport that hides a path that failed.
- A timeout that counts as success. A timer can start a new decision. It cannot end a task as "done".
- A soldier that tries the same failed path again and again.
- Soldiers in a queue behind each other, while an enemy or a different way is free.
- A fight that starts again, heals the soldiers or changes its winner because a player came near.

## 3. What is agreed

These points come from [war engine decisions](2026-12-19-war-engine-decisions.md), unless a different source is given.

| Point | Effect on the AI |
|---|---|
| Armies march and fight as numbers when no player is near. They have bodies near a player. | Two ways to resolve a fight (section 9) |
| Near and far battles must give similar results. This is the main difficulty. | Shared rules and a comparison test |
| Soldiers are citizens. Dead soldiers do not return. | Each soldier is a record with a name, not only a count |
| A kingdom of approximately 250 citizens can have 40 to 60 soldiers. | The size of a battle |
| An army usually breaks and runs before all its soldiers die. | Morale and retreat |
| Factors: numbers, equipment, morale, supply, tiredness, terrain, walls, surprise. | Inputs of the combat rules |
| Units: militia, spearmen, swordsmen, archers, cavalry, siege crew, scouts. | Roles. Section 12 asks which come first. |
| Map orders: march, hold, escort, besiege, cut a road. Battlefield orders: formation, charge, hold, retreat. | The list of orders |
| Players can lead a squad. When a leader dies, the army loses morale and continues its last orders. | Squads and leaders |
| Ordinary soldiers do not destroy blocks. | A closed wall is a real obstacle |
| An NPC king declares war when the relation is bad and victory is probable. It retreats from bad battles. | A commander for NPC armies |
| Guards: approximately one for each 10 citizens. They patrol, and fight monsters and hostile players. ([factions](2026-12-19-factions-territory-design.md), 6.3) | Guards stay |
| Guards attack an exile. Civilians do not. (factions, 7.2) | The hostility rules stay |
| Bodies appear near a player, with a maximum for each player. The nearest have priority. (factions, 5.5) | The size of a visible battle |

Two numbers in this table are not decisions of the author. An agent selected the maximum of 80 bodies and the one guard for each 10 citizens as first values (factions, 13).

## 4. What exists today

All Java paths are below `src/main/java/io/github/suhass3106/civilizations/`.

### 4.1 Parts that we can use again

| Part | Use |
|---|---|
| `sim/Hostility.java` | One plain Java function that gives attack, flee or ignore. Extend it from "a citizen and a player" to "two sides". |
| `citizen/CitizenTargets.java` | Vision ranges, the rule to drop a target, and the territory limit of 32 blocks. |
| `citizen/goal/AttackTargetGoal.java` | The swing, the hit and the arrow. |
| `citizen/CitizenPathNavigation.java`, `CitizenNodeEvaluator.java` | Movement. |
| `citizen/DoorwayTraffic.java` (ADR 0036) | It finds narrow places on a path and gives one direction the right of way. |
| `sim/world/SettlementPlan.java` | Streets, walls and exits of a generated settlement. They are good defence points. |
| `sim/BodyLimit.java`, `citizen/CitizenBodies.java` (ADR 0007) | Bodies follow records. |
| `sim/kingdom/KingAi.java`, `KingOrder.java`, `KingOrders.java` | The pattern "decide, then apply an order" for NPC kings. It runs one time each day. |
| `train/TrainBodies.java` (ADR 0033) | A good pattern for bodies: the simulation owns the state, and the entity is not saved. |
| `CoreIsolationTest` | It keeps `sim/` free of Minecraft. Unit tests can test the decisions. |

### 4.2 Problems in the current guards

These points come from the code. The agent did not run the game.

1. **A guard can run away from a monster.** `FleeHostilesGoal` has no job check for monsters. It has priority 1, the same as `AttackTargetGoal`, and it is first in the list. A goal cannot replace a goal of the same priority. Thus, if a monster is first in the open at less than 8 blocks, the guard flees first, and attacks only after the distance is large enough. If the guard finds the monster at 8 to 16 blocks, it attacks. The game test `guardKillsAZombie` does not detect this, because it checks only that the zombie dies.
2. **All guards select the nearest enemy.** They do not know the targets of the others. Section 6.3 shows why this wastes hits.
3. **A guard can look for the same impossible path up to 10 times each second.** The attack goal asks for a path in each goal tick. When the partial path ends and the target is still out of reach, the full search starts again.
4. **A patrol never gives up a point.** `PatrolGoal` goes to the next point only when it arrives. If a point has no path, the guard tries that point without end.
5. **Weapons can change during a fight.** `CitizenTargets.hasBow` gives a bow to each third guard in the sorted list. When a guard dies, the places in the list move. A guard with a sword can become an archer.
6. **Archers do not look for friends in the line of fire.** They also do not step back when an enemy comes close.
7. **The attack is slower than its number.** Minecraft runs a goal in each second tick, unless the goal asks for each tick. Thus, `MELEE_INTERVAL = 20` gives approximately 40 game ticks between hits.
8. **Guards see only monsters and players.** `CitizenTargets` has no rule for citizens of a different kingdom. Civilians and iron golems also do not react to them.

### 4.3 Facts that block an army today

1. **A body that is replaced loses its health and position.** `Citizen` has no health and no position. When the body limit removes a body, or a new body replaces one in an unloaded chunk, the new body appears at the bed or near the village centre, with full health. For a soldier on a march, this is a teleport and a full cure.
2. **The save codec of `Citizen` is full.** A record codec holds a maximum of 16 fields, and `StateCodecs.CITIZEN` uses 16. The data of a soldier needs its own record.
3. **`StayInVillageGoal` sends each citizen home** when it is outside the build radius.
4. **`DoorwayTraffic` does not know sides.** A soldier would politely wait for an enemy at a door.
5. **A relation of -30 is already "war" in the code** (`Relations.WAR_AT`). Only the annexation rule and commands read it. If soldiers read it, wars start without a declaration. This is not the same as the agreed rule. See decision 4.
6. **Each soldier that a player kills costs reputation.** `ReputationListeners` counts each citizen as a villager. See decision 8.
7. **Armour is not visible.** The Minecraft villager renderer has no armour layer, and the mod adds only a raised weapon (`RaisedWeaponLayer`).

## 5. Guards and soldiers

**Proposed:** two jobs, one brain.

| | Guard | Soldier |
|---|---|---|
| Job | `GUARD` (exists) | `SOLDIER` (new) |
| Place | One settlement | Goes where the army goes |
| Group | The garrison squad of the settlement | A field squad |
| Usual order | Patrol and protect | The order of the ruler, the king or the commander |
| Enemies | Monsters, hostile players, exiles, and enemy soldiers in the settlement | Enemies of the kingdom in war, and monsters that attack the squad |
| Rest | Two shifts, as now | Not decided (camps) |

- Both use the same perception, target choice, fight rules and blocked rules.
- Thus, better guards are the first real test of the soldier AI.
- During an alarm, the sleeping shift wakes and joins. A real enemy in sight or an attack on a citizen starts the alarm. The alarm ends when the squad has searched the last known places of the enemies.
- Today, able adults with an axe attack a hostile player. This stays. Their reaction to enemy soldiers is decision 9.

## 6. How one soldier decides

### 6.1 The decision

A soldier decides again when something changes: a new order, a lost target, a hit, a path that failed, or a free slot. If nothing changes, it decides each 10 ticks. Soldiers do not all decide in the same tick.

The first rule that applies wins:

| Order | Condition | Action |
|---|---|---|
| 1 | In water, fire or a different danger | Get out |
| 2 | The squad retreats, or the soldier is broken | Fall back (6.5) |
| 3 | An enemy is in reach and the weapon is ready | Hit |
| 4 | The soldier has a claim, and there is a way to the enemy | Go to its attack slot |
| 5 | An enemy is known, and the soldier has no claim | Select a claim (6.3) |
| 6 | The way failed | Use the blocked rules (6.6) |
| 7 | An order gives a position | Go to its place in the formation |
| 8 | None of these | Watch its sector, or patrol |

The decision is a plain Java function in `sim/`. The entity only collects the facts and does the action.

```java
public interface SoldierMind {
	SoldierAction decide(SoldierView view, SquadPlan plan);
}
```

### 6.2 Perception

- The squad looks for enemies, not each soldier. One search for each squad, each 10 ticks, gives a shared list.
- A soldier adds an enemy that hits it or that it sees.
- The list keeps the last known position and its age. A soldier does not know where a hidden enemy is now.
- When an enemy goes out of sight, the squad sends one or two soldiers to the last known place. The others hold.
- The vision of a guard stays at 24 blocks.

### 6.3 Target choice

In Minecraft 26.2, a creature that was hit is protected for 10 ticks. A second hit in that time does nothing, if it is not stronger than the first. An arrow follows the same rule. Thus, many soldiers around one enemy waste most of their hits.

- Each enemy has a limited number of **claims**. The maximum is the attack interval divided by 10 ticks. With one hit each 20 ticks, it is 2 soldiers in close combat.
- A strong enemy, for example a player in good armour, can have 1 or 2 more claims. The additional soldiers close the ways out.
- A soldier gives each enemy a score: distance on foot, danger to protected people, health of the enemy, role, and free claims. It prefers its current target, so that it does not change its mind each second.
- Each claim has an **attack slot**, a free place to stand around the enemy. Two soldiers do not go to the same slot. One path search can look for all free slots at the same time, because `PathNavigation.createPath` accepts a set of positions.
- Soldiers without a claim are not idle. In this order, they: take a different enemy, protect the side of a friend, protect an archer, or replace a friend with low health.

### 6.4 Close combat and bows

- **Close combat:** the soldier goes to its slot, turns to the enemy and hits. Between hits it can make a small step to stay in its slot. It does not run after an enemy that leaves the area of the order.
- **Bow:** the archer selects a place with a free line to the enemy, at 10 to 16 blocks.
  - It does not shoot if a friend is in the line. It takes a step to the side or selects a different enemy.
  - If an enemy comes nearer than 6 blocks, it steps back behind the front. If it cannot step back, it fights in close combat.
- **Weapon:** the role and the weapon are in the soldier record. They do not change in a fight.
- **Creepers:** only archers attack them, as now. Other soldiers keep a distance of 7 blocks or more.

### 6.5 Morale, retreat and healing

**Agreed:** an army usually breaks before all its soldiers die. **Proposed:**

- Morale is a value from 0 to 100 for each squad. Losses, a dead leader, enemies on two sides and a bad balance of numbers decrease it. A leader, a win and friends near the squad increase it.
- Below the first limit, the squad makes a **fighting retreat**: one half holds while the other half goes back, then they change.
- Below the second limit, the squad **breaks**: the soldiers run to the retreat point by different ways.
- A soldier with less than 30 percent health changes places with a healthy friend, if there is one.
- A soldier with no way back does not run into the enemy. It fights with its back to a wall, or it stays with its nearest friends.
- A retreat ends at a real place: a camp, a gate or a settlement. The squad collects there and accepts orders again.
- Citizens do not heal by themselves today. The agreed place to heal is the camp.

### 6.6 When a soldier is blocked

A path in Minecraft can end for four reasons: the soldier arrived, the path was only partial, the soldier did not move, or something stopped it. `isDone()` is true for all four. Thus, the soldier must check `Path.canReach()` and its real distance. It must never read "done" as "arrived".

| Cause | How the soldier knows it | What it does |
|---|---|---|
| A friend is in the way | The path is good, but a friend stands on the next places | Takes a different slot, goes around, or takes a different enemy |
| A narrow place is full | `DoorwayTraffic` shows a hold | Follows the door rules (7.4) |
| No path to this slot | The search did not reach it | Tries the other slots of the same enemy in the same search |
| No path to the enemy | No slot can be reached | Archer: finds a place with a free line. Others: release the claim and take a different enemy. |
| No path to any enemy | The squad has the same answer for all enemies | The squad decides (below) |
| Pushed or caught | A good path, but no movement | Makes a new path one time from its current place. Then it uses the row "no path". |
| No way out at all | No path to the squad and no path to the retreat point | Reports "trapped", defends its place, and continues when a way opens |

If the squad cannot reach any enemy, it selects the first possible action:

1. Use archers, if they have a line.
2. Go to a different entrance.
3. Wait at the exits of the enemy, outside the range of its arrows.
4. If the enemy can shoot at the squad and the squad cannot answer, go behind cover.
5. Tell the commander "cannot reach", with the reason. The commander or the player gives a new order.

More rules:

- The soldier remembers a failed goal. It tries the goal again only after the enemy moved, a block changed near the way, or 200 ticks passed. The timer permits a new attempt. It does not give a success.
- A closed wall is a real result. The answers are a gate, a siege crew (later), a blockade or a retreat.
- Soldiers do not place scaffolding in the first version.

## 7. How a group acts together

### 7.1 Squad and leader

- A squad has 5 to 12 soldiers, one leader and one order. An army has one or more squads.
- A squad is a plain record in the simulation. It exists also when no body exists.
- The leader is a soldier or a player. When a soldier leader dies, the soldier with the longest service leads. The squad loses morale and keeps its order.
- When a player leads, the squad uses the player as the moving point of its formation. If the player goes away or dies, the last order stays.

### 7.2 Orders

- An order is data: type, place or target, limits, and who gave it.
- Types from the agreed list: march, hold, escort, besiege, cut a road, formation, charge, retreat. This design adds **patrol** for guards.
- The squad reports a state: moving, in position, fighting, retreating, done, or cannot do it, with a reason.
- "Done" needs a real condition. For example, a march is done when the squad stands at the place.

### 7.3 Formation

| Formation | Use |
|---|---|
| Column | March, streets, bridges |
| Line | Hold and charge. Close combat in front, archers behind. |
| Loose | Under arrows |
| Arc | Around a door, a gate or a bridge end |

- A formation is a list of places around one moving point. Each place must be ground on which a soldier can stand. If it is not, the place moves to the nearest good ground.
- Soldiers take the nearest place. They keep it until the formation changes.
- On a march, one path is calculated for the squad. Soldiers go straight to their place if the ground is free. If not, they follow the way of the leader.
- The leader slows down when too many soldiers are behind. It does not leave them.
- A path search covers a maximum of 48 blocks for a citizen. A longer way needs intermediate points: the exits and streets of a settlement, and points of a coarse route. `RoadRoute` already searches on a grid of 8 blocks. It is only for roads in one cell, so it can be a model, not a finished part.

### 7.4 Doors, gates and bridges

- `DoorwayTraffic` gets a side. Two friends still make way for each other. An enemy never gets the right of way.
- **Attack through a narrow place:** only the soldiers that fit go in, as a column. The others do not make a queue. They look for a second entrance, shoot, or make an arc outside.
- **Defence of a narrow place:** the squad makes an arc on its own side. Two or three soldiers can then fight each enemy that comes through. Nobody stands in the door.
- When the first soldiers are through, they go forward and to the sides, so that the place is free for the next ones.
- If soldiers fall in the narrow place and no soldier gets through, the squad stops the attack and selects a different action from 6.6.

### 7.5 Two or more squads

- Each squad has a sector. A squad takes enemies in its own sector first.
- One squad can hold while a different squad goes around. Only the commander decides this.
- Claims are shared by all squads of one side in the same fight.

## 8. How orders reach soldiers

```
Player: map, or battlefield command ─┐
NPC king: war goal each day ─────────┼─► army ─► squad order ─► claims and places ─► soldier
Garrison: alarm in the settlement ───┘        ◄─ report ◄─ reasons ◄─
```

- All sources use the same order type. A soldier does not know if a player or an NPC gave the order.
- **Player:** far orders on the map, near orders on the battlefield (agreed). The controls are decision 6.
- **NPC king:** `KingOrders.daily` runs one time each day. That is good for a war goal, but too slow for a fight. Each NPC army needs a **commander** that decides each few seconds: attack, hold, go around, or retreat. The commander is plain Java, as `KingAi`.
- **Priority:** the newest order of the ruler wins. Only a broken squad ignores orders, and the player gets a message.
- An order works at once in the first version. Messengers are not planned.
- An order that a squad cannot do comes back to the ruler with a reason in words, for example "The gate is closed".

## 9. Near and far fights

### 9.1 One state, two ways to resolve it

The simulation owns the fight. A `Battle` record holds the sides, the squads, and each soldier with health, place, role and target. Morale is in the squad.

| Rule | Near a player | Far from players |
|---|---|---|
| Orders, claims, morale, retreat | The same code | The same code |
| Movement | Real paths | Speed on a simple front line |
| Hits | Real swings and arrows | A table of hit chance and damage |
| Health and death | Written to the record at once | Written to the record at once |

One soldier is always in only one of the two ways. Thus, no hit counts two times.

### 9.2 The far fight

- It runs in each simulation step (`Simulation.STEP_TICKS`, 20 ticks). A jump of one day calculates 1,200 steps in one tick, so a step must be cheap.
- It works with single soldiers, not only with a total. Thus, the names of the dead are correct, and the change to bodies is simple.
- The number of soldiers that can hit is limited by the claims and by the width of the front. A gate or a bridge makes the front narrow. This gives a wall its value.
- The random numbers come from the battle id, the step number and the soldier id. Thus, a save and a reload give the same result, and one large jump gives the same result as many small steps.
- The table comes from measurements of near fights, not from guesses.

### 9.3 From far to near

1. The area of the fight becomes active: its chunks are loaded and entities move there.
2. The far fight stops at the end of a step.
3. Each soldier that gets a body gets it at its recorded place, on good ground, with its recorded health, role, target and weapon.
4. The fight continues. Nobody gets a free first hit: the time to the next hit is also in the record.

When a far fight becomes near, bodies must appear before a player can see the place clearly. **Proposed:** not nearer than 64 blocks, if the player did not arrive by teleport, login or respawn. In those three cases, bodies appear at once, before the soldiers can hit.

### 9.4 From near to far

1. Health, place, target and time to the next hit are written to the record at each change, not only at the end.
2. When the centre of the fight is no longer active, the bodies go away and the far fight continues with the next step.
3. To prevent fast changes at the border, a fight becomes near when the area and 2 more chunks are active. It becomes far only when its centre is not active.

Soldier bodies in a squad are not saved with the chunk, as trains (ADR 0033). An old body in a chunk file can thus not come back with old health. This changes ADR 0007 for soldiers and needs a new ADR.

### 9.5 More soldiers than bodies

A fight of 60 against 60 does not fit in a limit of 80 bodies.

**Proposed:** the fight has a **front** with bodies and a **reserve** without bodies.

- The two sides share the bodies in proportion to their numbers. For example, 60 against 20 with 40 bodies gives 30 against 10.
- The reserve does not fight. It stands behind its side in the simulation. When a soldier falls, a soldier of the reserve gets a body and walks to the front.
- The new body appears behind its own line, at a place that no player can see. If there is no such place, it appears farther back, at the border of the active area.
- The front limit is a rule of the battle. It is the same near and far, and it does not change when a second player comes. If not, a large army is stronger far away than near.
- Soldiers in a fight get bodies first. The smarter builders design also gives builders of a watched site a priority. **Proposed order:** soldiers in a fight, then builders of a watched site, then the nearest citizens.

### 9.6 Special cases

- **A time jump during a near fight:** the bodies continue in real ticks. The fight ignores the jump. If not, the result would appear in one tick in front of the player.
- **A trapped soldier:** it stays at its recorded place, also far away. It is not free only because the player left.
- **A player in the fight:** the player is a real fighter only near. When the player leaves, the fight continues without the player.
- **The server stops during a fight:** the record has all the data. The fight continues after the start.

## 10. Performance

### 10.1 Known numbers

| Fact | Source |
|---|---|
| The mod tick has a p95 of 4.745 ms with 20 to 32 kingdoms. The limit is 10 ms. The p95 of the total tick is 11.383 ms. | `docs/issues.md`, `docs/testing.md` |
| That mod time does **not** contain the AI of the bodies. It starts after the level tick, and entities run in the level tick. | `TickBenchCheck` |
| The body limit is 80 for each player. Two players in different places can have 160. | `CivConfigModel.bodyLimit`, `BodyLimit` |
| One path search for a citizen visits a maximum of 768 nodes. A search without a result is the most expensive, because it uses the full limit or the full area. | `Villager` (path length 48), `PathNavigation`, `PathFinder` (Minecraft 26.2) |

The time of one search in milliseconds is not measured.

### 10.2 Budget (proposed first values)

- All squads together start a maximum of 8 path searches in one tick. This is a maximum of 6,144 nodes. Waiting soldiers continue their current movement or hold their place.
- One soldier starts a maximum of one search each 10 ticks.
- A failed search has a memory (6.6). It does not run again in the next tick.
- One enemy search for each squad each 10 ticks, not one for each soldier in each second tick.
- A soldier that can walk straight to its place needs no search.
- One step of a far fight with 60 against 60 takes less than 0.1 ms. A jump of one day then takes a maximum of 120 ms for that fight, if the fight does not end earlier.
- With 80 bodies in a fight, the soldier AI adds less than 5 ms to the p95 of the total tick.

The first build phase measures the current cost. The author can then change these values with real data.

## 11. Approaches

### A. Goals for each soldier

Improve `AttackTargetGoal` and add more goals. Each soldier decides alone.

- Good: small steps, known code, no new structure.
- Bad: no real group. Formations, sharing of enemies and retreat need knowledge of the others in each goal. The far fight cannot use the goals, because they need Minecraft. There would be two different rule sets, and similar results would be luck.

### B. A squad controller that commands each step

One controller calculates the place and the action of each soldier. The soldiers only obey.

- Good: the best formations, one place for all rules, easy to use far away.
- Bad: the controller must know each small problem of each body: doors, water, pushes, stairs. When its plan is wrong, the full squad looks stupid. The author approved a design for builders that rejected a similar foreman for this reason.

### C. Hybrid (recommended)

The squad decides **what**: the order, the formation, the open claims, the morale and the retreat. Each soldier decides **how**: it takes a claim or a place, finds its way, hits, and solves its own problems. It reports what it cannot do.

- Good:
  - The squad rules and the decision of a soldier are plain Java. Near and far fights use the same rules.
  - A soldier with a problem solves it alone, and the group continues.
  - It uses the same claim idea as the smarter builders, so the two systems are easy to understand together.
  - Guards can use it now, before armies exist.
- Bad:
  - It has more parts than A.
  - The border between squad and soldier must stay clear. If the two decide the same thing, soldiers change their mind all the time. The rule is: the squad never selects a path, and a soldier never changes the order.

**Recommendation: C.** The agreed need for similar near and far results makes A a bad base. The wish for smart single soldiers makes B a bad base.

## 12. Decisions for the author

The most important decisions are first.

### 1. How large can a visible battle be?

- **a.** Keep 80 bodies. The rest is a reserve that walks in when soldiers fall. **(recommended)**
- **b.** Use a higher limit in a battle, for example 160. This looks better, but it costs more. The cost is not measured.
- **c.** Make armies smaller, so that all soldiers have bodies. This changes the agreed 40 to 60 soldiers.

Effect: the handover, the far fight, and the server load. Start with **a**, and examine **b** after the measurement.

### 2. Are guards and soldiers the same people?

- **a.** Two jobs with one brain. Guards stay at home. **(recommended)**
- **b.** One job. A ruler sends guards to war. This is simpler, but the settlements then have no protection against monsters.
- **c.** Two jobs, but a ruler can send guards to war in an emergency.

Effect: the job list, the Citizens screen, and the population that a war uses.

### 3. Who decides to retreat?

- **a.** The squad breaks by itself when its morale is too low. The order "hold" makes it stay longer, but not for ever. **(recommended; it agrees with the rule that armies usually break)**
- **b.** Only the ruler gives the order to retreat. The player has more control, but armies fight to the last soldier.
- **c.** The ruler selects a limit for each army.

Effect: losses, the feeling of control, and the result of far fights.

### 4. When are two kingdoms enemies on the battlefield?

- **a.** Only after a declared war or a first attack. The war is a record. The value -30 becomes "bad relation". **(recommended; it follows the agreed rules)**
- **b.** Automatically, when the relation is -30 or lower, as in the code now.

Effect: whether patrols of two NPC kingdoms start to fight without a decision. It also changes the annexation rule, which reads the same value.

### 5. Which soldiers come first?

- **a.** Swordsmen and archers, because guards already use these weapons. **(recommended)**
- **b.** Also spearmen, who hold a line. The weapon and its reach are not decided.
- **c.** All seven units together. This makes the first version large.

Effect: the size of the first version, and the models that the author must make. Armour is not visible today, so units need a different sign, for example clothes.

### 6. How does a player give orders on the battlefield?

- **a.** The player looks at a place or an enemy, and presses a key for a small menu: move here, hold, charge, retreat, follow me. **(recommended)**
- **b.** Only the royal screen and the map.
- **c.** A command item, for example a horn or a banner in the hand.

Effect: the user interface and the network code. The AI is the same for all three.

### 7. What can an ordinary soldier open or climb?

It is agreed that soldiers do not destroy blocks.

- **a.** They open wooden doors, as citizens do now, and also fence gates (new). They do not climb walls. **(recommended)**
- **b.** They also use ladders that they carry. Walls are then weaker, and the AI needs new movement.
- **c.** They do not open doors of an enemy. A simple house is then a perfect fortress.

Effect: how strong a wall or a closed house is before siege crews exist. The gate of a capital is an open passage of 5 blocks now (`docs/template-dimensions.md`). It cannot close. Thus, a wall slows an attack but does not stop it, until the author makes a gate that closes.

### 8. Does a kill in war cost reputation?

- **a.** No cost for enemy soldiers in a declared war. Civilians cost the same as now. **(recommended)**
- **b.** The same cost as now. A player then becomes hated after two kills.

Effect: whether players can fight next to their soldiers.

### 9. What do civilians do when enemy soldiers come?

- **a.** They run to their houses or away from the enemy. Militia fights only after an order. **(recommended)**
- **b.** Able adults attack, as they attack a hostile player now. Many citizens then die.

Effect: the losses of a settlement, and the use of the agreed militia.

### 10. Can arrows hurt friends?

- **a.** Archers do not shoot through friends, and an arrow that hits a friend of the same side does no damage. **(recommended)**
- **b.** Archers try not to shoot through friends, but an accident hurts.

Effect: small. Option **b** is more realistic, but players can see it as stupid.

## 13. Assumptions about the military, not decided

This design uses simple stand-in values for these points. The full design of part 2 must decide them.

- The number of soldiers in a squad, and the number of squads in an army.
- How recruitment and training work, and how long they take. The effect on jobs, food and tax is agreed, but not the numbers.
- The cost, the levels and the strength of equipment.
- The effect of supply, tiredness, surprise and terrain on a fight. The design has inputs for them. The stand-in value is "no effect".
- Rest, sleep and food of soldiers on a march.
- Siege length, and how a wall changes a far battle. This is already open in the war engine decisions.
- Full march speed on roads is agreed, but roads between settlements are off by default (ADR 0051). The author must decide what a road is for an army.
- Whether iron golems fight enemy soldiers. Stand-in: yes, inside their settlement.
- Rules for players who are offline during a war.

## 14. Tests

### 14.1 Unit tests (plain Java)

- **Decision:** one test for each row of the tables in 6.1 and 6.6.
- **Claims:** 6 soldiers and 3 enemies give 2 claims for each enemy. A dead enemy releases its claims at once.
- **No change of mind:** two enemies with almost the same score do not cause a change in each decision.
- **Squad:** a retreat starts at the limit, a dead leader is replaced, and the order stays.
- **Far fight:**
  - equal sides win approximately the same number of fights;
  - one more soldier never makes a side weaker, on the average of many fights;
  - a narrow front helps the smaller side;
  - one jump of a day gives the same result as 1,200 steps;
  - a save and a load in the middle do not change the result.
- **Handover:** far to near to far with no time between them changes nothing in the record.

### 14.2 Game tests

Each scene uses its own test environment, as ADR 0009 says.

| Scene | Expected |
|---|---|
| A guard first sees a zombie at 4 blocks | It attacks and does not flee |
| 6 against 3 on open ground | The 6 divide the enemies |
| 8 soldiers, one door, one enemy inside | No queue. Some make an arc or use the second entrance. |
| An enemy on a pillar, no archer | The soldiers go behind cover or hold the exits |
| An enemy on a pillar, one archer | The archer finds a line and shoots |
| A bridge of 1 block, one squad on each side | No soldier makes way for an enemy |
| A soldier in a pit | It reports "trapped". It does not teleport. It joins the squad after a block opens the way. |
| A closed wall | The squad reports "cannot reach" with a reason |
| The area unloads in a fight and loads again | The same living soldiers, no additional health, and places that agree with the record |

### 14.3 Signs of stupid behaviour

The test counts these values for each soldier. The limits are first values. The measurement of the current guards gives the start point.

| Sign | How to measure it | Limit |
|---|---|---|
| Idle | Ticks with a known enemy that can be reached, and with no claim, place or movement | 5 percent of the fight |
| Blocked | Ticks with a path, but less than 0.5 blocks of movement in 20 ticks, and no enemy in reach | 5 percent of the fight |
| Longest block | Longest time in the state "blocked" with no new decision | 40 ticks |
| Wasted hits | Swings for which `doHurtTarget` returns false | 15 percent of all swings |
| Too many on one enemy | Ticks with more claims than permitted | 0 |
| Same failed path | Searches for the same goal from the same place with no change in the world | 0 before the retry time |
| Queue | 3 or more soldiers behind each other at a narrow place for more than 40 ticks, with a different action possible | 0 |
| Hits on friends | Arrows that hit the same side | 0 in the fixed scenes |
| Teleport | More than 2 blocks in one tick with no fall, push or vehicle | 0 |
| False "done" | An order is done, but its condition is not true | 0 |

### 14.4 Do near and far agree?

A separate check, not a part of each test run, does the same fights in the two ways: 5 against 5, 10 against 10, 10 against 6, archers against swords, and a gate.

- Do 40 or more near fights for each pair, because one fight is mostly luck.
- **Limits (first values):** the share of wins differs by a maximum of 15 percentage points. The mean number of survivors differs by a maximum of 15 percent of the start number.
- Change the table of the far fight until the check passes. Do not change the near fight to match the table.
- Do one more group of fights that change from near to far in the middle. They must give the same shares.

## 15. Build phases

The author must approve the design first. Each phase has its own test and its own value.

| Phase | Content | Test | Can start before the full military plan? |
|---|---|---|---|
| 0. Measure | The counters of 14.3, the fight scenes with current guards, and the cost of 80 bodies in a fight | The report gives numbers | Yes |
| 1. One good guard | The decision function, no wrong flight, fixed weapons, blocked rules, path budget, patrol that skips a closed point | Unit tests, and the scenes with one guard | Yes. Wait until `feat/smarter-builders` is merged, because it changes the same movement code. |
| 2. The garrison as a squad | Shared perception, claims, slots, door rules with sides, alarm, retreat to the centre | The scenes with 6 to 8 guards | Yes. It needs decisions 2, 3 and 10. |
| 3. Records and far fights | Soldier, squad and battle records with a save format, and the far fight. Test armies come from a `/civ` debug command. | Unit tests of 14.1 | Yes, with stand-in strength values. It needs decisions 1 and 4. |
| 4. Handover | Far to near to far, front and reserve, priority of bodies | The unload scene, and the check of 14.4 | Yes, with test armies. It needs decision 1. |
| 5. Orders and marches | Formations on the march, long routes, orders of the player, reports | March scenes, order states | Partly. The AI part can start. The user interface needs decision 6. |
| 6. NPC commander | Attack, hold, go around and retreat. The king selects the war goal. | Unit tests with fixed situations | Partly. War goals and supply need the military plan. |
| 7. Other units and sieges | Spearmen, militia, cavalry, siege crews, scouts | New scenes | No |

**Recommended start:** phases 0 to 2. They make the current guards better, and they show if the approach is good before an army exists.

## 16. Not verified

- The agent read the code of the mod and of Minecraft 26.2. It did not run the game. The problems in section 4.2 are thus conclusions from the code.
- The time of one path search, and the cost of 80 bodies in a fight.
- Whether 64 blocks is a good minimum distance for new bodies in the real game.
- Whether the limits in 14.3 and 14.4 can be reached.
