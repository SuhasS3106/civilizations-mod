# War engine: decisions of the author, 2026-12-24

Status: waits for the final confirmation of the author. No code starts before that.

This document records four rounds of questions and answers. It adds to the [military master plan](2026-12-23-military-master-plan.md), the [soldier AI design](2026-12-23-soldier-ai-design.md) and the [war engine decisions](2026-12-19-war-engine-decisions.md). If the documents are different, this document is correct.

Labels:

- **Author**: the author said it.
- **Accepted**: the agent recommended it. The author accepted it, also by no answer.
- **First value**: a number or a detail that the agent selected. A test can change it.

## 1. Playtest switches

**Author:** the author wants to compare some rules in the game. The code has the two versions of each rule. A command changes them in a running world.

| Switch | Values | Default (first value) |
|---|---|---|
| Combat of a player against soldiers | `hero`: normal Minecraft only. `counter`: soldiers also use shields, axes against shields, knockback, slowness and crossbow fire on one target. | `hero` (the author prefers it) |
| Lone capture | `off`: the town hall clock runs only when soldiers of the attacker are present. `on`: one player is sufficient. | `off` |
| Soldier brain | `rules`: only fixed rules. `network`: trained networks and the fixed safety rules (section 12.4). | `rules` until the networks are better |
| Portals for NPCs | `ruined`: only repaired ruined portals. `building`: only a portal building in a settlement. | `ruined` |

The `counter` mode uses only effects that Minecraft has. It does not add a second damage system.

**Why this matters (calculated, not tested):** on Normal difficulty, an iron sword does approximately 0.5 damage to a player in full netherite with Protection IV. The protection time permits 2 hits each second. A player with full food can heal faster than that. In the `hero` mode, foot soldiers of era 1 thus cannot kill such a player.

## 2. Knowledge, research and eras

### 2.1 Three parts

**Author:**

1. **Knowledge** is the result of a formula. It uses the number of buildings and their levels. It is a capacity. It does not start research and it does not change the era.
2. **Research** needs Knowledge and goods: crowns, wood, metal and others.
3. **A new era** needs research.

Each kingdom has its own era. Players on one server can thus be in different eras. There is no fixed date for an era, also not for NPC kingdoms.

### 2.2 Knowledge

- **Accepted:** more buildings of one type give less and less. Many cheap houses cannot unlock jet aircraft.
- **First value:** sort the buildings of one type by level. The first gives its full level, the second one half, the third one third, and so on. Add the results of all types.
- **Accepted:** the buildings of a captured settlement count when its approval is good again.
- **Accepted:** if Knowledge decreases, finished research stays. The kingdom cannot start topics above its new Knowledge.
- Knowledge is calculated, not stored.

### 2.3 Research

- **Author:** research takes time, as in Clash of Clans. The ruler pays at the start. Then a timer runs. This is an exception to the rule "labour, not timers" of the vision.
- **Accepted:** a kingdom researches one topic at a time. It can put more topics in a queue.
- **First value:** research needs a library, later a university, then a laboratory. The author builds these structures. A higher level permits later topics. There is no job "scholar", because the timer replaces the labour.
- **First value:** the timer uses game time. It also runs when the ruler is offline and the server runs.
- **Author:** an ally can make a topic faster. The ally pays for it. The ally must have that topic. Allies cannot trade topics.
- **Accepted:** a kingdom that captures a library, a university or a laboratory gets one half of the work of one topic that the old owner had.
- NPC kings use the same rules.

### 2.4 The research tree

