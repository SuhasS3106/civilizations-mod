# Living structures: progress

Design: `docs/superpowers/specs/2026-12-25-living-structures-design.md`. Decisions: ADR 0095 and ADR 0096. Date of this state: 2026-12-27.

- **Done**: each motion and each cause of the design row is in the game. The sounds are vanilla sounds until the recordings come.
- **Partly**: a part of the row is in the game. The last column gives the open part.
- **Not done**: the row is not in the game.

No row was looked at in the running game. The checks are in `docs/to-be-tested.md`.

## Town

| Structure | State | In the game | Open, and why |
|---|---|---|---|
| town_hall | Done | Bell for an alarm, a war and a coronation. Clocks from level 3. One stroke at sunrise, noon and sunset | |
| town_square | Partly | Alarm bell, market voices in the day, water, quiet in a siege | The water blocks of the fountain stay in a siege. Only the splash and the sound stop |
| house | Done | Chimney in the morning and the evening, if somebody lives there | |
| bunkhouse | Done | The same as the house | |
| library | Partly | Pages while research runs, a chime when a topic ends | The windows have no lamps to light, so there is no flash |
| university | Partly | Pages, chime, bell | The same as the library |
| laboratory | Done | Chimneys, lamps, bubbles, sound | |
| hospital | Partly | Chimney only with wounded soldiers. The bell rings for new wounded soldiers | The windows have no lamps to light |
| wheat_field | Not done | | Only a sound of insects. Vanilla has no sound for this |
| large_field | Not done | | The same as the wheat field |
| warehouse | Done | One trip of the hoist for each change, with a pause of 30 seconds, levels 2 to 5 | |

## Transport

| Structure | State | In the game | Open, and why |
|---|---|---|---|
| train_station | Partly | Signal arms, platform bell, voices at a docked train, clocks from level 3 | No whistle of the guard. At levels 3 and 4 only the north and south faces have a clock, because the roof covers the other two |
| rail_depot | Not done | | No signal for a train at the depot and no signal for a repair |
| dock | Partly | The crane turns while a ship is in production | No signal for a ship that loads. No gulls |
| shipyard | Done | Three trolleys, sparks, a horn when a ship is finished | |
| telegraph_office | Done | The key moves and the Morse sound plays for each message | |
| telegraph_pole | Not done | | A pole is not a building, so the server step does not see it |

## Industry

| Structure | State | In the game | Open, and why |
|---|---|---|---|
| lumber_camp | Done | Saw blade with the workers | |
| mining_camp | Done | Windlass with the workers | |
| coal_mine | Done | Pit wheel, cage, dust, chain | |
| oil_well | Done | The pump works all the time. The red light flashes when the store is full | |
| refinery | Partly | Smoke and fire only if metal was made | No flash of light at a pour |
| gunpowder_factory | Done | Water wheel all the time, millstone only at work | |
| gunsmith_shop | Done | Grindstone sound, sparks, chimney | |
| steelworks | Partly | Four fires, roar, pour, sparks | No orange light on the glass roof |
| power_station | Partly | Smoke, hum, arcs | The hum starts and stops at once, not slowly |
| fuel_works | Partly | Flare and its sound | No steam at the pipes |
| arsenal | Partly | Hammer and sparks at work | The structure has no hoist. No signal for one squad that gets its equipment |
| vehicle_works | Partly | Rivets and sparks while a vehicle is in production | The gate has no lamps to flash |
| aircraft_works | Done | The hall doors open when an aircraft is finished. Sparks before that | |
| electronics_factory | Partly | Six roof fans, lamps, relay clicks | The lamps light together, not in a row |

## Military

| Structure | State | In the game | Open, and why |
|---|---|---|---|
| army_camp | Partly | Flag, fires with soldiers, targets that shake in training, training sound, horn | The flag is at the top at all times, so it cannot go up in an alarm |
| field_camp | Partly | The same as the army camp | The same as the army camp |
| stable | Done | Loft doors open for the day, horses only if the town has them | |
| siege_workshop | Done | Hoist with a beam, forge, hammer, saw | |
| supply_depot | Partly | One trip of the beam hoist for each change of the store | No signal for a wagon that loads. The store of the town is the cause |
| outpost | Partly | Fire and alarm horn | The fire has one size only |
| wall | Not done | | A wall is not a building, so the server step does not see it |
| wall_corner | Not done | | The same as the wall |
| wall_tower | Not done | | The same as the wall. The fire bowl is ready in the star fort |
| gate | Done | Heavy sound of wood and chain | |
| star_fort_wall | Not done | | Only a sound of wind |
| star_fort_corner | Partly | Two fire bowls burn in an alarm | No horn and no wind |
| star_fort_gate | Not done | | Only a sound of wind |
| cannon_post | Not done | | Only a sound of wind. The design gives it no motion |
| coast_battery | Partly | A lamp turns to the known enemy ship | No ammunition lift: no signal before a shot |
| bunker | Not done | | Only a sound of wind. The design gives it no motion |
| trench_straight | Not done | | Only a sound of wind. The design gives it no motion |
| trench_corner | Not done | | The same as the straight trench |
| anti_air_post | Done | Siren and search light for a known enemy aircraft | |

## Air and modern

| Structure | State | In the game | Open, and why |
|---|---|---|---|
| balloon_site | Partly | Streamer with the weather, winch at work | No sound of the gas burner |
| airfield | Partly | Windsock, light on the tower at night | No line of runway lights: 19 lights for one airfield use half of the limit of 40 parts. No radio voice |
| jet_airfield | Partly | Windsock, light on the tower at night | The same as the airfield. The small dish does not turn |
| helicopter_pad | Done | Windsock. Four lights flash and two tones play for a helicopter | |
| radio_mast | Done | Red light at night. The dish boxes shine for a new order | |
| radar_station | Done | The dish turns all the time and swings over a contact. Lamps and ping | |
| missile_site | Partly | Missiles on the rails, rails go up for a target, flame and smoke at a launch | No launch order in the game (see ADR 0096). No turning lamps |

## Nether

| Structure | State | In the game | Open, and why |
|---|---|---|---|
| portal_building | Partly | Particles and a wave for each squad | The purple blocks do not shine |
| portal_guard | Done | The crystal turns slowly, and quickly when it acts | |
| nether_road_straight | Not done | | A road is not a building, so the server step does not see it |
| nether_road_corner | Not done | | The same as the straight road |

## Recordings that the author must supply

Each file must be mono. Until then, `sounds.json` uses a vanilla sound.

| Recording | Name in `sounds.json` |
|---|---|
| Beat of the oil pump | `structure.pump_stroke` |
| Turbine | `structure.turbine` |
| Steam whistle | No name yet. The game has no whistle event |
| Morse key | `structure.morse` |
| Air siren | `structure.air_siren` |
| Radar motor | `structure.radar_motor` |
| Missile launch | `structure.missile_launch` |
| Large hall door | `structure.hall_doors` |
| Tower clock | `structure.clock_tick` |
| Steel pour | `structure.steel_pour` |
