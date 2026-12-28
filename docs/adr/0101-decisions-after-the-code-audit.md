# 0101. Decisions after the code audit

Date: 2026-12-27. Status: accepted.

## Context

The code audit of 2026-12-27 found places where the correct behaviour was a decision of the user. The user made these decisions.

## Decision

1. **Cancelled rail line.** The town that paid gets all crowns back if no track of the line is built. If a part is built, it gets nothing.
2. **Missed peace payment.** A payment is missed when the capital of the giver does not have the full amount on that day. The mod still sends the goods that are there. Both kingdoms get a message. The giver has 3 days (`Peace.DAYS_TO_PAY`). One full daily payment closes the matter. If there is no full payment, the war starts again, and the giver is the kingdom that broke the peace. A full stockpile of the receiver is not a missed payment. NPC kings follow the same rule.
3. **Council members.** The rulers and all players with an appointment are members. `Members.isMember`, `Members.players` and `Roles.kingdomOf` answer the question "is this player of the kingdom". Members count at the town hall clock, and they get the messages of the ruler. `Rights` stays separate: a member who drives a train or puts a gate needs the right for it.
4. **Aircraft on a carrier.** [ADR 0112](0112-carrier-operations.md) replaces this decision. The old decision was: No mission starts from a carrier. The order is refused before fuel or ammunition is used. An aircraft on a deck whose settlement has no airfield for it goes to the nearest airfield of its kingdom.
5. **Battle reports.** At the end of a battle, each kingdom with a player as its ruler gets a report. In a report, side 0 is the kingdom that reads it, and side 1 is the enemy. The section "War Plans" shows the last 20 reports.
6. **Annexation.** It is removed. No command, no screen and no payload used it.
7. **Goods that come back.** Refunds and the metal of wrecks go into the stockpile also when it is full. `Stockpile.giveBack` does this. The stockpile then holds more than its capacity, and it accepts no new goods until there is room.

## Consequences

- Old saves load. The new fields of a tribute and of a battle report are optional. The mod ignores the old number of annexations.
- An army of a player kingdom has no automatic commander while a member who can order that army is online.
- The dead of a battle are counted for the kingdom that owns their home settlement at the end of the battle. If the settlement changes its owner during the battle, the two numbers can be wrong. Their sum is correct.