- **Author:** the screen is a vertical tree. Eras divide it into bands.
- **Accepted:** a topic unlocks buildings, units and upgrades. The kingdom must still build them.
- **Accepted:** all topics are possible in the end. The order is the strategy.
- **Author:** the last topic of an era needs all other topics of that era. The last topic starts the next era.
- **Accepted:** the last topic also needs the key buildings of the era, for example a steelworks.
- A kingdom without a coast must also research the ship topics. It does not have to build a dock or a ship. No topic can thus need a building that only a coast permits (first value).
- The topics are data files, as units and buildings are.
- **Author:** the layout of the [example page](https://claude.ai/artifact/9uuYh4H4o1QoRuFqXj8yC9#tree) is approved. No more concepts are necessary.

The approved layout:

- The tree goes from the top (Medieval) to the bottom (Modern). Eight branches continue through the eras.
- The last topic of an era is a wide bar. All branches go into it and come out in the next era.
- A topic can need a different topic of the same era. A line shows this. Finished lines and topics are gold. Locked topics have a dashed edge.
- A click on a topic shows what it unlocks and what is missing.

The topics and the links below are examples (first values). "A, then B" means that B needs A.

| Branch | Medieval | Gunpowder | Industrial | Machine | Modern |
|---|---|---|---|---|---|
| Soldiers | Spearmen, then Archers | Musketeers, then Grenadiers | Riflemen, then Machine guns | Paratroopers | Helicopters |
| Artillery | Siege workshop | Cannon, then Mortar | Field guns | None | Guided missiles |
| Defences | None | Star forts (needs Cannon) | Trenches | Bunkers | None |
| Vehicles | Cavalry | None | Armoured train | Tanks | Battle tanks |
| Messages | Portal messengers, then Portal armies | None | Telegraph | Radio | Radar, then Drones |
| Ships | Cogs and galleys | Sailing warship | Ironclad | Submarine, then Aircraft carrier | Missile destroyer |
| Aircraft | None | None | Balloon | Fighters, then Bombers | Jet fighters |
| Tactics | Siege tactics, then Flank and harass, then Ambush and feints | Drilled soldiers (brain level 2) | Trench defence, then Veteran soldiers (brain level 3) | Tank breakthrough, then Sea landings | Professional soldiers (brain level 4), then Air strike first |
| **Last topic** | Powder | Steam and steel | Engines and fuel | Electronics | None |

The list has only military topics now. Topics for the economy and the town come later in the same tree.

## 3. Information and messengers

**Author:** information does not travel at once in the lower eras. A messenger carries it. If the messenger dies, the information is lost.

### 3.1 How information travels

| Era | News and orders over a long distance |
|---|---|
| 1 and 2 | Messenger |
| 3 | At once between places with a telegraph wire. An enemy can cut the wire. In other places, a messenger. |
| 4 and 5 | Radio, at once |

- **Accepted:** orders and news use the same rule. An order from the map can thus arrive too late.
- Orders with the horn to squads in range work at once.

### 3.2 The messenger

- **Accepted:** the messenger is a job of a citizen. Its place of work is the town hall.
- **Author:** a messenger is only a number, unless a player loads the chunks of its position. Then it has a body.
- **Author:** the messenger goes to the nearest road or station on its way. A road or a train makes it faster.
- **Author:** a message arrives when the messenger is in a specified radius of the player, or inside the walls of the capital.
- **First value:** the radius is 32 blocks. News that arrives in the capital arrives at the player, at each distance.
- **Accepted:** the messenger rides to the player if the player is in the kingdom. If not, it goes to the capital.
- **Accepted:** the killer of a messenger can read the message. The sender sends a second messenger if no answer comes in two times the normal travel time. Allied players can carry messages.

### 3.3 What the screens show

- **Accepted:** in peace, the numbers of the economy are live.
- **Accepted:** if a settlement is attacked or cut off, its panel stops at the last report and shows the age of the report. The only sign is "No news from <settlement>". A player at the place sees the truth.
- **Author:** in the world, a player sees the real enemy soldiers and can attack them. Maps show only their statistics.
- **Author:** a key shows the statistics of the enemy squad that the player looks at.
- **Accepted:** the statistics are an approximate size and a state: steady, shaken or broken. Only squads that the player or their soldiers can see have statistics. Scouts give better values.

## 4. Sleep

- **Author:** a player cannot sleep when a part of their country is attacked and the player knows it.
- **Accepted:** a player can still **rest** in a bed for approximately one minute. Rest removes the fatigue. It does not skip the night. Without this rule, a long siege could kill the player.
- **Accepted:** if a message about an attack arrives, a sleeping player wakes up.
- **Accepted:** marches, supply and sieges continue when a night is skipped. A battle ignores the skip. The town hall clock counts only real ticks.
- **Accepted:** the cost of no sleep:

| Days without sleep | Effect |
|---|---|
| 3 | Slower healing |
| 4 | Also slowness and dark edges of the screen |
| 5 | Also weakness |
| 6 and more | Also damage, but never below 6 health (3 hearts) |

Nausea is not used, because it makes some players sick.

## 5. Soldiers

- **Accepted:** all recommended answers in section 12 of the soldier AI design, except number 10.
- **Author (number 10):** an arrow hits the body that is in its way, also a friend.
- **Accepted:** in one kingdom, the results are the damage and a small loss of morale. A hit on a soldier of an ally decreases the relation a little, and a death decreases it more. It does not start a war.
- **Accepted:** an archer does not shoot if a friend is directly in front of it.
- **Accepted:** a soldier costs 1 crown each day from the war chest. Morale decreases after 2 days without pay. Soldiers go home after 5 days.

## 6. War

### 6.1 Why an NPC king attacks

**Accepted.** The king needs one of these reasons, and victory must be probable:

- **Shortage (author):** the king has too little of a good, and the target has it. The king first sends an offer or a demand. If the answer is no, or there is no answer for 2 days, he sends a **raid**. A raid steals goods and goes home. More raids become a war.
- **Land:** the target claimed land that the king also claims.
- **Revenge:** the target broke a treaty or killed citizens.
- **Weakness:** the army of the target is away or its approval is low, and the king is aggressive.
- **Alliance:** an ally asks for help.

The rule "no attack in the first 10 days of a player king" stays. It is also valid for raids (first value).

### 6.2 Offline players

**Author:** an AI commander defends the kingdom. **Accepted:** enemies can raid, besiege and win battles, but the town hall clock stops. NPC kings do not declare war on a kingdom with no player online.

### 6.3 Peace

**Accepted:** the demands are land, crowns, goods, prisoners and a limit on weapons. The war score limits them. A peace has a minimum of 20 days. A ruler that breaks it loses trust with all kingdoms. Prisoners go home at peace.

## 7. The gate

- **Author:** the gate is one item, as a large door. It has the states open and closed. It is animated.
- **Accepted:** the player puts it into an opening. It fills the opening, to a maximum of 9 by 9 blocks.
- **Accepted:** all parts have one state and one health value. One animated model covers the parts. The collision agrees with the state.
- **Accepted:** the gate closes at an alarm. Citizens and allies can open it. Enemies must break it. Redstone works as with a door.
- A Minecraft door connects 2 blocks. The gate connects up to 81 blocks, so it needs its own code for its parts. The door is the model for its states.
- The template of the gate stays as it is. The gate item goes into its opening of 5 by 6 blocks.

## 8. Structures and the military complex

- **Author:** the author designs all buildings. There is no limit on their dimensions. Code and generation read the real size of each template. No number in the code is an assumed size.
- **Accepted:** agents make the models of craft in Blocksmith, and the author approves them. An era is not complete if a box is still in the game.
- **Accepted:** a `/civ` command exports a structure of any size. A structure block of Minecraft saves a maximum of 48 blocks on each side, so a long runway does not fit.
- **Author:** large military buildings go in a **military complex** outside the settlement. Its code follows the settlement flag, with some changes.

| | Settlement flag | Military complex |
|---|---|---|
| Land | Claims land | Claims land in the same way, and can be on foreign land. Corrected on 2026-12-31: see the [rail network design](2026-12-31-rail-network-design.md), section 12. |
| Centre | Town hall | Flag. No town hall. |
| People | Citizens | Soldiers and workers. No civilians. |
| Layout | Automatic | The player places the buildings: army camp, airfield, vehicle works |
| Capture | One day at the town hall | Defeat the defenders, then hold the flag for one full day (changed on 2026-12-31) |

The [larger settlements design](2026-12-24-larger-settlements-design.md) leaves airfields for a later design. The military complex is that design for airfields. A factory such as the vehicle works can use an industry lot of a capital or a place in a complex (first value). A dock needs a coast and its own rules.

**Accepted.** An army camp can be here or near a settlement. Builders make the ground flat for the real size of the template. The placement refuses ground that is too steep, and gives the reason.

## 9. The Nether

### 9.1 General

- **Accepted:** the Nether is neutral. It has no claims, settlements or complexes.
- One block in the Nether is 8 blocks in the overworld. A march of 6 to 10 minutes becomes approximately 1 minute. Thus, NPCs need a prepared way.
- **Accepted:** NPCs use only a **Nether road**. Citizens build this protected tunnel between two portals of the kingdom. Ambushes and battles can occur there. Without a player near it, a journey is only a number.
- **Accepted:** soldiers, messengers, horses and wagons can use it. Tanks, aircraft and ships cannot.
- **Accepted:** portals are two topics late in era 1: first messengers, then armies and wagons.

### 9.2 NPCs and the portals of players

**Author, very important:** the world must actively prevent an NPC from using a portal that a player built. Players will push NPCs into portals with pistons and boats. For the NPC, the portal does not exist. The NPC goes through the portal blocks and nothing occurs.

Rules for the code:

- The rule is in the portal check of the entity, not in the AI.
- It is valid for each NPC of the mod: citizens, soldiers, guards and messengers.
- It is valid for each cause: walking, pistons, water, knockback, boats, minecarts, horses and leads.
- A vehicle with an NPC in it does not teleport. The NPC stays in it.
- An NPC uses a permitted portal only as a part of its journey. A push into a permitted portal also does nothing (first value).
- Game tests cover each cause.

### 9.3 Portal guard

**Author:** the portal guard is a **building**. It prevents that an enemy opens a portal in a radius around it. An enemy cannot make a second portal in the Nether and arrive in the capital.

First values:

- The radius is 128 blocks.
- An enemy cannot light a portal in the radius.
- If an enemy goes through a portal in the Nether and the exit is in the radius, the exit moves to a place outside the radius. This is also valid if a portal of the owner is in the radius. If not, that portal is a way around the guard.
- "Enemy" is each player that is not a ruler or an ally of the kingdom. A surprise attack in peace is thus also not possible.
- If the building is destroyed or not repaired, the protection stops.

## 10. Multiplayer, saves and performance

- **Author:** the mod is in development. Old worlds do not have to load. The military part needs no migrations and no saved example files.
- **Author:** multiplayer tests start on 2026-12-24. Each step of the build order is tested with two or more players.
- **Accepted:** the first public release comes when era 1 is complete.
- **Accepted:** the computer of the author is the target for 240 soldiers at 60 frames each second. A setting decreases the visible soldiers on slower computers. The other soldiers wait in the reserve.
- The author reviews the horn and the map (concepts 10a to 10d) after this plan. The screens wait for that review.

## 11. Build order

**Author:** the agent selects the order. This order replaces section 10 of the master plan. The content and the proof of a step stay in the master plan, if the step is there.

| Step | Content | Master plan |
|---|---|---|
| 1 | Clean test suite (in progress). First multiplayer test. | New |
| 2a | Load test with 240 soldiers | 1 |
| 2b | NPC economy: `kingdomSurvivesAYear` passes with 5 seeds. At the same time as 2a. | Part of 8 |
| 2c | Musket for the player, with flying bullets (section 13) | New |
| 3 | Craft test: aircraft, tank, ship | 2 |
| 4 | Core: records, data files, orders, saves, playtest switches | 3 |
| 5a | Hit prediction and far battles | 4 |
| 5b | Knowledge and the research tree. At the same time as 5a, because it uses different code. | New |
| 5c | Gun table, attachments, enchantments and gunsmith for era 2 (section 13) | New |
| 6 | Soldier AI, guards first | 5 |
| 7 | Near battles and calibration | 6 |
| 8 | Army life: camp, pay, supply, roads, military complex, export command | 7 |
| 9 | Messengers, reports, frozen panels, sleep | New |
| 10 | Command UI, after the review of the horn | 9 |
| 11 | Craft and medieval units, siege weapons, animated gate. Energy and deposits as data. | 10, part of 8 |
| 12 | War, raids, peace, NPC kings | 11 |
| 13 | Portals, Nether road, portal guard. **Era 1 is complete.** | New |
| 14 | Era 2 | 12 |
| 15 | Era 3, with the telegraph | 13 |
| 16 | Air | 14 |
| 17 | Tanks and modern sea | 15 |
| 18 | Combined operations. **Era 4 is complete.** | 16 |
| 19 | Era 5 | 17 |
| 20 | Large multiplayer | 18 |
| 21 | Balance and texts | 19 |

The larger settlements design is separate work. Its lots must be ready before step 8, because new buildings need space.

Why this order:

- The load test and the NPC economy are first, because each can stop the plan.
- The research tree is early, because each later unit and building needs its topic.
- Messengers come before the UI, because they change what the UI shows.
- Portals come after war, because the portal guard has no use without enemies.

## 12. Tactics

### 12.1 Three levels

| Level | Decides |
|---|---|
| Army | The strategy |
| Squad | Its part of the strategy, in formation |
| Soldier | Its target and its next action |

- **Accepted:** the player selects a strategy for the army. The horn can take any squad out of it. The other squads continue.
- **Accepted:** a squad has a setting. `strict` holds the order in each case. `flexible` (default) can take cover or attack a near danger, and then returns.
- **Accepted:** a general, selected from the soldiers, leads the army when the player is away. More experience gives faster reactions and more difficult strategies. If the general dies, morale decreases and the next officer leads.

### 12.2 Strategies of era 1

**Accepted.**

| Strategy | What the army does |
|---|---|
| Hold the line | Spearmen in front, archers behind. Nobody follows the enemy. |
| All-out charge | All squads attack one weak place at the same time: a gap, a tired squad, or archers with no protection. The sides are then open. |
| Flank | One group holds the enemy. A different group attacks the side. |
| Feigned retreat | The army goes back, then turns against the soldiers that follow |
| Ambush | The army hides until the enemy is near |
| Harass | Archers and cavalry attack, go back and repeat |
| Siege | Surround, cut the supply, break the gate, go in |
| Fighting retreat | One half protects while the other half goes back |

- Later eras add trench defence, moving artillery fire, tank breakthrough, air attack first, and landing from the sea.
- Hold the line, all-out charge and fighting retreat are available at the start. The others are topics in a new branch **Tactics** of the research tree.
- A player can make a strategy on the map. Each squad gets some steps with conditions, for example "wait until the enemy is at the bridge, then charge". The player can save it with a name. NPC kings use the same data format.

### 12.3 Units, ground and enemy commanders

- **Author:** the result comes from the numbers of each unit: health, damage, reach, speed, armour and morale. They are in data files. **First value:** there is no direct bonus of one type against a different type. Normal Minecraft hits stay.
- **Accepted:** high ground gives archers more range, forests hide soldiers, bridges and gates make the front narrow, and night decreases the distance of sight.
- **Accepted:** an NPC commander selects a strategy from what its scouts saw. It changes a strategy that fails. Aggressive kings charge, careful kings hold, and clever kings ambush. A king that sees the same trick again expects it.

### 12.4 Brains

**Author:** soldiers use small neural networks that a genetic algorithm makes. A squad has one more network. Better intelligence is research. All soldiers of one level use the same network, so the mod stores only one set of networks for each level.

- **First value:** fixed rules always do these parts: obey the order, find the path, use doors, and stay out of lava, fire and deep falls. The network selects only from permitted actions.
- The soldier network selects an action: attack, block, dodge, take cover, go back or help a friend. The squad network selects a tactic: hold, flank, follow or go back.
- Traits such as courage and experience are inputs. Thus, soldiers with one network do not all act in the same way.
- A soldier record stores no network. The kingdom stores its level.
- The networks are made before a release, in a fast battle simulator with two dimensions. They do not learn in the world of a player.
- The version with only rules comes first. It is the first opponent in the training. A playtest switch selects rules or networks.

Levels (first values):

| Level | Hidden layers | Also better |
|---|---|---|
| 1 Militia | 24, 24 | Slow reaction. Sees only its own fight. |
| 2 Drilled | 50, 50, 50 | Normal reaction. Knows the targets of its squad. |
| 3 Veteran doctrine | 80, 80, 80 | Knows the sides and the ground |
| 4 Professional | 128, 128, 128 | Fast reaction. Knows the requests of other squads. |

- A larger network is not always better. A level is correct only if it wins at least 60 percent of equal battles against the level below it. If not, it is trained again.
- A smarter soldier does not get more health or damage.
- Each unit type can have its own network in each level.

Measured on the computer of the author on 2026-12-24, in Java 25 and not in Minecraft. 240 soldiers, one decision each 10 ticks, 8 networks:

| Hidden layers | Memory for one network | p95 for one tick |
|---|---|---|
| 24, 24 | 8 KB | 0.02 ms |
| 50, 50, 50 | 31 KB | 0.08 ms |
| 128, 128, 128 | 159 KB | 0.50 ms |

These values do not include the work to collect the inputs.

### 12.5 What a soldier senses

**Accepted.** The soldier network has 48 inputs:

| Group | Inputs | Content |
|---|---|---|
| Self | 8 | Health, armour, tiredness, courage, experience, weapon ready, ammunition, under fire |
| Order | 7 | Hold, attack, retreat (one input each), strict or flexible, distance to the post, direction to the post (2) |
| Three nearest enemies | 18 | For each: distance, direction (2), health, reach of its weapon, aims at this soldier |
| Friends | 6 | Distance to the nearest friend, direction (2), a friend needs help, number of friends near, a friend is in the line of fire |
| Ground | 5 | Difference in height, distance to cover, direction (2), already in cover |
| Squad | 4 | Morale, numbers compared with the enemy, open side, a different squad asks for help |

- Directions are relative to the direction in which the soldier looks.
- A lower brain level gets fewer inputs. An input that a level does not have is zero.
- Soldiers do not cheat. They use only what the squad saw or heard, and the last known position with its age.
- Sight (first values): 48 blocks in the day, 24 blocks at night, one half of that in a forest. A scope increases it. The vision of 24 blocks for guards against monsters stays.
- A gunshot is heard at 100 blocks. It gives only an approximate direction.

### 12.6 What the training rewards

**Accepted.** The score is for the full squad, not for one soldier:

| Goal | Points |
|---|---|
| Followed the order | 40 |
| Won the fight | 30 |
| Friends that are alive | 20 |
| Damage to the enemy | 10 |

- A squad loses points if it hits friends, runs without permission, wastes ammunition or does nothing.
- With `strict`, soldiers can die for the order until morale breaks. With `flexible`, they can go back to stay alive, and then return.
- Each training battle has random ground, numbers and weapons. The opponents are the fixed rules and older winners.
- The final test uses battles that were not in the training, and then near battles in Minecraft.

### 12.7 Position in the build order

- The simulator is a part of step 5a. The rules are step 6. The networks come after step 7, when near battles can test them.
- The branch Tactics and the brain levels are data in step 5b.

## 13. Guns

**Author:** the mod has guns and bullets. The player can also craft them. There are attachments, enchantments, a gunsmith job, and a gun table block that opens a screen to change a gun. It must be fun.

### 13.1 Bullets

- **Accepted:** a bullet flies. It is fast, it can be seen for a short time, and it falls at a long distance. This replaces the one ray at the time of the shot in the master plan (2.3).
- A bullet is not an entity. It is a small record. Each tick, one ray tests the next part of its way. The load test must measure this.
- Bullets hit friends. They break glass, but no walls.
- **Accepted:** Minecraft protects a creature for 10 ticks after a hit. Bullets that hit in this time are added together, so that each one counts. Each hit sends the new total, and Minecraft does the difference.

### 13.2 Guns

Players and soldiers use the same guns. All numbers are first values in the weapon files.

| Era | Gun | Damage | Shots before a reload | Good range (blocks) | Special |
|---|---|---|---|---|---|
| 2 | Pistol | 8 | 1 | 24 | Fast to draw |
| 2 | Musket | 14 | 1 | 60 | Slow reload, smoke cloud |
| 2 | Blunderbuss | 8 × 2.5 | 1 | 12 | Strong push |
| 3 | Rifle | 12 | 5 | 100 | Accurate |
| 3 | Revolver | 7 | 6 | 40 | Fast shots |
| 3 | Machine gun | 3 | 50 | 80 | Must stand on the ground. Stops squads. |
| 4 | Submachine gun | 2.5 | 30 | 32 | Automatic |
| 4 | Sniper rifle | 18 | 5 | 160 | Slow |
| 4 | Rocket launcher | Blast | 1 | 80 | Against craft |
| 5 | Assault rifle | 3.5 | 30 | 80 | Automatic |
| 5 | Guided missile launcher | Blast | 1 | 160 | Follows a craft |

- The right mouse button aims, the left mouse button fires, and `R` reloads.
- Each gun has recoil, a flash, smoke and its own sound. A gun does not jam.
- A captured gun works for each player, but it needs ammunition.

### 13.3 Crafting

**Author:** the player can craft guns. **First values:**

- Research in the kingdom unlocks a recipe. The topic Musketeers unlocks the guns of era 2, the gun table and the gunsmith.
- **Author:** guns use the concept "Assemble it" of the [gun table concepts](https://claude.ai/artifact/8m98tk2zE7HDLt9ftvAd7f). The player makes parts and ammunition at a normal crafting table, and then puts the parts together at the gun table.
- Each part clicks into its place. The gun shows the materials of its parts.
- The wood of the stock changes only the look. The metal of the barrel (iron or copper) changes the numbers.
- The musket of step 2c uses a normal crafting recipe with the same parts, until the gun table exists.
- A gun from the arsenal and a crafted gun are the same.

| Result | Ingredients |
|---|---|
| Barrel | 3 iron ingots in a line |
| Flintlock | 1 flint, 1 iron ingot, 1 redstone |
| Stock | 3 planks |
| Musket | 2 barrels, 1 flintlock, 1 stock |
| Pistol | 1 barrel, 1 flintlock, 1 planks |
| Blunderbuss | 1 barrel, 1 copper ingot, 1 flintlock, 1 stock |
| 4 paper cartridges | 1 paper, 1 gunpowder, 1 iron nugget |
| Gun table | 3 iron ingots, 1 crafting table, 2 planks |

- Guns from era 3 use steel, a mechanism and metal cartridges. Launchers use rockets. These recipes are written with their era.
- For the kingdom, cartridges are light ammunition, and rockets are heavy ammunition.

### 13.4 Gun table and attachments

**Author:** the screen uses the concept "Workbench". The gun is in the middle, its slots are around it, its numbers are at the right, and the attachments of the player are below. The gun table thus has two screens: Assemble and Workbench.

The gun table shows the gun, its slots and its numbers before and after a change. A change costs only the attachment. The player can take an attachment off and get it back. Each attachment has an advantage and a disadvantage.

| Slot | Attachment | Era | Advantage | Disadvantage |
|---|---|---|---|---|
| Barrel | Bayonet | 2 | Close combat with the gun | Slower to aim |
| Barrel | Long barrel | 2 | More range | Slower to aim |
| Barrel | Suppressor | 4 | Heard at 25 blocks, not 100 | Less damage |
| Sight | Iron ring sight | 2 | Less spread when it aims | Less view to the sides |
| Sight | Scope | 3 | Zoom | Bad at a short distance |
| Sight | Red dot | 5 | Fast to aim | No zoom |
| Stock | Heavy stock | 2 | Less recoil | Slower to walk when it aims |
| Stock | Light stock | 3 | Fast to aim | More recoil |
| Magazine | Speed loader | 3 | Fast reload | Fewer shots |
| Magazine | Large magazine | 4 | More shots | Slow reload |
| Below | Grenade launcher | 5 | One grenade | Heavy |

- The weapon file tells which slots a gun has.
- The player can also select a colour for the stock and a name for the gun.

### 13.5 Enchantments

They come from the normal enchanting table, books and anvil. Unbreaking and Mending also work.

| Enchantment | Levels | Effect |
|---|---|---|
| Quick Hands | 3 | Faster reload |
| Ricochet | 2 | A bullet bounces from blocks |
| Through Shot | 3 | A bullet goes through more bodies |
| Hellfire | 1 | A bullet sets its target on fire |
| Frostbite | 2 | A hit makes the target slow |
| Kickback | 2 | A shot pushes the player back. A shot at the ground is a jump. |
| Lucky Round | 3 | Sometimes a shot uses no ammunition |
| Ender Round | 1 | The player goes to the place of the hit. It has a cooldown of 20 seconds. |

- Ricochet and Through Shot are not possible together. Kickback and Ender Round are not possible together.
- Ender Round does not go through the protection of a different kingdom in peace, and it does not go through walls.
- Soldiers have no gun enchantments. This keeps battles equal to the numbers.

### 13.6 Gunsmith

- The gunsmith is a new citizen job. The gunsmith works at a gun table in a gunsmith shop or in an arsenal. The author builds the shop.
- In the shop, the gunsmith sells ammunition, parts, attachments and guns, repairs guns, and accepts orders. In the arsenal, gunsmiths make guns and ammunition for the army.
- A gunsmith can put one set of attachments on all guns of a squad. This costs goods.
- A gunsmith gets better with work, from level 1 to level 5. A higher level sells better attachments.
- A gunsmith of level 5 can make one **masterwork** in each Minecraft month of 30 days: a gun with a name, the mark of the gunsmith, and one more slot.

### 13.7 Gunpowder factory

**Author:** a gunpowder factory, similar to the refinery. It replaces the name "powder mill" in the plans. It is the same building and stays a key building of era 2.

First values:

| Level | Staff | Powder in one day | Cost |
|---|---|---|---|
| 1 | 2 | 24 | 150 crowns, 60 wood |
| 2 | 4 | 60 | 400 crowns, 150 wood, 20 metal |
| 3 | 6 | 140 | 900 crowns, 400 wood, 60 metal |

- 1 wood and 1 ore make 2 powder. The factory uses no energy.
- With too few staff, it makes less, as the refinery does.
- Powder goes to the warehouse. The arsenal and the gunsmith use it. 1 powder is 1 gunpowder item for the player.
- The gunpowder of creatures also works in all recipes.
- **Accepted:** if a fire or a blast destroys the factory, the stored powder explodes, with the block limits of the master plan (7.3).
- **Accepted:** agents make the gun models, and the author approves them. Houses and town halls keep their look in each era for now.

The full list of structures for the author is in [building list](../../building-list.md).

### 13.8 Position in the build order

- Step 2c: a musket for the player with cartridges, to test the feeling and the cost of bullets.
- Step 5c, after 5b: gun table, attachments, enchantments and gunsmith for era 2.
- Soldiers get guns in step 14. Later guns come with their era.

## 14. Not verified

- No test or game was run for this document.
- The numbers for a player in netherite are calculated from the Minecraft formulas.
- The code of Minecraft 26.2 for portals, vehicles with passengers and portal exits was not read. Step 13 does this first.
- All first values.
