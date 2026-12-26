# Multiplayer Load Report

Measurements from `ManyPlayersBench` and `ManyPlayersCheck` on 2026-12-26. No optimisation changes were applied in this task.

## Scenario

- 8 fake players (`bench-player`) in 4 player kingdoms (2 players per kingdom), with 2 players opening the Realm view.
- 20 NPC kingdoms from bench setup, plus worldgen settlements activated near the players during the run.
- 2 near battles of 200 soldiers each (`100` vs `100`), 2,000 blocks apart.
- 10 far battles (`40` vs `40` each) across the NPC kingdoms.
- 100 warmup ticks, 600 peace ticks (no battles), then 5 battle runs of 6,000 ticks each.

## Summary

| Metric | Measured | Limit | Status |
| --- | --- | --- | --- |
| Mod tick p50 (5-run mean) | `1.106 ms` | — | — |
| Mod tick p95 (worst run) | `19.783 ms` | `< 16.7 ms` | Above limit |
| Mod tick maximum | `299.045 ms` | `< 100.0 ms` | Above limit |
| Network in battle (5-run mean) | `1.50 kB/player/s` | `< 60.0 kB/s` | Within limit |
| Network in peace (600 ticks) | `64.91 kB/player/s` | `< 5.0 kB/s` | Above limit |
| Compressed save size (`CivWorldState`) | `1,202,687 bytes` | — | — |

## Per-Run Battle Measurements

| Run (6,000 ticks) | Mod p50 | Mod p95 | Mod max | Battle network |
| --- | --- | --- | --- | --- |
| Run 1 | `1.249 ms` | `15.091 ms` | `76.017 ms` | `2.09 kB/player/s` |
| Run 2 | `1.145 ms` | `19.062 ms` | `57.708 ms` | `1.67 kB/player/s` |
| Run 3 | `0.832 ms` | `17.840 ms` | `66.162 ms` | `1.40 kB/player/s` |
| Run 4 | `1.194 ms` | `18.649 ms` | `299.045 ms` | `1.59 kB/player/s` |
| Run 5 | `1.109 ms` | `19.783 ms` | `58.214 ms` | `0.76 kB/player/s` |

## Items Above Limit

1. **Mod tick p95 (`19.783 ms` vs `16.7 ms` limit):** Exceeded the limit in Runs 2 to 5 (`17.840 ms` to `19.783 ms`).
2. **Mod tick maximum (`299.045 ms` vs `100.0 ms` limit):** Spiked in Run 4 around the daily simulation tick (`24,000` ticks). Runs 1, 2, 3, and 5 stayed below `100.0 ms`.
3. **Peace network traffic (`64.91 kB/player/s` vs `5.0 kB/s` limit):** Measured over ticks `100..700` right after 8 fake players logged in, so initial chunk-batch streaming, `TerrainTiles`, and full `RealmDelta` sync dominated that 30-second window.
4. **Spatial search check (`EncountersTest.armiesAreFoundByCell`):** Passed `< 0.5 ms` per search across 200 armies in 40 kingdoms and matched the linear scan.
