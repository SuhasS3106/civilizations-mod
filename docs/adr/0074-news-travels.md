# 0074. News travels as a record

Date: 2026-12-25. Status: accepted.

## Context

A ruler must not know at once what occurs in a far battle. News must take time, and an enemy must be able to stop it. Most messengers are far from all players, where no entity exists.

## Decision

- A `Message` in the simulation is the truth. It has a route, a place on the route and the name of its carrier.
- The simulation moves each message in each step. It loads no chunk.
- The speed comes from the data of the era. The speed 0 means that the news arrives at once.
- A message goes to the ruler, if the ruler is in a settlement of the kingdom. If not, it goes to the capital. It also arrives when it comes within 32 blocks of the ruler.
- If the carrier dies, a second messenger leaves after two times the travel time. If the second one also dies, the news is lost.
- A battle keeps the kingdoms that know about it in `knownTo`. Other rules, such as the sleep rule, read this and not the battle list.

## Consequences

- The body of a messenger is a picture of the record, the same as for soldiers (ADR 0072). It walks to the place of the message. If it is more than 24 blocks away, it appears again at the correct place.
- New code that tells a player about a far event must use `Messages.send`. If it does not, the player knows too early.
- The route does not examine the terrain. A messenger can thus cross water in a straight line.
