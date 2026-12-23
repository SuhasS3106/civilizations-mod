# Military master plan: all eras

Status: Draft, waits for the author. Date: 2026-12-23. Branch: `plan/soldier-ai`.

This document plans the full military, from the first spearmen to jet aircraft. It has one goal above all others: later eras must add **data and content**, not a new structure. The behaviour of soldiers is in [soldier AI](2026-12-23-soldier-ai-design.md).

Labels:

- **Agreed**: the author decided it before. The source is given.
- **Author, 2026-12-23**: the author decided it now.
- **Proposed**: the agent proposes it. All numbers are proposed first values, unless a source is given. If a paragraph has no label, it is proposed.
- **Checked**: the agent read it in the code of the mod or of Minecraft 26.2.
- **Estimate**: not measured.

## 0. The plan in short

1. Five eras: Medieval, Gunpowder, Industrial, Machine, Modern.
2. One unit model for soldiers, vehicles, aircraft and ships. A unit type is a data file.
3. The simulation owns all forces and all fights. Bodies in the world only show and move them.
4. One combat rule gives the damage, near and far.
5. The biggest visible battle has 240 soldiers with bodies. The minimum is 200. The current citizen body is too heavy for this. Soldiers get a light body.
6. A performance test comes first. It selects between two kinds of body. The rest of the plan is the same for both.
7. The player can take the place of the driver, the pilot or the helmsman. The crew does the rest.
8. The order bar has nine slots in each era. Slots 1 to 5 always have the same meaning.
9. Coal and oil are calculated from the seed. Thus, old worlds also have them. A kingdom without oil can make fuel from coal, or trade.
10. The build order has 19 steps. Each step has a proof. The two largest technical risks are tested before all other work.

## 1. Eras

The author said that the plan progresses "through the eras". The author did not name the last era. **Our reading:** medieval to modern. The vision says "from medieval to industrial and after".

### 1.1 What each era gives

| | 1 Medieval | 2 Gunpowder | 3 Industrial | 4 Machine | 5 Modern |
|---|---|---|---|---|---|
| Foot units | Militia, spearmen, swordsmen, archers, scouts | Musketeers, pikemen, grenadiers | Riflemen, machine-gun crew, engineers | Assault infantry, anti-tank crew, paratroopers | Mechanised infantry, missile crew, special forces |
| Horse and vehicle | Cavalry, supply wagon | Dragoons | Armoured train, first truck | Tank, armoured car, truck, half-track | Battle tank, infantry carrier, mobile anti-air |
| Artillery | Ram, catapult | Cannon, mortar | Field gun, howitzer | Self-propelled gun, anti-air gun | Rocket artillery, guided missile |
| Air | None | None | Observation balloon | Scout, fighter, bomber, transport aircraft | Jet fighter, jet bomber, helicopter, drone |
| Sea | Cog (transport), galley | Sailing warship | Steam ironclad, gunboat, transport steamer | Destroyer, cruiser, submarine, landing ship, carrier | Missile destroyer, jet carrier, modern submarine |
| New buildings | Army camp, field camp, stable, siege workshop, dock | Powder mill, arsenal, star fort parts | Steelworks, vehicle works, shipyard, rail depot | Fuel works, airfield, aircraft works, power station, radio mast, bunker | Missile site, radar station, jet runway |
| New resources | Food, wood, ore, metal exist | Powder | Coal, steel | Oil, fuel, electricity | Electronics |
| Command tool | War horn | War horn and signal flags | Field telephone | Radio | Radio with data link |
| Command range on the field | 96 blocks | 128 blocks | 256 blocks, or along a wire | The full battle area | All own forces |
| Messenger delay far away | None. Orders work at once in all eras. | None | None | None | None |
| Defence | Wall, gate, tower | Thick low wall, cannon post | Trench, barbed wire, armoured train line | Bunker, anti-air gun, minefield, coast battery | Radar and missiles |
| Roads | Paved paths | Paved paths | Paved roads (agreed, vision) | Paved roads | Fast roads |

Rules for this table:

- Older units stay useful. Militia, guards and scouts exist in each era with new weapons.
- An old unit can **upgrade** to the next type of its family, for example archer, musketeer, rifleman. It keeps its people, its name and its experience.
- Atomic, chemical and biological weapons are not in this plan. **Proposed:** never.
- Trains exist now, in the medieval era. See conflict 9 in section 11.4.
- "Agreed" units are only those of era 1 and the words "tanks" and "aircraft". All other units are proposed.

### 1.2 How a kingdom moves to the next era

**Agreed (vision):** the era changes when the average building level gets to a target, and special key buildings exist.

**Proposed values:**

| Step | Average building level | Key buildings | Goods for the change |
|---|---|---|---|
| To Gunpowder | 2.0 | Army camp level 2, refinery level 2, powder mill | Metal, crowns |
| To Industrial | 2.8 | Arsenal, train station, coal mine, steelworks | Steel, coal, crowns |
| To Machine | 3.5 | Vehicle works, power station, fuel source (oil field, coal fuel works or a trade contract) | Steel, fuel, crowns |
| To Modern | 4.2 | Aircraft works or shipyard, radio mast, power station level 3 | Steel, electronics, crowns |

- A key building of the next era can be built one era early. This is how the kingdom prepares. Thus, no condition is impossible.
- When all conditions are true, the ruler starts the change. It takes 3 days. Citizens do the work in the key buildings. If they stop, the change stops. It is thus labour, not only a timer (agreed pillar of the vision).
- The era belongs to the kingdom. It never goes down. If a kingdom loses key buildings, its units and factories stop, but its era stays.
- A captured settlement gets the era of its new ruler. Its buildings stay as they are.
- An alliance or a trade contract can sell weapons to a kingdom of an earlier era. That kingdom can use them and repair small damage. It cannot make them.
- NPC kingdoms use the same conditions. **Checked:** the issue list says that NPC towns are empty after 365 days (`kingdomSurvivesAYear`). NPC kingdoms will not get to a new era until this economy is repaired. This is step 8 of the build order.

### 1.3 Where the era is stored

**Checked:** `Kingdom.era` is a string and is saved. The user interface uses the fixed text "medieval" in four places. Only `themes/medieval.json` exists.

**Proposed:** an era is a data file with id, order, conditions, theme, road style and command tool. Code never compares era names. It compares the order number. The list of eras can thus grow.

## 2. One unit model

### 2.1 Structure of a force

```
Kingdom
 └─ Army (a name, a commander, a supply base, map orders)
     ├─ Land group ─┐
     ├─ Air group  ─┼─ Squad (one unit type, one order, one morale)
     └─ Sea group  ─┘     └─ Member: one soldier, or one craft with its crew
```

- **Craft** is the one word in this document for a gun, vehicle, aircraft or ship.
- A squad of soldiers has 5 to 12 members. A squad of vehicles or aircraft has 1 to 5 members. A large ship is a squad of one.
- A **soldier** is a citizen (agreed). A soldier record contains the citizen id, health, position, experience and state.
- A **craft** record contains an id, a name, the type id, position, direction, speed, health of its parts, fuel, ammunition, crew list and home base.
- The crew members are soldiers. When a craft is destroyed, each crew member has a chance to get out.
- A craft without a crew does not move. It can be captured.
- An army with no soldiers in a domain does not show that group.
- A garrison is an army that belongs to one settlement. The guards are its first squad.

