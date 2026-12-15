# 0036 Doorway passage holds

## Context

Two citizens that move in opposite directions through a 1-wide doorway or corridor push against each other and get stuck. Vanilla path navigation does not coordinate between mobs.

## Decision

`DoorwayTraffic` keeps a hold for each chokepoint.

- A chokepoint is a path node that has a door or a fence gate, or that has a block at each side of the travel direction. A run of chokepoint nodes one after the other (up to 8) is one chokepoint. The key of the chokepoint is its lowest position, so that citizens from both ends use the same key.
- Each server tick, a citizen looks at the next 4 nodes of its path. The first citizen that gets to a free chokepoint holds it. Citizens that move in the same direction follow it without a hold.
- A citizen that meets a chokepoint held in a different direction yields. `YieldAtDoorwayGoal` (priority 1) moves it to a standable block on its own side, 2 or more blocks from the chokepoint, and not on the path of the holder.
- The owner releases a hold when the chokepoint is not on its path and it is more than 1.5 blocks away. A hold also ends 40 ticks after its last refresh, or when its owner dies.
- A citizen yields for a maximum of 100 ticks. Then it ignores holds for 60 ticks, so a holder that stays in a doorway cannot block it forever.

## Consequences

- The goal that the yield interrupts restarts and finds a new path after the yield.
- Narrow places inside buildings (for example between a wall and furniture) can count as chokepoints. This only has an effect when two citizens meet there in different directions.
- Game tests that call `moveTo` on every tick cancel the yield and do not show this behaviour.
