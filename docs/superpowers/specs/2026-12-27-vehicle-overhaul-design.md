# Vehicle overhaul: design

Date: 2026-12-27. Status: waits for the approval of the user.

This design adds to `2026-12-27-pilot-flight-design.md`. Where the two are different, this document applies.

## Why

The user played with the vehicles and found that they do not feel real. They have no weight, no sound and no reload display. Shots start at the wrong place, missiles explode near their own vehicle, and blocks do not break. The user wants vehicles that feel like a combat game (PUBG was the example for seats), and a town that shows damage and can be repaired.

## Goals

- Each shot starts at the end of the correct barrel and flies along that barrel.
- Vehicles have weight, sound, and a display for reload and impact.
- Vehicle weapons break full blocks. The ruler repairs buildings from the royal screen.
- The player flies drones and missiles from their own view.
- Planes start from and land on a carrier.
- Players change seats in a vehicle.
- Each problem on the list of the user is also checked on all other vehicles.

## Not goals

- No model is made again now. New interiors come later. This applies also to the seats.
- No cracks on blocks. A block is full or broken.
- No stalls or spins of aircraft that have a pilot.

## Approaches

| Subject | Options | Selected |
|---|---|---|
| Large work | One large change, or six parts that the user can test one at a time | **Six parts.** The user tests each part, and errors are easier to find. |
| Block strength | A fixed limit (a weak weapon never breaks a bunker), or damage that adds up | **Damage that adds up.** A bunker needs more hits, but no structure is immune. |
| Place of a barrel | Numbers in each unit file, or the bones of the model | **The bones of the model.** The shot and the picture then always agree. A build step writes the places to a file, because the server has no models. |
| Drone and missile view | Move the player, or move only the camera | **Only the camera.** The body stays and can be hurt. |
| Home of an aircraft | A special case for carriers, or one type with an airfield form and a carrier form | **One type with two forms.** `docs/issues.md` already recommends it. |

## Causes in the code

| Problem | Cause |
|---|---|
| Missiles explode near the vehicle | `StoneProjectile.canHitEntity` ignores the vehicle, but not the persons in it. Reading the code shows this. A test must confirm it first. |
| Missiles feel slow | A missile has 80 blocks each second and does not add the speed of its aircraft. A jet with the booster has 64. |
| Blocks do not break | `Blasts.isAllowed` permits it only in a war. A vehicle without a kingdom never breaks a block. |
| Small catapult range | The reach is 64. If the player looks up, `CraftGuns.aim` makes the distance shorter. |
| Bullets come from the cockpit | `AircraftGunFire` fires from the eyes of the player. |
| Other shots miss the barrel | `CraftGuns.muzzle` calculates a place from the size of the vehicle. |
| Train without rails | No code reads `rail_only`. |
| No collision | Craft bodies and parts have no solid collision. |
| The scroll position of the tabs goes back | `KeptScroll.restore` does nothing when two sections have a different number of scroll areas. |
| Empty aircraft float | Nothing moves an aircraft that has no pilot and no mission. |

## Part 1: errors and aim

- **Own missile.** A shot never hits its own vehicle or a person in it.
- **Missile speed.** A missile adds the speed of its vehicle. It accelerates to 120 blocks each second in one second.
- **Barrels.** Each shot starts at the end of its barrel and has the direction of the barrel. If a vehicle has more than one barrel, the barrels fire in turn. The `fighter` and the `jet_fighter` use the guns of their models.
- **Turrets.** The turret and the barrel turn at a limited speed. The shot goes where the barrel points, not where the player looks. The display shows two marks: the view and the barrel.
- **Impact marker.** All bombs, shells and stones show a circle on the ground where they will hit. The client calculates it with the same flight formula as the server. The bunker gun, bomber, catapult, howitzer, mortar, coast gun, tanks and ship guns have it.
- **Catapult.** The reach becomes 120. The height of the view sets the distance: up is farther.
- **Gun views.** The camera of the coast gun, the anti-aircraft gun, the bunker gun and the missile site is behind the sight, above the barrel, with a clear view. Right button: zoom.
- **Armoured train.** It moves only on rails and turns only with the rails. The game refuses to make it away from a track, and says why. The crew sits in the correct places, and its windows are transparent.
- **Royal screen.** The list of tabs keeps its position. Each section also keeps its own position.

## Part 2: movement

