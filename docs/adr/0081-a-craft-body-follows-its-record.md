# 0081. The body of a craft follows its record until a player steers it

Date: 2026-12-25. Status: accepted.

## Context

The simulation moves each ram, catapult, wagon and ship, also far from all players. Near a player, the craft needs an entity that a player can see, hit and steer. Two parts of the code must not move the same craft at the same time.

## Decision

- `CraftBodies` makes an entity for each craft record in an active chunk and removes it when the record or the chunk goes away. The entity is never saved.
- Without a player at the wheel, the record is the truth. `Glide` moves the entity to the record. If the distance is more than 24 blocks, the entity goes there immediately.
- With a player at the wheel, `Craft.steered` is true. The entity is then the truth, and `CraftLife` does not move the record.
- Only a member of the kingdom can board. `CraftHits` gives damage to the parts of the record, not to the entity.
- A towed craft follows its driver at the length of a rope.
- A weapon with a short reach hits only gates. A weapon with a long reach throws a stone, but not when a friend is near the target.
- The rations of a wagon are a number in the unit file. An army that loses its wagon loses that food.

## Consequences

- New craft need a unit file, a model and one line in `CraftLook`, but no new rules.
- The soldiers of the crew walk beside the craft. They do not sit in it.
- When a player steers a craft away from its squad, the squad does not follow. See `docs/issues.md`.
