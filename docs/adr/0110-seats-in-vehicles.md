# ADR 0110: Seats in vehicles

Date: 2026-12-27
Status: Accepted

## Context

Earlier code allowed only one player per vehicle and treated the first passenger as the driver. Multi-seat vehicles such as tanks, ships, bombers and artillery could not split driving, gunnery, loading and lookout work between players and NPC soldiers.

## Decision

1. **Seat plan in simulation (`SeatPlan`, `SeatRequests`).** Each vehicle keeps an ordered list of seat roles from `civ_unit/*.json`. Each seat holds `Nobody`, `Npc`, or `Human`. A player enters the first empty seat, or takes a seat from an NPC soldier. Moving into an NPC seat swaps the player and the soldier immediately. Moving into another player's seat sends a request that lasts 200 ticks with a 100-tick pause between requests.
2. **Authoritative seats on `CraftBody` (`CraftSeats`).** `CraftBody` syncs `SEAT_IDS` (`role=entityId`) so client and server agree on who sits in `"driver"` and every other seat. Only the player in `"driver"` can steer. Saved world data stores only NPC crew in `Craft.crew`; players are never saved in seats.
3. **Keys, HUD and packets (`SeatPayloads`, `SeatChanges`, `SeatKeys`, `SeatHud`).** Ctrl+1..9 selects a seat without changing the hotbar; B selects the next seat; Y and N answer a swap request. The server rate-limits seat packets and sends `SeatList` only when the seat state changes.
4. **Seat work (`SeatWork`, `Binoculars`).** A solo driver controls all weapons. When a player sits in a gunner seat, the gunner gets the main gun and the driver keeps the hull machine gun. If the gunner is an NPC and the player only drives, the NPC selects targets and fires after the player did not fire for 3 seconds. A shot of the player stops this for 3 seconds. Aircraft do not do this. A loader reduces reload time by 25 percent only while a player is in the crew, so NPC-only battles do not change. Sailors, spotters and guards use 8x binoculars (`GunnerView` zoom + `gun_scope.png`). When a player leaves `"driver"` to an NPC, ground vehicles keep their squad order or stop without one, and airborne aircraft circle without a mission.
5. **Seat positions (`SeatPlaces`, `craft_seats.json`).** Each unit model defines local seat coordinates, yaw, pose (`SITS`, `STANDS`, `LIES`) and `inside` flag. `CraftBody.positionRider` places each passenger at their seat. `HiddenPilotMixin` hides riders in `inside` seats from outside view.

## Consequences

- Multiple players can crew one vehicle at the same time and trade seats with NPCs or with each other.
- NPC-only battle balance stays unchanged because the loader bonus applies only when a player is in the crew.
- Closed vehicle models have no interior cutouts yet; their seats are marked `inside` and logged in `docs/issues.md`.
