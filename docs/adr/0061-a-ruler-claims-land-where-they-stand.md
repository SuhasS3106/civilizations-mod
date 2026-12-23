# 0061: A ruler claims land where they stand

## Context

The rules for a claim existed, but no order started one. No code made the link that carries goods home. The land search uses terrain, and an order must not load chunks (ADR 0012). A new outpost has no streets, and the site search puts a building only beside a street.

## Decision

- The Resources tab lists the resource lands that the ruler explored and that are free. The ruler must stand on the land to claim it. The server does all checks again when the order arrives.
- The server looks for flat, dry ground at most 24 blocks from the ruler. It charges the settlement only after it finds ground and a site.
- The claim costs 120 crowns and 60 wood. This price includes the outpost building.
- Four builders move to the outpost. They lay a short dirt track, which is the first street, and then they build the outpost.
- A finished outpost orders a bunkhouse and then the camp for its land. The parent settlement pays the usual price for them.
- The link opens when the outpost holds its land. The link is a trail in a straight line. It needs no road blocks.
- The build radius of an outpost is 32 blocks. With 12 blocks, the bunkhouse and the camp do not fit.
- A kingdom cannot claim land that a different kingdom holds, also when that kingdom is not active yet.

## Consequences

- A ruler gets wood or ore from an outpost without a road or a train.
- The builders work and the outpost orders buildings only when its chunks are loaded. The ruler must stay near until the camp is complete. After that, goods move at each distance.
- A trail cannot break. When the "Build road" order exists, a road can replace the trail and be faster.
- On steep land, the ruler must try more than one place. The worldgen check `naturalLandCanBeClaimed` measures this on natural terrain.