### 2.2 A unit type is a data file

`data/civilizations/civ_unit/<id>.json`. This follows the building definitions, which are data files now (checked).

| Field | Content |
|---|---|
| `id`, `family`, `era` | The next type in the same family is the upgrade |
| `domain` | `land`, `air`, `sea` |
| `movement` | A movement profile: foot, horse, wheel, track, rail, hull, submarine, wing, rotor. With speed, turn radius, slope, water depth, minimum speed. |
| `crew` | Seats: driver, gunner, loader, observer, passenger. The minimum crew. |
| `parts` | Health and armour of body, engine, weapon. A soldier has one part. |
| `weapons` | A list of weapon ids. A weapon is its own data file. |
| `supply` | Food, ammunition, fuel for each day and for each distance |
| `cost`, `build_time`, `made_in` | Goods, labour, building type |
| `order_set` | The nine orders of the order bar, and the map missions |
| `ai` | A behaviour id with parameters |
| `body` | Body kind, model id, size, collision boxes, sounds |
| `icon`, `counts_as` | Sign on the map, and the cost in the body limit |

Four small registries contain the code: **movement**, **order**, **behaviour**, **body kind**. Each has a string id.

- A new unit of a known kind needs only data, a model and texts.
- A new kind of movement needs one new class in one registry. It does not change orders, saves or screens.
- An addition is correct only if the test in 2.7 passes.

### 2.3 Orders

An order is data:

| Field | Values |
|---|---|
| `type` | String id: `move`, `hold`, `attack`, `retreat`, `follow`, `patrol`, `escort`, `besiege`, `cut_road`, `strike`, `intercept`, `support`, `scout`, `transport`, `land`, `bombard`, `blockade` |
| `target` | One of: place, area, squad, craft, settlement, structure, route, player |
| `formation` | String id, or none |
| `limits` | Retreat limit, minimum fuel, fire permission |
| `giver`, `time` | Who and when |

- A squad reports one state: moving, in position, fighting, retreating, done, or cannot do it, with a reason.
- A type accepts only the orders in its order set. The server checks this. It refuses other orders with a reason.
- An unknown order id in a save becomes `hold`, and the player gets a message. It does not break the save.

### 2.4 Weapons, damage and armour

One rule for all eras:

1. A weapon has range, fire interval, hit chance by distance, damage, penetration, blast radius and damage type.
2. A target has armour from 0 (cloth) to 10 (battle tank), for front, side and top.
3. If penetration is lower than armour, the damage is zero or small. Thus, a musket cannot destroy a tank, but a tank without support can be stopped by an anti-tank crew.
4. Cover decreases the hit chance: wall, trench, forest, building.
5. **Suppression:** fire near a squad decreases its speed and accuracy. From era 3 this is the main effect of machine guns.
6. The damage goes to a part. A broken engine stops the craft. A broken weapon stops its fire. A broken body destroys it.

This rule is a plain Java function in `sim/`. It is used in near fights and in far fights. Section 7.1 of this document gives the reason.

- Damage between soldiers comes only from this rule. The body shows the swing, the arrow or the shot.
- Damage from a player to a soldier, and from a soldier to a player, goes through Minecraft damage. A table converts it.
- Close combat keeps the protection of 10 ticks after a hit, near and far. Without this, the claims in the soldier design are not correct. Shots and blasts do not have this protection.

### 2.5 Morale, supply, ammunition and fuel

**Agreed:** food, water and ammunition. An army carries supply for one day. Without supply it becomes slow, loses morale, then soldiers desert or die. An army breaks before all its soldiers die.

**Proposed for all eras:**

- Morale is one number for each squad. Crews of a craft have it also: a crew with no morale leaves the fight.
- There are two ammunition goods: **light ammunition** (arrows, cartridges) and **heavy ammunition** (stones, shells, bombs, missiles). A weapon tells how much one shot uses. More goods do not make better decisions for a player.
- **Fuel** is used for each block of travel. A craft with 25 percent fuel tells the player. An aircraft returns to its base in time.
- A ship and an aircraft get supply at their base. A land craft gets supply from the depot, as soldiers do.

### 2.6 Repair and experience

- A field repair by the crew brings a broken part back to 30 percent. It takes time and metal or steel.
- A full repair needs the building that made the craft, or an army camp of the necessary level.
- A destroyed craft leaves a wreck for one day. The owner of the ground can take 30 percent of its steel from it.
- Soldiers heal in a camp or a hospital.
- Experience is one number for each soldier and each squad. It gives a small effect: maximum 15 percent. Numbers and supply stay more important.

### 2.7 Proof that the model is data-driven

The first code step contains a test pack with units that the game does not use: a "test tank", a "test aircraft", a "test ship", and one unit with an unknown behaviour. The test must show:

- they load, get orders, fight in a far battle, save and load again;
- the order bar and the army list show them, with no change in the code;
- a save that contains a type which no longer exists loads. The squad becomes inactive, and the citizens return to their settlement.

This test runs in each check, from step 3 to the end of the project.

## 3. Player control

**Author, 2026-12-23:** the player can command, and can also personally fly planes, drive tanks and steer ships. All other vehicles follow orders.

### 3.1 Boarding

1. The player goes near a craft of its own kingdom, or of an ally that permits it, and uses it with the right mouse button.
2. The player gets the first free seat in this order: driver, gunner, passenger. If the driver seat has a crew member, that soldier moves to a free seat. If no seat is free, that soldier gets out.
3. The number keys change the seat, as long as the player is in the craft.
4. Sneak leaves the craft. In a moving aircraft or ship, the player must hold the key for one second.
5. More than one player can be in the crew.

### 3.2 Controls

| | Land vehicle | Aircraft | Ship |
|---|---|---|---|
| W and S | Forward, back | More, less power | Engine step: back, stop, slow, half, full |
| A and D | Turn | Roll and turn | Rudder |
| Mouse | Turret and gun | Nose direction | Gun direction |
| Left mouse button | Fire | Fire guns | Fire the selected guns |
| Right mouse button | Zoom | Drop a bomb or fire a missile | Zoom |
| Mouse wheel | Next weapon | Next weapon | Next gun group |
| Jump | Brake | Air brake, wheel brake | Drop or lift the anchor |
| Command tool key | Order bar | Order bar | Order bar |

- The aircraft uses "the nose follows the mouse". The mod limits the turn rate and prevents an accidental spin. A player with no practice must be able to take off and land.
- **Landing help:** if the aircraft is in the landing box with a safe speed and angle, the mod guides it to the runway. The same help is used on a carrier.
- First person and third person views are both possible. The gun sight is the same in both.

### 3.3 Who does the other work

- A soldier fills each other seat. If the player drives, a soldier fires. If the player fires, a soldier drives where the squad order says.
- If a craft has only a driver seat, the player controls also the weapon.

### 3.4 What the group does while the player is inside

- All squads keep their last order.
- The order bar works also inside a craft. The player can use it as with the horn. It replaces the weapon keys while it is open.
- If the player is in a craft of a squad, that squad uses the order "follow" with the player as its first member. It makes its formation around the player. The player can give it a different order.
- The army loses nothing when the player fights. It also does not become smarter only because the player is there. A player gives the agreed morale bonus of a leader.

### 3.5 When something goes wrong

