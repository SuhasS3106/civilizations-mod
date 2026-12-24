# 0068. An unknown military id does not stop a load

Date: 2026-12-24. Status: accepted.

## Context

Units, weapons, orders and eras are data files. A data pack can add them, and a player can remove the pack later. A world then contains ids that no file has. The save of the mod is strict: one wrong value stops the load, because a partial load loses data.

## Decision

- The codec reads the id of a unit and of an order as a text. It does not look into the data files.
- After the load, and after `/reload`, `UnknownTypes.replace` compares the records with the data files.
- An unknown order becomes `hold` at the same target. The report of the squad shows the reason.
- A squad with an unknown unit becomes inactive. Its citizens go home and work again. The squad stays in the save.
- An unknown behaviour, movement or body does not change the save. The unit loads and holds.
- A unit file with an unknown weapon is not loaded. The log shows an error.
- All other values stay strict. For example, a health of 1.5 stops the load.
- The save has no numbers from the data files. Health is a part of the maximum, from 0 to 1. Thus, a change of a data file applies to existing soldiers.

## Consequences

- When the player adds the pack again, the squad does not get its citizens back.
- `CombatValues` of a soldier is not in the save and not in `equals`. The mod calculates it after the load.
