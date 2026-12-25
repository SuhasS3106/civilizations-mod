# 0078. An upgrade keeps the entrance

Date: 2026-12-25. Status: accepted.

## Context

The structures become larger with each level. An upgrade kept the corner of the building, so the front moved towards the street and covered it. The library goes from 17 × 15 to 33 × 30. Without a rule, an NPC king could not upgrade it.

This is step 1 of `docs/superpowers/specs/2026-12-24-larger-settlements-design.md`.

## Decision

- `ConstructionOrders.upgradeOrigin` puts the entrance of the next level at the place of the old entrance. The building grows backwards and to the sides. The height does not change.
- A train station keeps its corner, because its tracks are connected to it. A town square keeps its centre.
- A building that the king wants gets a site with sufficient room for its largest level. If there is no such site, `SiteSearch.findWithRoom` tries the next smaller level.

## Consequences

- A building that has a street at its entrance can get all its levels with no new street.
- A higher level is wider on the two sides. A building that is very near the town centre or a neighbour can thus be refused, where the old rule accepted it.
- The room is not reserved. A house can use it later. Lots (step 2 of the design) correct this.
- A player selects the site. The game does not show the room that the higher levels need.