| Case | Result |
|---|---|
| The craft is destroyed on land or at sea | The player gets out with damage. The crew has its own chance. |
| The aircraft is destroyed | The player falls and has a parachute, from era 4. |
| The player leaves a flying aircraft | The second crew member flies back to the base. If there is none, the aircraft crashes. |
| The player dies | The agreed rule: the player wakes at the capital, the army loses morale and continues. |
| The player disconnects | The crew takes control and returns to the squad. The player is put on safe ground, or at the base for an aircraft or ship. |
| An enemy boards an empty craft | The enemy captures it after 10 seconds. |

### 3.6 Technical base

**Checked in Minecraft 26.2:**

- The game has a packet for a vehicle that a player controls (`handleMoveVehicle`). The client moves the vehicle, and the server checks the result.
- The server refuses a movement that is more than 10 blocks above the expected movement. It does not do this check for the owner of a single-player world. Thus, the mod needs its own check for speed and turn rate.
- A boat, a horse and a minecart are examples, but a craft of the mod needs its own movement.

**Proposed:** the player client calculates the movement of its own craft, for a direct feeling. The server checks it with the movement profile and has the last word. For all other craft, the server or the simulation calculates the movement.

The invisible anchor for train riders (ADR 0034) is a good model for a player who stands or walks on a large ship. A player stands on a moving deck through this anchor, not through block physics.

## 4. Decisions of the AI

### 4.1 Four levels

| Level | Decides | How often | Where it runs |
|---|---|---|---|
| Ruler (NPC king) | War, peace, production, era | Each day | `KingAi` (exists for tax and flag) |
| Commander of an army | Plan, targets, which group does what | Each 5 seconds near, each 60 seconds far | New, plain Java |
| Squad | Order, formation, claims, morale, path | Each 10 ticks, not all in the same tick | New, plain Java |
| Member | Its own place, target, weapon and small problems | Each 10 to 20 ticks | New, plain Java |

- A player can take the place of the ruler, the commander, the squad leader or one crew member. The other levels continue.
- A level never does the work of a different level. The squad does not select the steps of a soldier. A soldier does not change the order.

### 4.2 Land

- Foot soldiers: see the soldier AI document.
- **From era 2:** firearms make close groups dangerous. The formation "loose" and the use of cover become the normal state.
- **From era 3:** a squad under fire goes to cover first. Cover points come from a small search around the squad: low walls, trenches, corners, forest. One search is for the squad.
- **Cavalry** goes around the side, attacks archers and guns, and does not charge at spears.
- **Artillery** stays behind, needs a free line or an observer, and never moves without protection.
- **Tanks** stay with foot soldiers in towns. In the open they go first. A tank shows its front to the danger. It does not enter a street that is more narrow than its width plus one block on each side.
- **Vehicles need their own path search.** A vehicle of 3 by 5 blocks cannot use the path of a walking creature. **Proposed:** one coarse search on a grid of 4 blocks for each squad, with the width, the slope and the soft ground of the movement profile. The result is a path for the squad. The vehicle then steers on it.
- Vehicles do not break blocks when they drive, except leaves, crops, tall plants and snow layers. A tank also breaks fences.

### 4.3 Air

Aircraft do not use a path search. The air is empty. They fly from point to point with a minimum turn radius and a minimum height above the ground.

| Mission | What the aircraft do |
|---|---|
| Scout | Fly over an area. All enemies there become visible on the map. |
| Patrol | Stay above an area and attack enemy aircraft |
| Intercept | Wait on the runway. Take off when an enemy aircraft comes in range. |
| Escort | Stay near bombers or transports |
| Strike | Attack one structure, bridge, station, ship or factory |
| Support | Wait near a battle. Attack the targets that squads ask for. |
| Transport | Carry goods, soldiers or paratroopers |

- The behaviour in the air is a small set of manoeuvres: approach, attack run, turn away, climb, dive, return. The choice comes from height, speed, position and ammunition.
- An aircraft that has low fuel, no ammunition or a large damage goes home. It does not ask.
- Aircraft avoid known anti-air areas, if the mission permits.
- The player gives an aircraft a mission on the map, not a direction to steer. **Proposal of the coordinator, not approved.**

### 4.4 Sea

- Ships use a route on a coarse grid of the sea, with the depth that the ship needs. The railway planner is a model: it uses a grid of 16 blocks and does not load chunks (checked).
- A ship keeps its distance: each type has a best range. It shows its side when its guns are at the side.
- Smaller ships protect larger ships and transports. Destroyers look for submarines.
- A submarine is invisible on the map, except near a destroyer, a coast station or after its attack.
- Ships stop outside the range of a coast battery, except when the order says attack.
- A landing needs a **landing beach**: a place where water of sufficient depth is near flat land. The planner finds these places from the seed and from loaded chunks.

### 4.5 Combined operations

A squad that cannot reach its target or is suppressed sends a **request**: "help at this place, against this kind of target". The commander gives the request to the nearest free squad that can answer. This is one list for all domains:

- a gun answers with fire;
- an aircraft with a support mission answers with an attack;
- a ship near the coast answers with bombardment;
- an engineer answers with a bridge or a hole in a wall.

The commander uses **battle plans**. A plan is data: a list of phases with conditions. Examples: "bombard, then attack", "hold the front, go around the side", "win the air, then strike the bridge, then march", "scout beach, bombard, land, make a camp". The commander gives each plan a score from its known information and selects the best. If the best score is too low, it holds or retreats.

A player can use the same plans: the map can show "suggested plan". This is optional and comes last.

Information is honest: the commander knows only what its side can see (agreed information rule). It does not cheat. The difficulty setting changes the skill, not the information.

### 4.6 Battles far from any player

- All fights use one battle record and one combat rule. Far fights use a simple position on lines instead of paths.
- A far battle has **zones**: front, support, rear, air, sea. A squad is in one zone. Weapons can hit specified zones from specified zones. This is the same for all eras. Thus, a tank or an aircraft adds data to the zones and does not add a new algorithm.
- An air mission far away has a start time, an arrival time and a return time. Its result uses the same combat rule.
- Goals for cost: 240 soldiers and 20 craft take less than 0.2 ms for each step of 20 ticks. A jump of one day has 1,200 steps, thus a maximum of 240 ms for a battle that does not end. A battle usually ends or pauses earlier. If a jump contains more than 200 ms of battle work, the rest continues in the next ticks. **Estimate.** The test in step 4 measures it.
- The mod never loads a chunk for a far battle (existing rule for far work).

## 5. Aircraft and ships in Minecraft

### 5.1 Limits that the agent checked

| Limit | Value | Effect |
|---|---|---|
| World height of the overworld | -64 to 319 for blocks | Mountains can be high. Aircraft need a minimum height above the ground. |
| View distance | Maximum 32 chunks | A player sees a maximum of 512 blocks of loaded land |
| Simulation distance of a server | 10 chunks as default (160 blocks) | Entities move only there |
| Entities outside entity-ticking chunks | Do not tick | A craft that leaves this area must become a number |
| Visible range of an entity | The smaller of its tracking range and the view distance | Large craft need a large tracking range |
| Send interval of an entity | Each 3 ticks as default | Fast craft need an interval of 1 and interpolation, as trains |
| Train speed now | 0.8 blocks for each tick (16 blocks each second) | The fastest thing in the mod today |
| Mean width of a territory | Approximately 1,420 blocks (worldgen measurement) | The scale for the range of craft |