- **Weight of tanks.** A battle tank needs approximately 4 seconds to its full speed and 2 seconds to stop. It turns slowly at the start. The body leans back at the start, forward at a stop, and moves back after a shot. The body follows the slope of the ground.
- **Armoured car.** The maximum speed decreases from 11 to 8 blocks each second. Its acceleration becomes slower. The user tests and changes the number.
- **Other land vehicles.** Each one gets a mass class: light, medium, heavy. The class sets acceleration, brake and lean.
- **Reverse.** Aircraft with wings go backwards on the ground at 2 blocks each second: hold S at zero throttle. Helicopters fly backwards.
- **Helicopter.** It has the mouse control and the views of the jets. The nose down moves it forward, and a roll moves it to the side. Space goes up, Shift goes down. The exit key is G, as in the jets, because Shift is in use. Without input it becomes level and hovers.
- **Empty aircraft.** An aircraft without a pilot keeps its speed and direction and then follows physics. An aircraft with wings glides, its nose falls slowly, and it hits the ground at an angle. A helicopter loses rotor speed, turns and falls faster with time. An aircraft that nobody flies on a mission of the computer does not change.
- **Crash.** A hard hit makes an explosion. Its size follows the mass and the speed. A soft landing without a pilot is possible and does no damage.
- **Collision.** Large vehicles and ships are solid. The player can stand and walk on the deck, also while the ship moves. Small vehicles push each other apart. A hull uses boxes that follow its shape and its rotation.
- **Crush.** Heavy tracked vehicles break weak blocks in front of them: leaves, plants, glass and fences.

## Part 3: display, sound and effects

- **Reload.** Each weapon in the display has its name, its rounds and a bar that fills until it is ready. A short sound plays when it is ready. The server sends the time of the reload. All vehicles use one display.
- **Sound.** Engine (its pitch follows the speed), shot, reload, turret, tracks, hit, crash and explosion. Far explosions use a different sound. All players near the vehicle hear them.
- **Source of sounds.** Real recordings with the licence CC0 only. The list is in `docs/sound-candidates.md`. The user approves it before a download. The project keeps the source page and licence of each file.
- **Booster flame.** Flame sprites come out of each exhaust. A core of white and blue has an orange outer flame, with rings when the booster works. The length and the brightness follow the throttle and the speed. The current flame particles are removed.
- **Muzzle.** Each shot shows a flash and smoke at the end of its barrel.

## Part 4: block damage and repair

### Damage

- Weapons of vehicles break blocks everywhere, in peace and in war, also in the town of the player. A server option can limit this to wars.
- A hit on a town of a kingdom that is not an enemy decreases the reputation with it. The amount follows the damage. Repeated hits give that kingdom a reason for war.
- Each block has a strength: its explosion resistance multiplied by the factor of its structure. Outside a structure the factor is 1.
- First factors: houses and farms 1, workshops and stations 1.5, town walls 3, forts 4, bunkers and coast batteries 6. The factor is in the data of each building level.
- A hit removes strength from the blocks near it, less with distance. At zero the full block breaks. Until then nothing is visible.
- The server forgets the damage of a block that is not broken after 5 minutes.
- Chests and other blocks with contents, beds and the flag of the settlement do not break, as now.
- The limit of blocks for each explosion increases from 12 to 40. The server breaks them in more than one tick if necessary.

### Repair

- The section "Realm" of the royal screen has a list of damaged buildings with the damage in percent, the price, and the button "Repair". A button "Repair all" is above the list.
- **Damage percent** = missing blocks of the building / all blocks of the building. For battles in land that is not loaded, the current damage number is used if it is higher.
- **Price** = damage percent × the construction price of the building at its current level. Each good is rounded up. The crowns of the price are included.
- Town walls have no construction price today. Each part of a wall gets a price in the data, and the same formula applies.
- The town pays at the start. If goods are missing, the button is not active and shows which goods are missing.
- The builders then put the correct blocks back one at a time, from the bottom. New damage during the work needs a new repair.
- In towns of players, the free daily repair stops. Kings of the computer pay the same price and decide by themselves.
- A repair does not start while the town is under siege. This is the current rule.
- Only persons with the right to build can press the buttons.

## Part 5: seats

