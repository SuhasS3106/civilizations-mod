# 0092. An army behind a sea wall lands at a free coast

Date: 2026-12-27. Status: accepted. It replaces one part of ADR 0083: the wait without a time limit.

## Context

A player can close a sea route with a wall. An army at sea waited until the wall was gone. The author decided on 2026-12-26 that the army must not wait without a time limit.

## Decision

`SeaMarch.aroundOrLand` looks for a way in this order:

1. A sea route around the wall to the same coast.
2. A coast near the ship with a land route to the target.
3. A coast near the target with a land route to the target.
4. A coast near the home settlement of the army with a land route to that settlement.

The search runs in the background, as before. The army waits only while it runs.

## Consequences

- An army that cannot get to its target goes home.
- An army without a home settlement uses its target as its home.
- An army that a wall closes in on all sides, with no coast that has a land route, still waits until the wall is gone.
