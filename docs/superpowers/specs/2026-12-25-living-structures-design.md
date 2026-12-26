# Living structures: animation and sound

Date: 2026-12-25. Status: draft, for the author to review.

## 1. Purpose

The structures look good, but they do not move and they make no sound. This design gives them motion and sound that tell the truth about the game.

**The rule:** a player who walks through a town can read its state without a screen. A cold chimney means that the refinery did no work. An open silo means that a missile will fly.

**Goals**

- Each of the 61 structures has an entry in this plan, also if the entry is "no motion".
- Only a short list of parts moves all the time. All other motion has a cause in the game.
- No mobs, no display entities, no redstone circuits.
- The author can replace a structure or a sound file, and the code does not change.

**Not in this design**

- Motion of soldiers, citizens, trains and craft. They have their own models.
- Moving parts that push or carry a player.
- Changes to the economy. Motion shows the simulation. It never changes it.

**A failure would be:** a town where everything turns all the time, or a machine that moves while its factory does no work.

## 2. What exists now

I looked at a render of each of the 61 structures. For most structures with more than one level, I looked at the highest level. For the hall, station, library, square and warehouse, I also looked at some lower levels. I did not look at them in the game.

| Fact | Effect on this design |
|---|---|
| 24 of the 61 structures have a building definition. 37 do not. | A structure without a definition has no staff and no work. Its state-driven motion must wait for its war engine plan. Its constant motion can come first. |
| Walls, gates and Nether roads have no definition, but the world has them. | They can have ambient sound now. |
| 48 template files contain a fire or a lamp that is always lit. | Chimneys smoke day and night, also when the factory is empty. This is the largest cause of the "lifeless" effect that a small change can repair. |
| The refinery and the gunpowder factory do the work of one day in one step, at the start of the day. | "Is it working?" must mean "did it do work in the last daily step?". |
| A structure loses its work when it is damaged (`StructureHealth.stopWork`). | Damage stops the machines with no extra rule. |
| The mod has no sound files. | All first sounds are vanilla sounds behind the names of the mod. |
| The gate is already a model that a block entity draws. | The new parts use the same method. |
| The oil well is a drilling tower. It has no pump jack. | The author must make a pump jack, or the pipe in the tower moves. See section 9. |

## 3. Four kinds of motion

| Kind | When it moves | Examples |
|---|---|---|
| **Constant** | Always, until the structure is damaged | Oil pump, radar dish, water wheel, fountain, mast light |
| **World** | It follows the time or the weather | Clock hands, windsock, flags |
| **Work** | Only while the building does its work. The speed follows the staff | Pit wheel, chimney smoke, cranes, millstone |
| **Event** | One time, for one cause. Then it stops or holds its new pose | Silo door, station signal, alarm bell, horn |

**Constant** is a closed list. A part is on it only if section 7 says so.

## 4. The states that drive the motion

The server calculates one small record for each building: `BuildingShow(activity, pace, pose)`.

- `activity` is `IDLE`, `WORKING`, `ALARM` or `STOPPED`.
- `pace` is 0 to 4. It is the staff ratio in quarters. Half the staff gives half the speed.
- `pose` is a number for parts that hold a position, for example a signal arm that is up.

| Signal | Source in the code | Exists now? |
|---|---|---|
| Staff at work | `Staffing.working`, and the work hours of `CitizenSchedule` (2000 to 12000 for staff) | Yes |
| Goods made today | `FactoryStep` for each building | **New:** the step knows only the total of the village. It must keep the result for each building. |
| Camp work | `CampStep`, number of workers | Yes |
| Craft in production | `CraftOrder` with the id of the workshop | Yes |
| Construction or upgrade | `Village.constructionQueue` | Yes |
| Soldiers in training | `MilitaryState.training`, for each village | Yes |
| Wounded soldiers | `SoldierState.WOUNDED` inside the town | Yes |
| Research | `ResearchState.active` and `waitingFor` | Yes |
| Alarm | `Alarm.active` | Yes |
| Siege | `Sieges.isClosed` | Yes |
| Damage | `StructureHealth.stage` | Yes |
| Train at the station | `TrainPhase` | Yes |
| Army goes through a portal | The legs of a `March` | Yes |
| Goods in the warehouse | The total of `Stockpile` compared with its capacity | Yes |
| Coal, steel, power, fuel, radar contact, telegraph, missile, aircraft | War engine plans 14 to 19 | **No.** Each plan adds its own signal. |

