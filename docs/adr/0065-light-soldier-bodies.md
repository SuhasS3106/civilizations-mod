# 0065. A soldier body is a light Mob with no goals

## Context

A battle near a player can have 240 bodies. A citizen body extends `Villager`. It has a brain, goals, trades and a path search. That work is too expensive for 240 bodies. The hits must stay normal Minecraft hits: armour, shields, knockback and the protection time.

## Decision

`SoldierBody` extends `Mob`. Thus, `doHurtTarget`, armour, shields and enchantments are the code of Minecraft.

- It has no goals and no target selector. Other code gives it a place and an attack.
- `walkTo` moves it straight to the place with no path search. It waits for 10 ticks after a knockback.
- It never pushes other entities, so two soldiers do not push each other. Players and creatures push it.
- It is not saved, it uses no portal, and it drops no equipment. The record of the soldier is the truth.
- `SoldierArrow` uses the entity type of the normal arrow, so the client needs no new renderer. It disappears 20 ticks after it lands.

`Mob.serverAiStep` is `final`. It still ticks the empty selectors, the navigation and the controls. The load test measures if this work matters.

## Consequences

- The code that gives places must not give one place to two soldiers.
- A soldier in deep water sinks, because `walkTo` does not swim. Soldiers must get a path that avoids deep water.
- The equipment of a dead soldier is not on the ground. A later rule for captured weapons must add it.
