# 0118: Bullets damage vehicles, and players see the health

Date: 2026-12-29. Status: accepted.

## Context

Each vehicle had health for its body, engine and gun, but the game did not show it. A hit below the armour threshold did nothing, and thus most guns did nothing to a tank. A player could damage the vehicle of a kingdom only in a war. Also, the total of a burst (`BulletTotals`) went to a random part each time.

## Decision

- **Every bullet of a player counts.** A bullet below the armour threshold does a share of its damage: damage divided by threshold, and at least 25%. The armour then decreases it. A stronger bullet always does more.
- **Body and rear.** A bullet of a player hits the body of the vehicle. A bullet from behind uses the lower threshold of the rear, if the data gives one.
- **No protection time.** Each bullet counts alone. The 10 ticks of protection stay for shells and for soldiers of the computer.
- **Who.** A player damages all vehicles that are not of the own kingdom, also in peace. The computer still damages only its enemies. Nobody damages the vehicle that they are in.
- **The server decides.** The client never sends a hit or a damage value. The server moves the bullet, tests the hit and changes the health.
- **Delay of the connection.** A player sees a vehicle at an old place. The server tests the bullet of a player against the place 3 ticks earlier, plus the ping, with a maximum of 10 ticks.
- **Messages.** The entity data has the health of the three parts, and the game sends it only when it changes. The shooter gets at most one hit message in each tick.
- **Display.** A bar shows above a vehicle when the player looks at it or hits it. People in a vehicle always see its health. A hit shows a marker and makes a sound.
- **Broken parts.** A shell no longer hits a part that is already broken.

## Other options

- **Bullets damage only soft vehicles.** This is simpler, but a player with a usual gun can then do nothing to a tank. The author did not choose it.
- **The client reports its hits.** This feels good with a slow connection, but a changed client could report false hits.

## Consequences

- Soldiers of the computer keep the old rule. Thus, far battles still predict near battles (ADR 0070).
- With a slow connection, a bullet can hit a vehicle that has just gone behind a wall on the screen of its driver. The limit of 10 ticks keeps this small.
- The bullets of players use the usual boxes of vehicles. These boxes do not turn, and thus a hit near a corner is not exact.
- A player who damages a vehicle in peace pays no reputation.
