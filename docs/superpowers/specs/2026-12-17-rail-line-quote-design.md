# Rail line quote: plan first, then confirm the cost

## Intent

Today the order card shows a guess: straight-line distance multiplied by the coins for each block. The planner then charges the real cost with no confirmation. The real cost includes curves, earthwork, bridges and cantilevers, so it is different from the guess. If the village cannot pay, the line is deleted and the player sees only a chronicle line.

The player must see the real cost before the village pays. The player then decides to build the line or to discard it.

## Goals

- Planning a line is free.
- When the planner finishes, the line has a quote. The quote shows the real length and the real cost, and the cost is split into its parts.
- The player confirms the quote to pay and start construction, or discards it.
- If the village cannot pay, the quote stays. The player gets a message with the cost and the coins that the village has.

## Non-goals

- No change to the route planner or to the cost formula (`RailOrders.cost`).
- No change to lines that fail. A failed line keeps its reason and its "Try again" button.

## Anti-goals

- The village must never pay for a line that the player did not confirm.
- A quote must never disappear without a message to the rulers.

## Approaches

1. **A new edge status `QUOTED` (selected).** The planner puts the fitted segments, bridges and cost parts on the edge, and sets `QUOTED` in place of `BUILDING`. The edge holds its ground for other planners (`RailClosedCells` already closes every edge that has segments). The edge syncs to clients through the current rail sync, so the planned path can show in the world before payment.
2. **A quote object that is not on the edge.** The quote is kept in a separate map until confirmation. This keeps edge states as they are, but the quoted path does not hold its ground, and the quote needs its own persistence and sync. Rejected: more new parts for no gain.

## Design

### States

`PLANNING` → `QUOTED` → (`Build`) → `BUILDING`, as today.
`QUOTED` → (`Discard` or expiry) → the edge is removed.
`PLANNING` → `FAILED`, as today.

### Quote content

The edge keeps these values while it is `QUOTED`, and they persist:

- length in blocks;
- cost of track, earthwork, bridges and cantilevers, and the total;
- the sim time when the quote was made.

### Expiry

A quote expires one in-game day (`Simulation.DAY_TICKS` of sim time) after the planner makes it. On expiry the server removes the edge and tells the rulers: "The quote for Ashford → Millbrook expired."

### Server messages

- When the quote is ready, the rulers get: "Line Ashford → Millbrook planned: 2,960 coins. Open the Rail panel to build it."
- If the village cannot pay at confirmation, the player gets: "Needs 2,960 coins, the village has 1,800." The edge stays `QUOTED`.

### Rail panel

- The order card does not show the distance-based estimate. Its button is **Plan line**.
- A `QUOTED` row shows the length, the total, and the parts:

  ```
  Ashford → Millbrook   412 blocks · 2,960 coins
     track 1,648 · earthwork 860 · bridges 452
     [Build for 2,960]  [Discard]
  ```

  Parts with a value of zero are not shown. The row also shows the time until the quote expires.

### Network

`LineAction` gets a third action, confirm. Today it carries only `cancel`. The builder decides the encoding, for example an enum in place of the boolean. Discard uses the current cancel action: cancel of a `QUOTED` edge removes the edge, because nothing has been built.

## Left to the builder

- How the cost parts are stored on `RailEdge` and in `RailCodecs`, and how `LineRow` carries them to the client.
- The text of the new translation keys.
- Whether a `QUOTED` edge shows in the world as a ghost. Check it in the game, and record the result.
- Tests: `RailOrdersTest` for quote, confirm, can-not-pay and expiry; a game test for the full plan, quote and build flow.
