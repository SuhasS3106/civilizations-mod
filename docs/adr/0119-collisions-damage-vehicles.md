# 0119: Collisions damage vehicles

Date: 2026-12-29. Status: accepted.

## Context

Vehicles pushed each other apart, but a hit did no damage. Aircraft went through all other vehicles. An empty aircraft exploded when it hit the ground, but an aircraft with a player as the pilot did not. Thus, a pilot could fly into a hill and nothing occurred.

## Decision

- **Damage from speed and mass.** The part of the body health that a vehicle loses is `(speed / 1.2 × mass of the other / own mass)²`, with a maximum of all its health. The speed is in blocks for each tick, and it is only the speed at which the two vehicles come together. Two equal vehicles lose the same. Armour does not change it.
- **Soft bumps are free.** A hit below 0.2 blocks for each tick (4 blocks for each second) does no damage. Vehicles that drive in a column or side by side do not hit.
- **One hit for each contact.** Vehicles that stay together do not lose more health. They must be apart for 10 ticks before a new hit counts.
- **A player must be the driver of one of the two vehicles.** An aircraft that falls without a pilot also counts. Two vehicles of the computer never damage each other.
- **Kingdom and peace do not matter.** A hit damages the two vehicles, also in the same kingdom.
- **Pilots crash.** An aircraft with a pilot uses the rule of an empty aircraft (`Crash`): it explodes when it hits a wall, or when it comes down on the ground at 0.35 blocks for each tick or more. Drones do not use this rule.
- **Aircraft stop at vehicles.** The client of the pilot stops an aircraft that goes deeper into another vehicle. It can go back out. An aircraft on the deck of a carrier does not hit the carrier.
- **The server decides.** The server calculates the speed from the places of the last 5 ticks, because the client of the driver has already slowed the vehicle when the server sees the contact.

## Other options

- **Damage between vehicles of the computer.** Their steering is not exact, and aircraft of the computer fly through each other. They would destroy their own side. Also, far battles would no longer predict near battles (ADR 0070).
- **Damage with armour thresholds.** A threshold is for shells. The mass already protects a heavy vehicle.

## Consequences

- A battle tank at full speed destroys more than half of a parked truck and loses less than 10%.
- The wings of an aircraft do not collide. Only a body with a width of 2 blocks collides, as before.
- A hit against blocks does no damage to ground vehicles and ships.
- A player who rams a vehicle in peace pays no reputation.
- A changed client can fly through a vehicle, but the server still gives the damage.