### 5.2 Speed and range

| Craft | Speed (blocks/tick) | Time for 1,420 blocks |
|---|---|---|
| Soldier on foot | 0.12 to 0.2 | 6 to 10 minutes |
| Cavalry | 0.35 | 3.4 minutes |
| Tank | 0.25 to 0.4 | 3 to 5 minutes |
| Truck on a road | 0.6 | 2 minutes |
| Ship | 0.25 to 0.6 | 2 to 5 minutes |
| Propeller aircraft | 1.2 to 1.8 | 40 to 60 seconds |
| Jet aircraft | 2.2 to 2.8 | 25 to 32 seconds |

- An aircraft at 1.5 blocks/tick moves one chunk each 11 ticks. A jet at 2.5 needs 6.4 ticks for one chunk. A view distance of 12 chunks is then full of new land each 77 to 128 ticks.
- It is not known if the server can make new land at this speed. **This is the second large technical risk.** Step 2 measures it.
- **Rule for the player aircraft:** the mod looks at the land in front. If the next 4 chunks are not ready, the maximum speed goes down smoothly to the minimum flight speed. If land is still missing, the aircraft turns in a circle automatically and shows "waiting for the world". It never flies into empty space, and it never stops in the air. The train has a similar safety stop (checked, railways design).
- If the measurement is bad, the jet speed becomes the highest speed that passes. The design does not change, only a number in a data file.

### 5.3 When a craft becomes a number

- Each craft has a record with a position and a speed. A body shows it where entities tick. It is not saved with the chunk. This is the pattern of the trains (ADR 0033).
- An AI aircraft that leaves the area of the players continues as a number at once, with the same speed and direction.
- An aircraft that comes from far away gets its body at the edge of the ticking area. It is then high and distant.
- The ground height for a far aircraft comes from the terrain sampler, which does not load chunks (ADR 0050).
- **Air limit:** the highest flight is at height 400. Clouds and mountains are below it. Entities can be above the block limit.

### 5.4 Airfields

| | Era 3 balloon site | Era 4 airfield | Era 5 jet airfield |
|---|---|---|---|
| Runway (length by width) | None | 80 by 9 blocks | 128 by 11 blocks |
| Full place | 24 by 24 | Approximately 96 by 48 | Approximately 144 by 64 |
| Aircraft places | 1 balloon | 6 | 8 |

- The author builds all structures. These are only first dimensions. A template must stay easy to replace.
- An aircraft needs a length of `v² / (2a)` for take-off. With 0.9 blocks/tick and 0.008 blocks/tick², this is 51 blocks. A jet with 1.3 and 0.009 needs 94 blocks. Both fit.
- An airfield needs flat ground. It is thus often outside the settlement, as a site with a road, similar to a resource camp.
- The capital does not need to have space for it. The factions design permits a settlement only within 112 blocks. A larger area for airfields needs a new placement rule. This is a part of step 14.
- Each aircraft has one parking place. The control of the runway permits one aircraft at a time, as a track section permits one train.
- A damaged runway stops flights until citizens repair it. This makes it a good target.

### 5.5 Ships, water depth and docks

| Ship | Size (length by width) | Water depth |
|---|---|---|
| Cog, gunboat | 14 by 5 | 2 blocks |
| Sailing warship, destroyer | 28 by 7 | 3 blocks |
| Cruiser, landing ship | 40 by 9 | 4 blocks |
| Carrier | 64 by 17 | 5 blocks |
| Submarine | 24 by 5 | 8 blocks to go under water |

- The scale is smaller than real ships. If not, no harbour could hold them.
- A Minecraft collision box cannot turn. A long ship thus needs a line of small boxes along its middle, as the parts of the ender dragon (the part class was checked, the use for ships is not tested). Step 2 tests it.
- Most rivers are too narrow or too shallow. Only small ships use them, where the depth is sufficient.
- The depth of the sea on a route comes from the terrain sampler. The real blocks are checked when they are loaded. If a player builds a wall in the sea, the ship reports "blocked" and looks for a new route.
- **Dock:** at a coast, with the depth of the largest ship that it can hold. First dimensions: 32 by 24 blocks, half on the land. A shipyard is a dock with a building place of 70 by 20 blocks.
- **A kingdom without a coast** has no sea group. It can use the dock of an ally. No era condition needs a dock.

### 5.6 Carriers

- A carrier is a ship with 6 aircraft places. The aircraft on the deck are parts of the ship record, not free entities.
- For take-off, the ship gives the aircraft its own speed plus a push (catapult). For landing, the landing help puts the aircraft into a place when it is in the landing box.
- Thus, no aircraft physically stands on a moving entity. This removes the largest technical problem of carriers.
- A player can walk on the deck through the anchor (3.6).

## 6. Economy

### 6.1 Soldiers

**Agreed:** soldiers are citizens. A recruit leaves the job. The dead do not return. The army camp equips them from stored metal and wood. There are no barracks.

**Checked:** a kingdom in the measured worlds had 200 to 320 citizens as an average (6,447 citizens in 20 to 32 kingdoms).

**How can a battle have 200 soldiers?** 40 to 60 soldiers for approximately 250 citizens are 16 to 24 percent. Two such kingdoms have only 80 to 120 soldiers together. **Proposed:**

- Keep the agreed rate of approximately 20 percent in era 1. The highest rate is 25 percent from era 3. More soldiers make the economy fail.
- A kingdom of 500 citizens then has 100 to 125 soldiers. Two such kingdoms, or kingdoms with allies, have 200 or more.
- Thus, the 200-soldier battle is the big war of large kingdoms and alliances. A first war is smaller. This is the size that the system must support, not the size of each fight.
- The mod does not show soldiers who do not exist.

### 6.2 Payment

- **Checked:** only villages have a treasury. A kingdom has none.
- **Proposed:** a kingdom gets a **war chest**. It is a number in the kingdom record. The ruler sets a part of the taxes for it. Pay, craft and war penalties use it.
- Pay: 1 crown for each soldier each day (stand-in value of the UI concept). Crew of a craft: 2 crowns.
- Without pay for 2 days, morale goes down. After 5 days, soldiers go home. They are not dead.

### 6.3 Goods

| Good | Source | Use | From era |
|---|---|---|---|
| Food, wood, ore, metal | Exist now | All | 1 |
| Fabric (agreed as a good, use not decided) | Sheep, cotton | Tents, light armour, parachutes, balloons | 1 |
| Light ammunition, heavy ammunition | Army camp, arsenal | Weapons | 1 |
| Powder | Powder mill: charcoal, sulphur and saltpetre as one step from wood and ore | Ammunition from era 2 | 2 |
| Coal | Coal land, small quantity from each ore camp | Steel, trains, ships, power | 3 |
| Steel | Steelworks: metal and coal | Craft, guns, rails | 3 |
| Oil, fuel | Oil land, fuel works | Craft with an engine | 4 |
| Electronics | Aircraft works or its own building: metal, energy | Radar, missiles | 5 |

- **Checked:** goods are string ids. New goods fit in the stockpile without a new save format.
- **Checked:** `Energy` is a number in each village, but its sources are a fixed list in the code (wood, lava bucket). Step 8 changes the list to data: coal, water, electricity.
- **Name problem:** the building `refinery` makes metal from ore now. The building for oil must have a different name. This plan uses "fuel works".

