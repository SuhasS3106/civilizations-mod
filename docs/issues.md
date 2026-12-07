# Issues

Open items from the final review of plan 1 (simulation core). Fix them in the plan that touches the code.

- **Reputation decay** moves 1 point for each call and `Village` has no last-contact field. Decay by `max(0, days − reputationDecayDays)` in one call, and store the last contact. (plan 2)
- **Nitwit traders:** a nitwit with a TRADER override earns the trade levy. Spec 5.7 says nitwits cannot be traders. Validate overrides in `JobAssigner`. (plan 2 or 4)
- **Stockpile base capacity** starts from `SimConfig.defaults()` in `Village`, not the loaded config, until the first building completes. Set it from the config at the crowning. (plan 2)
- **Food is not data-driven:** `DailyStep` counts a hardcoded wheat field id. `Effects.foodPerDay` and `Effects.jobSlots` are not used. Drive food from building effects. (plan 2)
- **Equivalence tests** do not cover approval events, strikes or emigration under fast-forward. Add a low-approval village to `SimulationTest`.
- **Sleeping and dawn:** `Simulation` runs the daily step when game time `% 24000 == 0`. In Minecraft, sleeping advances day time, not game time. Plan 2 must feed `Simulation.advance` a clock that includes slept nights (spec 5.5).