**Priority:** `STOPPED` wins over `ALARM`. `ALARM` wins over `WORKING`.

**Damage:** at `DAMAGED` all parts stop, also constant parts, and thin dark smoke comes from the roof. At `BROKEN` and `RUIN` the parts are not drawn.

**A settlement without a record** (a player has not come near enough) shows only constant and world motion.

## 5. Method

### Approaches

| Approach | For | Against |
|---|---|---|
| **A. One anchor block with a block entity for each part (recommended)** | The gate proves it. The state goes to the client with the chunk. It survives a restart. | Each part needs a pivot. |
| B. The client draws parts from a list of buildings | No new block | The server must send all buildings to all players. A player who breaks the block still sees the part. |
| C. Change real blocks on a timer | Real collision | Jerky. Each step makes the game build that part of the world again. |

### Three tools

1. **Moving parts.** The anchor block `civilizations:moving_part` has a block entity and the state properties `part` and `facing`. The template loader keeps block states and drops other block data, so the part name must be a property. The client draws the part.
2. **Lit blocks.** The server changes the `lit` value of the campfires, furnaces and lamps that the template already has. The fire goes out when the work stops. The builder and the ruin code compare these blocks by their id, so this change is safe.
3. **Sound points.** The same anchor block plays loops on the client. An event uses a vanilla block event, which goes only to players near it.

### The author keeps full structures

A file beside the template names the parts: `radar_station/level_1.parts.txt`.

```
part radar_dish pivot 8 12 9 box 3 12 3 14 20 14
sound machine_hum at 8 2 8 when working
```

The task `bakeTemplates` cuts the blocks in the box out of the structure, writes them as the part, and puts the anchor at the pivot. The numbers above are an example, not the measured dish.

- The template file does not change. The author can replace it and keep the parts file.
- If the box or pivot has no blocks after a replacement, the contract test fails with the name of the part.
- The placement preview must draw the parts too. If not, the radar station shows no dish before it is built.

### Behaviour on the client

- Constant parts use the world time. All players see the same angle.
- Work parts start and stop in 2 to 3 seconds. They do not jump.
- A player who comes near sees the current pose. An old event does not play again.
- Parts have no collision by default. A part that a player can touch gets invisible solid blocks when it is at rest.

## 6. Sound rules

- Each sound has a name of the mod, for example `civilizations:structure.pump_stroke`. The file `sounds.json` first points it to a vanilla sound. A recording can replace it later with no code change.
- A sound follows the motion. The pump makes its sound at the end of its stroke.
- A loop plays only while its part moves. An idle factory is quiet.
- A normal loop reaches 24 blocks. The town bell, alarm and siren reach about 96 blocks.
- A client plays a maximum of 6 loops, the nearest first. Two equal loops within 12 blocks become one.
- Each sound has a subtitle. Structure sounds use the "Blocks" volume.
- At night the work loops stop, because the staff sleep. This makes the morning a real event in the town.

## 7. The plan for each structure

"Ready" shows when the motion can be made: **Now** = the signal exists. **P14** to **P19** = after this war engine plan. **New shape** = a part that the structure does not have yet.

### 7.1 Town