### 6.4 Factories

- A factory uses goods, energy and labour. Workers are citizens. There is a queue for each factory.
- A craft is not ready when a timer ends. It is ready when the workers have done the necessary work (agreed pillar: labour, not timers).
- First values: field gun 1 day, tank 2 days, fighter 2 days, destroyer 4 days, carrier 10 days, with a full staff.
- The number of craft is limited by crew, upkeep and parking places. **Proposed** size for a kingdom of 500 citizens in era 4: 8 tanks, 6 aircraft, 4 ships.
- The factory shows the unfinished craft inside. Players and citizens can see the progress.

### 6.5 Upkeep and fuel

- Each craft costs crowns and spare metal or steel each day, also in peace.
- Without upkeep it does not disappear. Its condition goes down, and it moves slower and fails more frequently.
- A craft in peace can be put into **reserve**: 20 percent of the upkeep, no crew. It needs one day to be ready again.

### 6.6 Coal and oil lands

**Checked:** a resource land is calculated from the seed and the biome. Its key contains a tile and an index in that tile. The list of resources is WOOD, RICH_WOOD and ORE. If coal or oil became a part of this same calculation, the indexes would move. Then saved claims could point to a different land.

**Proposed:** coal and oil are a separate, second layer of **deposits**, with their own key form `d:<tile>:<index>`.

- A deposit is calculated from the seed. No chunk is loaded. The existing resource lands do not change.
- Coal deposits are frequent, near rocky land. Oil deposits are rare: desert, swamp, plains and shallow sea.
- A deposit does not need special blocks in the ground. The mine or the oil well shows it. New chunks can have a decoration, for example a black pool. Old chunks do not have it.
- Thus, **a world from an older version also has coal and oil**, if its save can load. This is better than the earlier note. See conflict 7.
- The map shows a deposit only from the era in which it is useful.
- The author can still decide on oil fields as real blocks later. This adds decoration only.

### 6.7 A kingdom without oil

Each world must be playable. There are four ways to get fuel:

1. Claim an oil deposit. A calculation rule gives at least one deposit in each square of 6 by 6 settlement cells.
2. Buy oil or fuel from a different kingdom.
3. Make fuel from coal in the fuel works. It uses 3 coal for 1 fuel and much energy. It is expensive, but always possible.
4. Take oil in a war. This gives a good reason for a war.

If a data pack or a map has no deposits at all, way 3 is sufficient. No unit and no era needs oil directly. They need **fuel**.

## 7. War

### 7.1 Why one combat rule

**Agreed:** near and far battles must give similar results. The author calls this the main difficulty (war engine decisions). The slice design says that bodies must never change a result.

If near fights use Minecraft hits and far fights use a table, each new weapon needs a new comparison. With tanks, aircraft and ships, this work never ends. Thus, the same function decides each hit in both cases. The only differences near a player are:

- positions and lines of fire come from the real world;
- players, monsters and blocks can take part.

These two differences are honest: a good place or a brave player can change a fight. The movement of a body can still change the time and the place of a hit. Thus, the comparison test stays (soldier AI, 14.4).

### 7.2 Start of a war

- **Agreed:** an attack in peace starts a war. An NPC king declares war when the relation is bad and victory is probable. There is no NPC attack in the first 10 days of a player king. Allies defend.
- **Proposed:** a war is a record with sides, reason, start time, war score and occupied settlements. Soldiers read only this record.
- **Checked:** the code calls a relation of -30 or lower "war" automatically. This must become "hostile". See conflict 5.
- A kingdom sees that an NPC enemy collects troops, if a scout or an aircraft sees it. A surprise attack is thus possible, but not invisible to a careful player.

### 7.3 Siege

**Agreed:** siege weapons break walls and gates. Damaged buildings stop until they are repaired. Ordinary soldiers do not destroy blocks. Tanks and bombs use the same damage system.

**Proposed:**

- A **structure** has health for each section: wall section, gate, building, bridge, rail piece, runway, bunker. Health and damage stage are in the simulation.
- There are four stages: whole, damaged, broken, ruin. Each stage has a rule for which blocks are missing. Blocks change when the chunk is loaded. A far siege thus has a visible result later. Citizens repair in the normal way.
- **Blocks of a player and natural blocks near a target:** heavy weapons make small holes, limited by a strength class of the block. The server has a setting for it: off, only in a war (default), always. Containers and beds are never destroyed.
- The mod writes no template for ruins. The stage is calculated from the existing template: high and thin blocks fall first.
- **A gate must be able to close.** Now it is an open passage of 5 blocks (checked in the documents). The author must make a closed state of the gate.
- **Siege from hunger:** the city uses its food and ammunition. The ring is closed when each road, rail and dock is cut. An air transport or a ship can bring supply if it gets through. **Proposed length:** 4 to 10 days until surrender, from the stored food.
- Era 2 cannons break medieval walls quickly. From era 3, defence uses trenches and bunkers and not walls.

### 7.4 Occupation

**Agreed:** the attacker must defeat the defenders and hold the town hall for one full day. One settlement at a time. A captured settlement has a low approval and can rebel. Settlements that gave their flag can be attacked at any time.

**Proposed:**

- The clock runs only when an attacker is present on the ground. Aircraft and ships cannot hold a settlement.
- An occupied settlement needs a garrison: 1 soldier for each 15 citizens. Without it, the risk of a rebellion increases.
- Factories in it work at 25 percent for 5 days, then the value increases with approval.
- The owner can make craft of the enemy type there only if the owner has the same era.
- Bombs on a settlement decrease its approval of the attacker, also after the conquest. This makes total destruction a bad plan.

### 7.5 Peace

**Agreed:** a war ends with peace or total conquest. The war score limits the demands. No player becomes a subject. A player who loses everything becomes an exile.

**Proposed demands:** settlement, crowns, goods each day for a time, free prisoners, give back an area, limit of craft for 30 days. A peace has a minimum time of 20 days. An early attack breaks trust with all kingdoms.

**Prisoners:** a broken squad with no way out can surrender. Prisoners do not work. They return at peace. This decreases the number of dead citizens.

### 7.6 NPC kingdoms and different eras

- NPC kingdoms use the same combat rule, supply and production.
- NPC kings value a target by gain, distance, enemy strength, own supply and allies.
- A kingdom with a later era usually wins on open ground. The plan does not hide this. But:
  - craft need fuel and heavy ammunition. A long march without a depot stops them;
  - a craft cannot hold a town hall;
  - an earlier era can use ambush, forest, night and bridges. An explosive charge of era 2 can stop a tank;
  - neighbours fear a kingdom that grows quickly. They make alliances against it. The difficulty setting changes the strength of this;
  - an NPC king of an earlier era avoids open battle, asks for allies or peace, and buys weapons.
- In far battles, the armour rule gives the correct result without a special case for eras.
- **Proposed limit:** the first NPC kingdom can enter an era only after the date of a pace table in the settings. This prevents tanks on day 60 in a world where the player is in era 1. The default pace is: era 2 at day 100, era 3 at day 250, era 4 at day 450, era 5 at day 700. A player has no such limit.

## 8. Multiplayer, saves, versions and performance

### 8.1 Multiplayer

