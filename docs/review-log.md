# Review log

One line for each reviewed commit: short SHA, subject, verdict.

- 70f3064 test(construction): stabilise executor game tests, add manual checklist. Clean. Note: forced chunks of remote fixtures now stay forced for the run (accepted, stops a flake when two remote areas share a chunk). `tickAlone` uses fully qualified `java.util` names in place of imports (nit).
- 509f205 feat(sim): homes, child growth, arrivals, raid event, nitwit trader rule (citizens T1). Clean. Matches the T1 interfaces. `childGrowthDays` is not used yet; T5 `prepare` uses it. Children in old saves have `childDaysLeft` 0 and become adults at the next day (accepted).
- ad2c06e feat(sim): near work claims with in-order apply and grace window (citizens T2). Clean. Matches the T2 interfaces and tests. Watch in T7: the claims do not shrink when the backlog shrinks by another path (`finishJob`, far apply), so `ready` can exceed the backlog size; the caller must clamp it. `reached` marks every claim of a citizen, so the caller must not pass a builder with a claim as idle. Nit: fully qualified `java.util.stream.Collectors`.
- 4f27909 feat(citizen): citizen entity with vanilla look, trade gate and trade data (citizens T3). 2 defects sent: (1) `show` resets the trader level from the stale record on each call, so a vanilla level-up is lost, and it parses SNBT on each call; (2) an unknown variant or profession id throws in `show`. Watch in T4: encode the trader data before `show` changes the job, or trades since the last sync are lost. `getOffers` does not load from the record when the field is null (spec deviation; no reachable case found).
- 839b917 fix(citizen): keep trader level across show and fall back on unknown ids. Clean. Closes both 4f27909 defects, with a game test for each. It also adds the restock day field that T4 needs.
- 1050f41 feat(citizen): body registry with respawn, sync and death (citizens T4). 1 defect sent: `syncBodies` calls `show` before `storeTrade`, and `storeTrade` needs `record.job == TRADER`, so a job change from TRADER loses the trades of the last sync interval (also on unload). Otherwise matches T4. `missingTicks` keeps keys of removed records (small, bounded).
- 83ccce3 fix(citizen): store trade data before a job change hides the offers. Clean. Closes the 1050f41 defect, with a game test.

