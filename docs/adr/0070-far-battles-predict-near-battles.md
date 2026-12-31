# 0070. The far battle predicts the near battle

Date: 2026-12-24. Status: accepted.

## Context

Near a player, soldiers fight with normal Minecraft hits. Far from players there are no bodies and no loaded chunks. The two results must be similar.

## Decision

- The near battle is the truth. If the two are different, the far battle changes.
- `HitRules` has the exact formulas of Minecraft for shield, protection time, armour and enchantments. The game test `twoHundredCombinationsAgree` compares it with Minecraft in each run.
- The numbers that come from movement are in `civ_calibration/default.json`, for each weapon class and ground. The task `calibrate` makes the hit chances from the attack logs of near battles.
- One step has 20 ticks. A random number comes only from the battle, the step and the soldier. Thus, a save or a large jump does not change the result.
- All data of a battle is in the `Battle` record and in the records of the soldiers.
- The front has a maximum of 240 soldiers for each battle and 320 for the server. The two sides share it in proportion.
- When the battle work of one jump is above the limit of [ADR 0121](0121-battle-work-has-no-clock.md), `Battle.doneStep` stays behind and the next ticks continue.

## Consequences

- A new weapon class needs a calibration. Without one, it uses the nearest known class, and the log shows a warning.
- The first calibration comes from the load test. It has only the distances and hits of a bow in a dense line. The values for contact, shield, gap and closing time are first values. Step 7 must measure them.
