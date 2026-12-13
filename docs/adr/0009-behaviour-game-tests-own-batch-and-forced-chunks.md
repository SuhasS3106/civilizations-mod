# 0009 Behaviour game tests: own batch and forced chunks

## Context

`BehaviourGameTest` failed on some runs. Two causes were found.

1. The tests set the world clock. The clock is shared. Game tests of one batch run in parallel. One test changed the time for the others.
2. The tests put bodies up to 18 blocks from the structure origin. The structure chunks were loaded, but the chunks beside them were not always entity ticking. A body in such a chunk did not move. The result depended on the world position of the structure.

## Decision

- Each test that sets the clock has its own test environment (an empty `all_of` in `data/civilizations/test_environment/`). A different environment gives a different batch. Batches run one after the other.
- `TestVillages.floor` forces the chunks of the test floor. No test unforces chunks: the runner unforces all chunks at the end of each batch (see `docs/issues.md`, "Full game test run hang: fixed").
- The tests no longer use long `setupTicks` windows.

## Consequences

- Each clock test costs one batch. The test run is a little longer.
- A new test that changes the clock must use its own environment.
- A `ClockTime` environment was tried and rejected. Its teardown restores the clock with a large forward jump. The simulation then catches up for several days and breaks `TimeDriverGameTest`.
