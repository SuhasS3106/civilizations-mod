# 0084: A camp claims its land

## Context

A camp outside a settlement needs an outpost (ADR 0061). The ruler had to claim the land in the Resources tab first. Then the outpost selected the place of the camp. A ruler who aimed a camp at free resource land got only a refusal. The author decided on 2026-12-25 that one step must be sufficient.

## Decision

- When a ruler puts a camp on free resource land, the order also claims the land. The camp stays exactly where the ruler put it.
- The dirt track goes along the front of the camp. The server moves the centre of the outpost along this track until the camp and the outpost building have space.
- The rules of a claim stay the same: the price, the 4 builders, the distance, and the ground. The ruler does not have to stand on the land, because the ruler can see the place.
- The camp must agree with the land. Forest needs a lumber camp, and rocky land needs a mining camp.
- The settlement pays for the outpost and the camp together. If it cannot pay for both, the order does nothing.
- The preview shows the extra price before the ruler confirms.
- The builders make the track, the outpost and then the camp. The outpost orders its bunkhouse after that.
- The `Claim` button in the Resources tab stays. With it, the outpost selects the place of the camp.

## Consequences

- The camp is complete before the bunkhouse, so the workers have no beds near it at first.
- If a different kingdom gets the land before the outpost is complete, the settlement gets back the price of the outpost, but not the price of the camp. See `docs/issues.md`.
