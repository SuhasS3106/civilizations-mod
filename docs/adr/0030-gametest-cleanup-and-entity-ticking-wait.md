# 0030 Game test cleanup and entity-ticking wait

## Context

In full game-test runs, `BehaviourGameTest` tests failed when chunks outside the structure box were not entity ticking yet, or when a clock jump across midnight triggered `Simulation.refreshRadius` and overwrote `buildRadius` from `4` to `64`. Failed behaviour tests did not remove their villages from `CivWorldState`, so leaked radius-64 villages captured nearby `ReputationGameTest` bells and collided on IDs with `GrowthCommandsGameTest`.

## Decision

- `TestVillages` forces a 1-chunk margin around the test floor and provides `assertEntityTicking`, which `BehaviourGameTest` waits on via `GameTestSequence` before it spawns entities or starts delays.
- `BehaviourGameTest` pauses `SimClock` while the test runs and syncs and restores it on finish, so `setTimeOfDay` changes the overworld clock without triggering a simulated day step.
- `TestCleanup` hooks into `GameTestInfo.finish` through `LogTestLifecycleMixin` and `GameTestHelperAccessor` so test villages, entities and clock state always clean up on pass, failure or timeout.
- `GrowthCommandsGameTest` (`9501`–`9505`) and `RailBuildersGameTest` (`9511`) use village IDs that do not overlap `BehaviourGameTest` (`9401`–`9407`).

## Consequences

- Behaviour tests wait only until their arena chunks become entity ticking, and do not leak villages or clobber `buildRadius`.
- Any test can register deterministic teardown via `TestCleanup.onFinish`.