- **Keys.** Ctrl + 1 to Ctrl + 9 goes to that seat. One more key goes to the next seat. All keys are in the Controls screen.
- **Display.** A small list shows each seat with its number, its role and the name of the person in it.
- **Empty seat.** The player changes immediately.
- **Seat with an NPC.** The player and the NPC change places immediately. The NPC does the work of its new seat.
- **Seat with a player.** That player gets a request with the name and the seat: "Y" accepts, "N" refuses. It ends after 10 seconds. One request at a time for each player, and 5 seconds between requests.
- **Work of a seat.** The driver steers. A gunner has its own weapon and view. A loader makes the reload 25 percent faster, but only while a player is in the crew. Thus battles between NPCs do not change. Sailors and spotters look around and use binoculars.
- **Driver alone.** If no person is in the seat of the gunner, the driver can fire, as now. Thus one player can use a tank.
- **NPC driver.** When the player leaves the seat of the driver and an NPC takes it, the NPC keeps the order of the vehicle. Without an order it stops, and aircraft circle. The player can mark a place on the map for it.
- **No crew.** An empty seat is not filled from nothing. A vehicle that flies without a driver follows the rules for empty aircraft.
- **Positions.** Each seat has a place, a view direction and a body pose in the data of the unit, set to fit the current model. Persons inside a closed vehicle are not drawn from outside. Persons in open vehicles are drawn in their seats. Seats that need an interior are put in `docs/issues.md` for the later model work.
- Vehicles with one seat do not show the list.

## Part 6: drone, missile and carrier

### Rules for the remote view

- The body of the player stays where it is and does not move. Damage to it ends the remote view.
- The server loads the land around the drone or missile and sends it to the player. One drone and one missile for each player.
- When the connection, the charge or the fuel ends, physics take over. The device falls and explodes when it hits something.

### Drone

- The player cannot sit on it. A right click on it starts its view.
- Mouse: view and direction. W, A, S, D: move. Space: up. Left button: a small machine gun. The user first wanted a gun, thus the gun replaces the grenades.
- Hold the right button for 1 second: the drone explodes. The display shows a ring that fills. Shift: it flies back to its start place by itself. The same key cancels this.
- Range: 300 blocks from the player. Signal: full to 200 blocks, then it becomes weaker. Below 25 percent the display flashes red and noise appears. At zero, a screen "Signal lost" shows for 2 seconds and the view ends.
- Charge: 4 minutes of flight. It charges at its start place in 2 minutes. At 20 percent the display gives a warning.
- Its explosion is small: power 2.

### Guided missile

- The operator sits at the launcher, looks for a direction, and fires. The view then changes to the nose of the missile.
- The mouse turns the missile. It turns slowly, and it turns less at a higher speed. The path follows the nose with a delay.
- W and S change the speed between 50 and 120 blocks each second. It cannot stop.
- Fuel: 12 seconds at the middle speed. A higher speed uses more. Without fuel it falls in an arc.
- Its explosion is large: power 6. Its limit for blocks is 80.
- A missile that the player does not steer (right button at the launch) follows its target, as now.
- Missiles from jets and helicopters lock a target. They have no remote view, because the pilot must fly.

### Carrier

- The deck is ground for aircraft. A plane starts from it and lands on it, also while the ship moves. The speed of the ship is added.
- A catapult on the ship gives a plane its takeoff speed. A cable stops a plane that lands on the rear part of the deck.
- Each plane has its own parking place. The carrier holds 6 planes, and the jet carrier 8 planes and 4 helicopters, as in the data.
- Planes on the deck get fuel, ammunition and repair from the stores of the ship.
- The royal screen gets the section "Air": each aircraft with its home, state, fuel and ammunition, and the orders strike, patrol, escort and return. The player selects a target on the map. The section works for airfields and for carriers.
- If the carrier sinks, planes in the air go to the nearest airfield of the kingdom.
- This replaces decision 4 of ADR 0101. A new ADR records it.

## Limits

- The server decides hits, damage, reload, fuel, signal and prices.
- Each new packet has a rate limit and a check.
- Old worlds load. New fields are optional.
- A vehicle that stands still costs almost nothing in a tick. The collision boxes and the block damage get a load test.
- No comments in code. Decisions go into ADRs.

## Check of all vehicles

The agent makes a table in `docs/craft-test-report.md`: one row for the drone and one for each unit type with seats. The columns are barrel, impact marker, reload, sound, collision, weight, seats, camera and crash. A cell is correct, does not apply, or has an issue. Each part of the work fills its columns.

## Order and tests

1. The flight work that is not committed yet is committed first, after its tests pass.
2. The parts 1 to 6 follow in order. Each part has its own plan.
3. Each error gets a test that fails before the correction. Formulas have unit tests. Fire, damage, repair, seats and carrier have game tests.
4. After each part, the agent starts the game and gives the user a short test list. The work on the next part continues.

## Decisions of the agent

The user did not specify these points: all numbers, the crush of weak blocks, the server option for block damage, the price of wall parts, the 5 minutes for block damage, the keys, the faster reload with a loader, the catapult and cable of the carrier, and that missiles of aircraft have no remote view.