- All orders are server commands with a player, a kingdom and a role. This is true from the first step, also in single-player.
- **Roles:** ruler, general (all armies), captain (one army), member (own craft and follow). The ruler gives roles.
- **Vision:** in multiplayer a faction decides by vote. **Proposed:** the vote is for war, peace and the choice of the ruler. Orders in a battle come from the role. A vote for each order is not possible in a fight.
- If two players give orders to one squad, the higher role wins. With the same role, the newest order wins. The screen shows who gave it.
- **A player who is offline** (open in the war engine decisions): the commander AI defends. **Proposed:** the clock at the town hall stops if no player of a human kingdom is online. The enemy can besiege it and can win the battle, but it cannot take the last settlement. NPC kings do not declare war on an offline kingdom.
- Friendly fire between players of one kingdom is a server setting. Default: off for soldiers, on for explosions of craft.

### 8.2 Saves and versions

**Checked:**

- The save codec is strict. One bad value stops the load.
- The save has a version number, now 2. An older version is refused with "Make a new world". There is no migration.
- A record codec has a maximum of 16 fields, and `Citizen` uses all 16.

**Proposed:**

- One new optional top-level field `military`, with its own version number and its own codec. It contains armies, squads, craft, battles, wars and structure damage. A save without it loads with an empty military.
- From the first military version, each change of this field has a migration and a saved example file. A test loads all old examples.
- Unit, weapon and order ids are strings. An unknown id does not stop the load (2.3, 2.7). This is a planned exception to the strict rule and needs an ADR.
- Numbers in data files are not copied into the save. A balance change thus works in old saves. Health is stored as a part of the maximum.
- **Size, estimate:** 32 kingdoms with 60 soldiers and 10 craft are 1,920 soldiers and 320 craft. With 200 bytes for each, this is less than 0.5 MB before compression.

### 8.3 The requirement: 200 or more visible soldiers

**Author, 2026-12-23:** the biggest battles have 200 or more soldiers from both sides, visible at the same time. This is a hard requirement.

**Design target:** 240 soldiers with bodies in one battle, plus 80 other citizens, plus 12 craft. The value 240 gives a margin of 20 percent.

#### Is it possible with one full citizen entity for each soldier?

**The agent does not think so.** It is not measured. The reasons (checked in the code):

1. A citizen is a Minecraft villager with approximately 20 more goals. The game runs this list for each citizen in each second tick.
2. Each citizen has its own path search with a maximum of 768 nodes. 240 searches at the start of a charge are 184,320 nodes.
3. Each living entity looks for other entities that it touches, in each tick. In a close group, each soldier touches many others. This work grows faster than the number of soldiers. A group of more than 24 in one place also causes crush damage.
4. The normal entity renderer draws each villager alone, with all its layers.

The mod tick has a limit of 10 ms, and entity work is not in that number. Thus, the current measurement does not show a problem that would come here.

#### The design that gets there

**One light body for each soldier near the player, and the thinking in the squad.**

| Part | Rule |
|---|---|
| `SoldierBody` | A new entity type. It is not a villager and has no goals, no brain and no path navigation of its own. It has health, equipment, a name and a hit box, so players can fight it normally. |
| Thinking | Plain Java in `sim/`. Squads in turns, each 10 ticks. |
| Path | One search for each squad. 24 squads with one search each 40 ticks are 0.6 searches in each tick. |
| Movement in a formation | The soldier goes to its place in the formation. The ground height comes from the block below. No search. |
| Single search | Only for a soldier that is cut off. Maximum 8 searches in one tick for the full server. |
| Pushing | No entity pushing between soldiers. The squad gives different places to its soldiers. A simple rule keeps 0.6 blocks between them. |
| Hits | The combat rule. Arrows and shots of soldiers are effects on the client, with a calculated line of fire. They are not entities. |
| Line of fire | One check for each shot, and not in each tick |

**Levels of detail.** The level changes the look and the exact movement. It never changes health, hit chance, order or morale.

| Level | Where | Body | Decision of a member | Movement |
|---|---|---|---|---|
| 1 Full | Less than 32 blocks from a player | Light body, all animations and equipment | Each 10 ticks | Real collision |
| 2 Group | 32 to 96 blocks | Light body, simple animation | Each 20 ticks | On the squad path, with ground height |
| 3 Distant | More than 96 blocks, in the ticking area | Light body, one simple model, drawn in groups | Each 40 ticks, from the squad | On the squad path, updates each 2 to 5 ticks |
| 4 Number | Outside the ticking area, or the reserve | None | Far battle | Zones |

**Drawing.** Near soldiers use the normal way. Distant soldiers use one shared simple mesh with a few positions. The mod already makes its own meshes for ghosts and rails. Name and health signs are for squads, not for single soldiers.

**Body limit.** A battle has its own limit of 240. It does not use the 80 bodies for each player. If a battle has more soldiers, the others are in the reserve and walk in when soldiers fall. The front limit is a rule of the battle, near and far. If two large battles occur at the same time, a limit for the full server (first value 320) divides the bodies. Each server can change these values.

#### If the light body is not sufficient

**Plan B: one entity for each squad.** The squad entity draws its 5 to 12 soldiers and has a hit box for each. The number of entities is then approximately 24 and not 240. The records, the orders, the AI, the saves and the screens do not change, because they do not know the body. Only the body class changes. It is more difficult to make single soldiers look natural and to let players hit them. Thus, it is plan B.

If plan B is also not sufficient, the author must decide on: a smaller number, a stronger minimum computer, or a simpler look. The agent does not expect this.

### 8.4 Budgets

The server has 50 ms for one tick. The total tick has a p95 of 11.4 ms now (measured, `docs/testing.md`).

| Budget in the largest battle | p95 limit |
|---|---|
| All soldiers: thinking, movement, hits | 10 ms |
| 12 craft near a player | 2 ms |
| Total server tick | 30 ms |
| Longest tick at the start of a battle, with new bodies | 100 ms, one time |
| Additional time for one frame on the client | 5 ms |
| Total frame time | 16.7 ms (60 frames each second) at a view distance of 12 chunks |
| Network for each player | 100 KB each second |

These are goals, not measurements. The reference computer is the computer of the author. The test report must name its processor, graphics card and settings.

### 8.5 The performance test, before all other work

Step 1 makes a test scene. Soldiers have no real AI, only movement, a target and hits.

| Test | Content |
|---|---|
| A | 240 current citizens that move and fight |
| B | 240 light bodies |
| C | 24 squad entities with 10 soldiers each |
| Scene | Two sides, open field, then a town with walls and doors. 80 other citizens. The normal world with 20 to 32 kingdoms. |
| Measure | Server tick p50, p95 and maximum. Client frame p50, p95 and maximum. Network. Memory. |
| Time | 10 minutes of fight, 5 runs |

**Decision rule:** select the first of B and C that passes all limits. A is only there to prove or disprove the claim in 8.3. If A passes, the plan still uses B, because it leaves time for craft.

If the AI that comes later costs more than 3 ms at p95, the step that adds it is not finished. The same scene runs after each step.

## 9. What the UI must show

**Author, 2026-12-23:** the author likes the army map and wants it mixed with the war horn. The combined concept is 10a to 10d in the branch `plan/military-ui`. The points in this section are input for the next concepts.

### 9.1 What stays the same in all eras

- The Army tab with a map, a squad list, an order bar and target buttons.
- The command tool in the hand: a key changes between weapon and tool, the number keys give orders, the wheel selects the squad, the map can be made larger.
- **The order bar always has nine slots, and slots 1 to 5 always have the same meaning:**

