# 0072. A soldier body follows the record

Date: 2026-12-24. Status: accepted. This changes ADR 0007 for soldiers. ADR 0033 uses the same idea for trains.

## Context

A soldier fights far from all players as numbers, and near a player as a body. A battle can change between the two many times. Health, protection time and ammunition must not change because of this. A soldier must never fight two times at the same moment.

## Decision

- The record `Soldier` in the simulation is the truth. A `SoldierBody` is only its picture in the world.
- A new body reads health, protection time, last damage and attack time from the record. After that, the body writes each change back in each tick. A hit and a death go into the record at once.
- Only values that changed are written. A change from far to near and back without time between changes nothing.
- The world does not save soldier bodies. The simulation makes them again after a load.
- The removal of a body is not a death. Only the death event of Minecraft is a death.
- A soldier of an army has no citizen body. A guard at home stays a citizen. A guard in a near battle gets a soldier body and has no citizen body in that time.
- A battle is either near or far. The far step does not touch a near battle, and a far battle has no bodies.

## Consequences

- A crash or a restart can lose a maximum of the time since the last save, the same as for all other data.
- A soldier body has no data that the record does not have. Arrows in the body and potion effects are lost when the battle becomes far.
- Other code must not discard a soldier body to kill a soldier. It must do damage or use `Losses.die`.
- A second mod that changes the health of a soldier body works, because the body writes the result.
