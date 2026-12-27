# Pilot flight: design

Date: 2026-12-27. Status: accepted by the user.

## Why

The jet model is good. The flight, the camera and the display are bad. The user wants flight that feels like a combat game, with the feel of the mod Do a Barrel Roll.

These are the causes in the code:

- The mouse turns the head of the player. The aircraft then follows the head at a fixed rate, one time in each tick.
- The bank is only for show. The pitch stops at 60 degrees. A climb or a dive does not change the speed.
- On the ground above the minimum speed, a look of more than approximately 30 degrees down sets the speed to 0. A step of one block does the same.
- Immediately after takeoff, the landing help can set the power to 0.
- The pilot stays upright when the aircraft rolls.

## Goals

- The player flies each aircraft directly with the mouse, with full loops and rolls.
- Takeoff is easy.
- The jets have a booster on Shift.
- The view and the display help the player to fight.

## Not goals

- Aircraft of the computer keep `WingMovement`. Their missions do not change.
- The models do not change.
- Helicopters, balloons, drones, vehicles and ships do not change.
- The mod does not simulate stalls, spins or damage from high acceleration.

## Approaches

| Approach | For | Against |
|---|---|---|
| **1. New flight code for pilots (selected)** | It gives the correct feel. Missions stay safe. | It is the most work. There are two flight models. |
| 2. Repair the current flight | It is fast. | The aircraft still follows the head. |
| 3. Use the mod Do a Barrel Roll | Its feel is known. | It works on the view of the player, not on an aircraft. Each player must install it. |

Do a Barrel Roll has the licence GPL-3.0. This mod is "All Rights Reserved". Do not copy or translate its code. Write the mathematics from the behaviour in this document.

## Controls

These controls apply only while the player flies an aircraft with wings.

| Input | Action |
|---|---|
| Mouse left and right | Roll |
| Mouse up and down | Pitch |
| A and D | Yaw with the rudder. On the ground: steer |
| W and S | More and less throttle |
| Shift (hold) | Booster, jets only |
| Space (hold) | Air brake. On the ground: wheel brake |
| Left button (hold) | Gun, or bombs if there is no gun |
| Right button | Missile or bomb |
| X | Flares |
| V | Change between the cockpit and the chase view |
| Left Alt (hold) | Look around. The aircraft continues on its path |
| G (hold for 0.5 seconds) | Leave the aircraft |

- Shift does not remove the pilot from an aircraft. The display shows the exit key for some seconds after the player enters.
- The new keys are in the Controls screen. Mouse up moves the nose up, the same as in Do a Barrel Roll. The invert option of Minecraft reverses it.

## Flight

- The aircraft keeps its own rotation as a full 3D rotation. The mouse turns the aircraft around its own axes. Thus "up" is always the up of the aircraft.
- The client reads the mouse in each frame, with light smoothing. The physics run in each tick.
- Each aircraft has a maximum roll rate and pitch rate. Fast and heavy aircraft turn less. The input increases and decreases smoothly.
- A bank also turns the nose slowly to the side of the bank.
- The path follows the nose with a small delay. This gives the aircraft weight.
- A climb and a hard turn decrease the speed. A dive increases it, to a maximum of 1.2 times the normal maximum.
- Below the minimum speed in the air, the nose falls slowly until the speed is sufficient. The player keeps control.

First values, to adjust after the playtest:

| Value | Jets | Propeller aircraft |
|---|---|---|
| Maximum speed | 40 blocks each second | From the unit data |
| Maximum speed with the booster | 64 blocks each second | No booster |
| Roll rate | 200 degrees each second | 120 degrees each second |
| Pitch rate | 75 degrees each second | 60 degrees each second |
| Takeoff run | 40 blocks | 30 blocks |

The jet bomber and the transport aircraft use 60 percent of the roll rate and the pitch rate.

## Booster

- The booster works while the player holds Shift, if there is fuel. It has no other limit.
- It gives three times the acceleration, and it sets the throttle to 100 percent.
- It uses four times the fuel for each block.
- It also works on the ground, for a shorter takeoff.
- When the player releases Shift, the speed decreases smoothly to the normal maximum.
- The flame becomes longer, the sound becomes louder, the view becomes wider, and the camera shakes a little.

## Ground

- Below the takeoff speed, the mouse moves only the view. A and D steer.
- At the takeoff speed, the display shows "Pull up". The player moves the mouse up to lift off.
- The nose cannot go below the horizon on the ground. A look down has no effect on the speed.
- The wheels roll over steps of one block. A higher step stops the aircraft.
- The landing help never changes the throttle of a player.
- A soft touch on the ground is a landing. A hit with a high vertical speed or into a wall damages the aircraft in proportion to the speed. A very hard hit destroys it, and the pilot gets damage.

## Land that is not loaded

The current code takes control and flies circles. For a pilot, the booster stops first and the speed decreases to the minimum. The aircraft turns away by itself only if the next chunk is missing. The display shows "Waiting for the world".

## Camera and pilot

- The chase view is the first view when the player enters. The cockpit is the second view.
- In the chase view, the camera follows the rotation and the roll of the aircraft with a short delay. It does not go through blocks.
- The pilot and the item in the hand are invisible in the chase view, for all players who look at the aircraft.
- In the cockpit, the view is fixed to the aircraft and rolls with it. The eye is above the middle of the aircraft. The model of the own aircraft is invisible in this view.
- The view becomes up to 15 degrees wider with the speed. The FOV effects option of Minecraft controls this and the shake.

## Display

The display replaces the text line above the hotbar.

- Speed, height, throttle, fuel and booster.
- Rounds of the gun, missiles or bombs, and flares.
- A marker for the direction of the nose, in the two views. The guns fire at this marker.
- For bombs: a marker for the place of the hit.
- For missiles: a box around the target. A tone and a red box show a lock.
- A warning with a direction when a missile follows the aircraft.
- Health of the aircraft.

## Flares

- Each jet has 6 flares. A flare gives a missile that follows the aircraft a high probability to lose it.
- Flares become full again when the aircraft gets ammunition.
- Aircraft of the computer keep the current decoy probability.

## Effects

- The length of the flame follows the throttle.
- The engine sound follows the throttle and the distance. It uses sounds of Minecraft.
- Thin trails come from the ends of the wings in hard turns.

## Network and server

- The client calculates its own flight. It sends the position, the rotation, the speed and the booster state in each tick.
- The server checks the distance, the speed, the acceleration and the rotation against the limits of the aircraft, including the booster. It refuses movement that is not possible.
- The server calculates fuel, ammunition, hits, crashes and flares.
- Movement and fire have separate rate limits. The limit for movement permits short groups of packets. This prevents the backward jumps.
- Other players see a smooth rotation, also in loops.

## Order of work

1. **Feel:** flight, booster, ground, camera, invisible pilot, nose marker, exit key, server checks. The user then tests the feel.
2. **Fight:** the full display, missile lock, warning, flares, crashes.
3. **Effects:** flame, sound, trails, shake.

## Tests

- Unit tests for the flight: a full loop, a full roll, a level turn, dive and climb speed, booster speed and fuel, takeoff distance, steps of one block, and a look down on the ground.
- Unit tests for the server checks: they accept each step of the flight model, and refuse a jump in position.
- Game tests: a pilot takes off, fires, leaves with the exit key, and does not leave with Shift. The mission tests of the computer aircraft stay unchanged and pass.
- The user tests the feel in the game.

## Decisions of the agent

The user did not specify these points: the exit key G, the flare key X, the look-around key, the chase view as the first view, no overheating of the booster, no booster for propeller aircraft, crash damage, and all numbers.