| Slot | Meaning | Foot | Guns | Vehicles | Aircraft | Ships |
|---|---|---|---|---|---|---|
| 1 | Go there | Move | Move | Move | Patrol area | Sail |
| 2 | Stay | Hold | Hold fire position | Hold | Protect base | Anchor |
| 3 | Attack | Charge | Fire at target | Attack | Strike | Attack |
| 4 | Go back | Retreat | Retreat | Retreat | Return to base | Withdraw |
| 5 | With me | Follow me | Follow me | Follow me | Escort me | Follow me |
| 6 | Type | Column | Pack for march | Column | Scout | Column |
| 7 | Type | Line | Set up | Line | Support | Battle line |
| 8 | Type | Loose | Fire at area | Wedge | Intercept | Bombard coast |
| 9 | Type | Arc | Fire at wall | Use cover | Transport | Blockade |

- The vision says that eras change the look of the UI, but never its layout or controls. This table keeps that rule: the places and keys stay, and only slots 6 to 9 have a different content for each type.
- If squads of different types are selected, only slots 1 to 5 are active.

### 9.2 New information for each era

| Era | Additional information |
|---|---|
| 1 | Squad size, morale, pay, supply, march time, last known enemies with age, town hall clock, supply roads |
| 2 | Ammunition, gun range on the map, wall sections with health |
| 3 | Coal and steel, factory queue, railway for troops, telephone wire and its range, trenches |
| 4 | Fuel, Land, Air and Sea tabs in the squad list, missions with circles of range, runway and parking places, anti-air areas, ships and water depth, damage of parts, seats in a craft |
| 5 | Radar area, missiles, electronics, data link: allies see the same enemies |

- **Groups:** the squad list has the parts Land, Air and Sea. A part with no squads is hidden. This is a proposal of the coordinator, not approved.
- **More than four squads:** 120 soldiers on one side are 10 to 24 squads. The concept shows four in the hand view. The screen thus needs **battle groups**: the wheel moves between a maximum of six groups, and a key opens the squads in one group.
- **Inside a craft:** speed, height or depth, direction, fuel, ammunition, damage of the parts, seats, and a mark for the squad order.
- **Command tool:** horn, then field telephone, then radio. The keys stay the same. The look, the sound and the range change. Outside the range, the field orders are grey, and the map orders stay available. This is a proposal, not approved.
- **Report after a battle:** result, reasons, dead by name, lost craft, used goods. The concept has this already.
- **Colours are not sufficient.** Each type and each state also has a sign.

## 10. Build order

The full scope is planned now. The order below is only the order of work. No step is a small version that a later step replaces.

**General proof for each step:** all existing tests pass, the test pack of 2.7 passes, and the battle scene of 8.5 stays in its limits.

| Step | Content | Proof |
|---|---|---|
| **1. Battle load test** | Tests A, B and C of 8.5. Selects the body. | A report with numbers. B or C passes all limits. |
| **2. Craft test** | One simple aircraft, tank and long ship, with a player inside and no weapons. Chunk load at speeds 1.0 to 3.0. Two players. | The highest speed at which no land is missing in 5 flights of 5,000 blocks over new land. The ship turns at a dock with no jump. A second player sees smooth movement at a delay of 100 ms. |
| **3. The core** | Records, data files, orders, war record, roles, save format with version, test pack. No game content. | The test of 2.7. A save example loads. |
| **4. Combat rule and far battles** | One rule, zones, morale, supply inputs, all damage types from the start | Statistics tests: equal sides are equal; more soldiers never make a side weaker; armour works. Cost of 4.6. |
| **5. The soldier** | Guards first: the full soldier AI in the approved document | The scenes and limits of soldier AI, 14 |
| **6. Near battles** | Bodies, levels of detail, change from far to near and back, reserve | 240 soldiers in the limits. Near and far agree in the limits. No health changes in a change of state. |
| **7. Army life** | Camp, recruit, equipment, pay, war chest, supply, march, field camp, hospital | A test army marches for one day with and without supply. The goods and people before and after are equal to the plan. |
| **8. Stable NPC economy and energy as data** | Repair the NPC economy. New goods and energy sources as data. Deposits. | `kingdomSurvivesAYear` passes in 5 seeds. Old claims point to the same land. |
| **9. Command UI** | Army tab, order bar from data, horn, map, reports, groups | Each unit of the test pack can get each of its orders with no change in the code. A test with a player: five orders in 20 seconds. |
| **10. Craft and medieval units** | Craft production, crew, repair, seats, player control with weapons. First craft: ram, catapult, wagon, cog, galley, dock. Also cavalry, scouts, militia. | A player steers, fires, leaves, and the crew continues. Save in each state. Scenes for each unit. Sea transport of one army. |
| **11. War and peace** | Declaration, siege, structure damage, occupation, rebellion, peace, prisoners, NPC king and commander | A world with 20 kingdoms runs 200 days. Wars start and end. No kingdom is stuck. The author plays one full war. **Era 1 is complete.** |
| **12. Era change and era 2** | Era as data, conditions, key buildings, upgrade of units, powder, muskets, cannon, sailing warship | A kingdom of a player and an NPC kingdom change era. A mixed-era battle gives the expected result. |
| **13. Era 3** | Coal, steel, machine guns, field guns, armoured train, first truck, ironclad, balloon, cover and trenches, telephone | A squad under fire goes to cover. The truck and the ironclad use the craft code of step 10 with no change in the core. |
| **14. Air** | Airfield, runway control, missions, air fight, anti-air, parachute, oil and fuel | 20 aircraft take off and land with no block. A new player lands in less than 5 attempts. Far and near air fights agree. |
| **15. Tanks and modern sea** | Tank AI, vehicle path, destroyer, cruiser, submarine, landing ship, carrier | A tank squad goes through a town with no stuck tank for more than 5 seconds. A carrier starts and lands 6 aircraft. |
| **16. Combined operations** | Requests, battle plans, landing, bombing, NPC use of all domains | The commander wins against an equal commander that has no requests, in at least 65 percent of the battles. **Era 4 is complete.** |
| **17. Era 5** | Jets, helicopter, missiles, radar, modern ships and tanks | Mostly data and models. If a step here needs a change of the core, the plan has failed, and the report must say so. |
| **18. Large multiplayer** | Vote, offline rules, many battles, permission screens, 8 players | A server with 8 players and two battles of 200 stays in the limits |
| **19. Balance and texts** | All eras, all difficulties | The author plays from era 1 to era 5 |

Why no step needs a redesign:

- The core (3), the combat rule (4) and the UI (9) use test units of all domains before a real tank exists.
- The body can change (1) without an effect on other parts.
- Multiplayer roles and server checks are in step 3. Step 18 only adds screens and larger tests.
- The two results that could break the plan are known after step 2.

**Work of the author:** models, animations, sounds and structures for each era. Each craft can start with a simple box, as coaches and wagons did in the railway design. The code does not wait for the final model.

**Before step 5:** `feat/smarter-builders` must be merged, because it changes the same movement code. Steps 1 to 4 do not need this.

## 11. Tables of decisions

### 11.1 Agreed before