| Structure | Constant or world | Work or event | Sound | Ready |
|---|---|---|---|---|
| town_hall 1 to 2 | Banners move with the weather | Bell swings for the alarm, a coronation and the start of a war | Bell. Quick strokes for an alarm, slow strokes for a coronation | Now |
| town_hall 3 to 5 | Clock hands show the time (new shape) | The same bell | One stroke at sunrise, noon and sunset. A quiet tick inside the tower | Now |
| town_square 1 to 3 | None | Bell moves when the town rings it | Market voices in the day, if the town is not under siege | Now |
| town_square 4 to 5 | Fountain water | Fountain stops during a siege. The market is quiet | Water. Market voices | Now |
| house, bunkhouse | None | The chimney smokes in the morning and evening, only if somebody lives there. No smoke in an empty house | Quiet fire, near the chimney only | Now |
| library, university | None | While research runs: lamps are lit in the evening. When a topic ends: one flash of light in the windows and the bell of the university. When research waits for goods: dark | Pages. One clear chime at the end of a topic | Now; university P14 |
| laboratory | None | While research runs: smoke from the two chimneys, bubbles in the glass room, small sparks at the rods | Bubbles, electric crackle | P15 |
| hospital | None | Chimney smoke and lit windows only while there are wounded soldiers. The bell rings one time when wounded soldiers arrive | Quiet bell, water | Now |
| wheat_field, large_field | None. The crops are vanilla | None. The farmers are the motion | Insects in the day, not in rain | Now |
| warehouse (levels with a hoist) | None | The hoist moves a crate up when goods arrive and down when goods leave. One trip for each change, with a pause of 30 seconds | Rope, wood, one knock | Now |

### 7.2 Transport

| Structure | Constant or world | Work or event | Sound | Ready |
|---|---|---|---|---|
| train_station 1 to 5 | Clock hands from level 3 (new shape) | The signal arm goes up when a train is on its way in, and down when it leaves (new shape on the red posts). The platform bell rings for `DEPARTING` | Signal lever, bell, whistle of the guard, voices when a train is docked | Now |
| rail_depot | None | The arm of the water tower goes down over a train. Smoke while a wagon is repaired or made | Water, hammer on iron | P15 |
| dock | None | The crane turns and lifts only while a ship is in production, or when a ship loads | Rope, wood, water at the piers, gulls in the day | Now |
| shipyard | None | The 3 crane trolleys move along their beams, one after the other, while a ship is in production. Sparks at the hull. A horn when the ship is finished | Chain, hammer, welding, one long horn | P15 |
| telegraph_office | None | The key moves and a small light flashes for each real message. Quiet with no message | Morse clicks for the length of the message | P15 |
| telegraph_pole | None | A cut wire hangs down | Quiet hum of the wire, 6 blocks | P15 |

### 7.3 Industry

| Structure | Constant or world | Work or event | Sound | Ready |
|---|---|---|---|---|
| lumber_camp | None | A saw blade turns while the camp has workers (new shape) | Saw, wood | Now |
| mining_camp | None | A small windlass turns while the camp has workers (new shape) | Pickaxes, stone | Now |
| coal_mine | None | The pit wheel turns (new shape), the cage goes up and down in the tower, coal dust falls on the heap. When the deposit or the staff is gone, the wheel stops | Wheel, chain, one bell stroke when the cage arrives | P15 |
| oil_well | **The pump works 24/7** (new shape) | The red light on the tower flashes when the store is full | Slow beat of the pump, gas hiss at each stroke | Motion now; light P16 |
| refinery | None | Smoke and fire only if metal was made today. More smoke with more staff. A flash of light when metal is poured | Fire, bellows, pour | Now |
| gunpowder_factory | **The water wheel turns**, because the water moves | The millstone inside turns only if powder was made today | Water at the wheel. Heavy stone when it works | Now |
| gunsmith_shop | None | The grindstone turns with sparks and the chimney smokes while the gunsmith is at work. The game has no state for one gun in production | Grindstone, small hammer | Now |
| steelworks | None | 4 fires follow the work. At each pour, orange light fills the glass roof and sparks fall | Deep roar, pour, press | P15 |
| power_station | None | Smoke from the 2 stacks, turbines inside, and arcs at the transformer. No fuel: the stacks go cold and the hum goes down slowly | Turbine hum that starts and stops slowly | P15 |
| fuel_works | None | The flare on the high tower burns only while fuel is made. Steam at the pipes | Flare, steam | P16 |
| arsenal | None | Chain hoist and grindstones move while a squad gets its equipment | Metal, crates | P14 |
| vehicle_works | None | Sparks inside the hall while a vehicle is in production. The red gate lights flash when it drives out | Rivets, press, engine start | P15 |
| aircraft_works | None | The hall doors open only when a finished aircraft comes out (new shape). Sparks inside before that | Rivets, large door | P16 |
| electronics_factory | None | The roof fans turn and rows of lamps light up in order while it works | Clean hum, relay clicks | P19 |

