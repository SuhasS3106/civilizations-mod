# Review log

One line for each reviewed commit: short SHA, subject, verdict.

- 70f3064 test(construction): stabilise executor game tests, add manual checklist. Clean. Note: forced chunks of remote fixtures now stay forced for the run (accepted, stops a flake when two remote areas share a chunk). `tickAlone` uses fully qualified `java.util` names in place of imports (nit).
- 509f205 feat(sim): homes, child growth, arrivals, raid event, nitwit trader rule (citizens T1). Clean. Matches the T1 interfaces. `childGrowthDays` is not used yet; T5 `prepare` uses it. Children in old saves have `childDaysLeft` 0 and become adults at the next day (accepted).
- ad2c06e feat(sim): near work claims with in-order apply and grace window (citizens T2). Clean. Matches the T2 interfaces and tests. Watch in T7: the claims do not shrink when the backlog shrinks by another path (`finishJob`, far apply), so `ready` can exceed the backlog size; the caller must clamp it. `reached` marks every claim of a citizen, so the caller must not pass a builder with a claim as idle. Nit: fully qualified `java.util.stream.Collectors`.