| Point | Source |
|---|---|
| Armies are numbers far away and bodies near a player. Similar results are necessary. | War engine decisions |
| Soldiers are citizens. No barracks. Army camp and field camp. | War engine decisions |
| Supply, desertion, depots, trains for troops | War engine decisions |
| Map orders and field orders. A dead leader does not stop the army. | War engine decisions |
| Conquest by one day at the town hall. War score. Exile. | War engine decisions |
| Siege weapons, tanks and bombs use one damage system. Ordinary soldiers do not destroy blocks. | War engine decisions |
| Era change by average building level and key buildings | Vision |
| Labour, not timers. The UI layout never changes with the era. | Vision |
| Only Fabric API and owo-lib. No other gameplay mods. | Vision |

### 11.2 Decided by the author on 2026-12-23

| Point | Effect in this plan |
|---|---|
| The player can command and personally fly, drive and steer | Section 3, and an early test in step 2 |
| The plan progresses through the eras | Section 1. "Medieval to modern" is our reading. |
| 200 or more visible soldiers | Sections 8.3 to 8.5, step 1 |
| The full scope is planned now. The playable slice was "the wrong idea". | Section 10 |
| Army map mixed with the war horn as the UI | Section 9 |

### 11.3 Main proposals

| Point | Section |
|---|---|
| Five eras and their content. No atomic weapons. | 1 |
| Conditions for a new era, and a pace for NPC kingdoms | 1.2, 7.6 |
| One combat rule for near and far fights between soldiers | 2.4, 7.1 |
| Light soldier bodies, and plan B with squad entities | 8.3 |
| Slots 1 to 5 of the order bar are the same for all types | 9.1 |
| Missions for aircraft on the map. Horn, telephone, radio. Groups Land, Air, Sea. | 4.3, 9 (proposal of the coordinator) |
| A war chest for the kingdom | 6.2 |
| Coal and oil as a calculated layer. Fuel from coal. | 6.6, 6.7 |
| Damage to blocks of players only in a war, as a server setting | 7.3 |
| Prisoners, offline protection, roles | 7.5, 8.1 |

### 11.4 Conflicts with existing documents and code

The agent did not change these documents. The author must confirm each answer.

| # | Conflict | Recommended answer |
|---|---|---|
| 1 | Vision and slice design: first a playable slice, and each layer gets its own design later. The author now wants the full plan. | This plan replaces the order of work for the military. Each step still gets a detailed build plan, but not a new design. |
| 2 | War engine decisions: 40 to 60 soldiers for each kingdom of 250 citizens. Two kingdoms then have 80 to 120, and not 200. | Keep the rate. Battles of 200 come from large kingdoms and allies (6.1). Do not invent soldiers. |
| 3 | Factions design and code: maximum 80 bodies for each player. | Keep 80 for daily life. A battle has its own limit of 240 (8.3). |
| 4 | Slice design: what bodies do must never change a result. War engine decisions: bodies fight near a player. | The combat rule decides each hit. Bodies give only place and line of fire (7.1). Change the sentence in the slice design. |
| 5 | Code: a relation of -30 is "war". War engine decisions: a war is declared or starts with an attack. | A war is a record. Call -30 "hostile". The annexation rule must read the correct value. |
| 6 | Factions design: ADR 0007 puts a body back at the bed with full health. | A new ADR: soldiers and craft use the train pattern of ADR 0033. |
| 7 | War engine decisions: worlds from before the change have no oil, and oil is a part of world generation. | Calculate deposits from the seed as a separate layer (6.6). Old worlds that can load then have oil. |
| 8 | War engine decisions: roads give the full march speed. ADR 0051: roads between settlements are off by default. | A road and a claimed trail link give the full speed. Without a road, 70 percent. Decide in step 7 if the default changes. |
| 9 | Steam trains exist in the medieval era now. This plan puts steam in era 3. | Keep the trains for all eras, because players have them. Do not take a finished feature away. Military trains start in era 3. The agreed transport of troops by train works from era 1. |
| 10 | Vision: the UI layout and controls never change. The coordinator proposes an order bar for each unit type and new command tools. | Fixed slots 1 to 5, the same keys, and only new content and look (9.1). |
| 11 | Vision: multiplayer factions decide by vote. War engine: the ruler gives orders. | Vote for war, peace and ruler. Roles for orders (8.1). |
| 12 | War engine decisions: ordinary soldiers do not destroy blocks. Later eras have grenades and explosive charges. | Keep the rule for swords, bows and rifles. Only a unit with the tag "breaks structures" can do it: siege crew, engineer, guns, tanks, bombs. A grenade hurts people, not walls. |
| 13 | Slice design: damage to a building does not change its effect. War engine decisions: damaged buildings stop. | The war engine rule is newer. It is valid for damage in a war. |
| 14 | UI concept: four squads in the hand view. A side of 120 soldiers has 10 or more. | Battle groups (9.2) |
| 15 | Smarter builders: builders at a watched site get bodies first. | The battle has its own limit. Thus, the two rules do not meet. |
| 16 | Old saves are refused after a version change (code). The author does not want changes later. | The military has its own version with migrations (8.2). |
| 17 | Vision: Fabric API and owo-lib only. Animated craft need moving parts. | Use the model system of the mod for trains. No new library. |

### 11.5 Questions that can force a change of the plan later

| # | Question | Recommendation |
|---|---|---|
| 1 | Is the last era "modern" with jets and missiles, and with no atomic weapons? | Yes. New eras stay possible as data, but atomic weapons would need a different damage system for the world. |
| 2 | Can heavy weapons damage all blocks, also the buildings of players? | Yes, but only in a war, only small holes, never containers and beds, and with a server setting. A plan with only registered structures would make a player wall of stone impossible to break. |
| 3 | Are 200 soldiers the size for large kingdoms and alliances, and not for the first war? | Yes. If each war must have 200, the size of settlements and the full economy must become larger. |
| 4 | Is one combat rule for soldiers good, although a soldier then does not use the normal Minecraft hit? | Yes. This is the only cheap way to get equal near and far results in five eras. |

All other points can change later with data or settings.

## 12. Risks

| Risk | Effect | Answer |
|---|---|---|
| 240 bodies are too slow, most likely in the drawing on the client | The hard requirement fails | Step 1, light body, plan B |
| New land does not load quickly enough for aircraft | Slow aircraft, or holes in the world | Step 2, speed rule, a lower jet speed |
| Vehicles look stupid in towns | The same complaint as for the builders | Own path for width, streets as preferred ways, a test for stuck vehicles |
| The NPC economy fails, as it does now | No large NPC wars and no later eras | Step 8 before the wars |
| The number of models and structures is very large | Eras 3 to 5 wait for art | Boxes first. Families of units share parts. |
| Near and far fights differ | Players use the difference | One rule, and a comparison test in each step |
| A client that lies about its movement | Cheating in multiplayer | Server check with the movement profile |
| Too many systems for a player | The game becomes work | The commander AI can do each level. The same nine keys in all eras. |

## 13. What is not verified

- No test, build or game was run for this plan. All budgets are goals.
- The claim that 240 full citizens are too slow is a conclusion from the code, not a measurement.
- The speed at which the server makes new land.
- Collision of a long ship with a line of boxes.
- The number and size of seas, coasts and shallow water in worlds of this mod.
- Whether NPC economies can carry 20 percent soldiers.
- All sizes, costs, times and eras in the tables are first values for a test.
- The size of a save and the network traffic are estimates.