### 7.4 Military

| Structure | Constant or world | Work or event | Sound | Ready |
|---|---|---|---|---|
| army_camp, field_camp | Flag moves with the weather | Fires burn while soldiers are in the camp. A target dummy shakes while soldiers train. Alarm: the flag goes to the top | Training shouts and wood on wood while training. Horn for an alarm | Now |
| stable | None | Doors of the hay loft open in the morning | Horses, only if the town has horses | Now |
| siege_workshop | None | The chain hoist moves and the forge burns while a siege weapon is in production | Saw, hammer, rope | Now |
| supply_depot | None | The beam hoist moves when a supply wagon loads | Crates, rope | Now |
| outpost | None | The fire on the tower is small in peace and large in an alarm. The next town can see it | Fire. Horn for an alarm | Now |
| wall, wall_corner, wall_tower | None | Fire bowls on the towers burn in an alarm only (new shape) | Wind on the top. Horn from the nearest tower | Now |
| gate | None | The gate already moves | Replace the fence gate sound with heavy wood and chain | Now |
| star_fort (3 parts) | None | The same fire bowls | The same as the wall | P14 |
| cannon_post, coast_battery, bunker, trench (2 parts) | None | None. The guns and soldiers are the motion. The lamp of the coast battery turns to the ship that it follows | Quiet wind. Ammunition lift of the battery before it fires | P14 to P17 |
| anti_air_post | None | The siren starts and the search light turns to a **known** enemy aircraft. No aircraft: dark | Siren that goes up and down | P16 |

### 7.5 Air and modern

| Structure | Constant or world | Work or event | Sound | Ready |
|---|---|---|---|---|
| balloon_site | Streamers move with the weather | The winch turns while the balloon goes up or down | Winch, rope, gas burner | P15 |
| airfield, jet_airfield | The windsock points with the wind and hangs down in calm weather. The tower light turns at night | Runway lights come on in a line for a take-off or a landing, and then go off. The small dish of the jet airfield turns to the aircraft | Radio voice, light clicks | Windsock now; lights P16 and P19 |
| helicopter_pad | Windsock | The ring of lights flashes only while a helicopter comes in or leaves | Two warning tones | Windsock now; lights P19 |
| radio_mast | **The red lights on the mast flash slowly at night** | The dish boxes shine while an order goes out | Quiet static. Short tones for an order | Lights now; orders P16 |
| radar_station | **The dish turns 24/7**, one turn in 12 seconds | With a real contact, the turn becomes a slow swing over the contact and the 3 lamps turn on | Motor hum. One "ping" for each new contact, not for each turn | Dish now; contact P19 |
| missile_site | None. **It is still, and this is the threat** | See 7.7 | See 7.7 | P19 |

### 7.6 Nether

| Structure | Constant or world | Work or event | Sound | Ready |
|---|---|---|---|---|
| portal_building | None | The purple blocks shine and particles go into the door when an army comes through or leaves | Portal wave, one time for each squad | Now |
| portal_guard | The crystal on the roof turns very slowly | The crystal turns quickly and flashes when it moves the exit of an enemy | Crystal tone. Loud low tone when it acts | Now |
| nether_road (2 parts) | None | Dust falls from the roof while an army passes above or in it | Low wind, distant lava | Now |

### 7.7 The missile site in full

This structure shows the difference between a loop and a deliberate event.

| Step | Cause in the game | Motion | Sound |
|---|---|---|---|
| 1 Rest | No missile | The 4 launch rails lie flat and are empty | Wind only |
| 2 Loaded | A missile is in the store of the site | One rail for each missile holds a missile | One lock click, when it is loaded |
| 3 Target | A player or king gives the order | Only the rails in use go up, in 6 seconds. The yellow lamps turn | Hydraulics, siren |
| 4 Launch | The missile leaves | Flame and smoke, then the rail shakes | Ignition, roar, heard far away |
| 5 After | The flight ends | The rail smokes for 20 seconds and then goes down | Hot metal, quiet hydraulics |
| Order stopped | The order is cancelled before the launch | The rail goes down | Siren stops with a low tone |

The rails need a new shape if the author wants them to lie flat. If not, the 4 upright rails stay and only the missile, lamps, flame and sound change.

