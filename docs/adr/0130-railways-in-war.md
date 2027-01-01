# 0130 Railways in war

## Context

A construction obstacle needs a new check of the block. A hit on an open line must also stop a train far from a player. A station belongs to its town. The town that paid for a line can be outside the land that changes hands.

## Decision

Keep each gap as a distance on the first track. Close all tracks at the hit. Stop the front of the train 3 blocks before the hit. A soldier on foot can break track within 2 blocks at the daily siege step. A blast needs an enemy owner. A collision can break friendly track.

At each repair check, keep a gap if a live enemy soldier is within 32 blocks. The simulation decides when the line opens. The work queue removes or replaces the bed in loaded chunks. When a chunk loads, use the same bridge plan to replace missing parts. Leave construction obstacles for the construction service.

When a town changes hands, close the lines of the former kingdom until the land check. Use the territory service for each chunk of the line. While the line is divided, the holder of each chunk controls repairs there. When one kingdom has both stations and all the chunks, open the line if it has no damage. Keep the paying town if it belongs to that kingdom. Otherwise use the first station town.

## Consequences

A save keeps the gaps and the closure. A missing land result keeps the line closed until the next check. A train on a divided line waits where it is. A train before it stops before entry. The client receives the gaps and the closure for movement of armoured trains.
