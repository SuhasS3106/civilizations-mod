# 0082. An army crosses the sea in one march

Date: 2026-12-25. Status: accepted.

## Context

An army must go to a place that has no route on land. It must walk to a ship, sail, land and walk again. A new state machine for this would repeat the rules of the march.

## Decision

- Each leg of a `March` has a way: `land`, `boat` or `ship`. An old save has no way, and that means `land`.
- `SeaMarch` joins a land route to a beach near the ship, a boat leg to the ship, the sea route, a boat leg to a beach near the target, and a land route. It tries up to 8 beaches at each end.
- An army on a `boat` or `ship` leg is aboard. Its soldiers have no bodies, it starts no battle, and it cannot stop or get a new march.
- A ship moves only on a `ship` leg. It thus stays in deep water while the soldiers go to the beach.
- `Voyages` selects the ships: they are within 512 blocks, have sufficient sailors in this army, and have sufficient room. The room is `carries` in the unit file. A soldier needs 1 place, and a ram, a catapult or a wagon needs 8.
- `/civ army march` uses the sea only when there is no route on land. `/civ army sail` always uses the sea.
- A building with `waterside` in its file, such as the dock, takes its height from the water in front of it. The water must be open and deep enough up to 21 blocks from the front. Empty places of the template below the street are filled, because the template of the dock has its entrance below the water line.
- A new ship starts in the water in front of its dock.

## Consequences

- A ship of any era needs only data and a model.
- There are no battles at sea.
- If all ships of an army are lost at sea, the soldiers continue at walking speed as if in boats.
- Kings do not attack over the sea, because their route planner knows only land.