## 8. The town as a whole

These effects use the parts above. They need no new parts.

- **Morning:** house chimneys first, then one bell stroke, then the factories start one after the other. Each building has its own delay of 0 to 20 seconds.
- **Night:** work stops. Houses, clocks, water and the constant machines stay.
- **Alarm:** the bell, the horn and the fire bowls start. The market stops.
- **Siege:** the fountain and market stop. Factories stop when their goods are gone.
- **Strike:** the factory is cold in the middle of the day. The player sees the problem before the screen shows it.

## 9. Work of the author

The first version uses a simple shape made of blocks for each new part, so the code does not wait.

| Shape | For | Size, first value |
|---|---|---|
| Pump jack | oil_well | 9 × 6 × 3, beside or in place of the tower |
| Pit wheel | coal_mine | 5 × 5 × 1, on the top of the tower |
| Clock hands | town_hall 3 to 5, train_station 3 to 5 | To fit the face that exists |
| Signal arm | train_station | 2 × 1 × 1, on the red posts |
| Fire bowl | wall_tower, star_fort_corner | 1 × 1 × 1 |
| Saw blade, windlass | lumber_camp, mining_camp | 2 × 2 × 1 |
| Hall doors | aircraft_works | To fit the opening |
| Flat rails (optional) | missile_site | 1 × 7 × 1 each |

These parts are in the structures now, and the bake task can cut them out: radar dish, water wheel, dock crane, 3 shipyard trolleys, warehouse hoists, windsocks, flags, missile rails.

**Recordings that vanilla sounds cannot replace well:** pump beat, turbine, steam whistle, Morse key, air siren, radar motor, missile launch, large hall door, tower clock, steel pour. Each file must be mono, or the game cannot place it in the world.

## 10. Speed limits

First values, to measure with `FrameBench`:

- The server looks at buildings near players one time each second, and sends a state only when it changes.
- Parts are drawn to 128 blocks. Small parts, such as clock hands, to 64 blocks.
- A maximum of 40 parts and 8,000 faces in one view. The nearest parts win.
- Two settings: `structureAnimation` and `structureSound`.
- The mod Entity Culling can hide a large part when its anchor is behind a wall. Test this. If it occurs, the anchor must go on the exempt list of that mod.

## 11. Order of work

| Step | Content | Result for the player |
|---|---|---|
| 1 | `BuildingShow`, work for each building, lit blocks | Chimneys and fires tell the truth in all towns |
| 2 | Moving part block, parts file, bake task, preview. First parts: radar dish and water wheel | The first constant motion |
| 3 | Sound system with vanilla sounds, limits, subtitles. Bell, horn, fires, gate | Towns have a morning, a night and an alarm |
| 4 | Town and transport: clocks, station signal, hoists, dock crane, siege workshop, flags | Motion for each cause that exists now |
| 5 | Oil pump, windsocks, mast lights, portal structures | The other constant parts |
| 6 | One task in each of the war engine plans 14 to 19 for its structures | New buildings are alive on their first day |
| 7 | Recordings and final shapes | Replaces the stand-ins |

## 12. Tests

- Simulation: `emptyFactoryIsIdle`, `strikeStopsTheMachines`, `damageStopsAConstantPart`, `paceFollowsTheStaff`, `alarmWinsOverWork`, `onlyTheListedPartsAreConstant`.
- Templates: each parts file has a pivot and blocks in its box. The part and the structure together are equal to the template of the author.
- Game: `chimneyGoesOutWhenTheWorkStops`, `anchorSurvivesARestart`, `anchorTurnsWithTheBuilding`, `ruinShowsNoPart`, `upgradeRemovesTheOldAnchor`.
- The author plays the game to judge the look, the sound level and the speed.

## 13. Decisions to check

These are my choices. Each one stays unless the author changes it.

1. The constant list is: oil pump, radar dish, water wheel, fountain, portal crystal, mast lights. Clocks, flags and windsocks follow the world.
2. The oil well gets a new pump jack, and the tower stays.
3. The missile site is still until a real order.
4. House chimneys smoke only in the morning and the evening.
5. Vanilla sounds come first. Recordings come last.
