# Rail Line Quote Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Planning a rail line is free. The planner makes a quote with the real cost, and the player builds or discards it. A quote expires after one in-game day.

**Architecture:** A new `EdgeStatus.QUOTED` sits between `PLANNING` and `BUILDING`. `RailOrders.planned` stores a `LineQuote` on the edge and does not pay. A new `RailOrders.confirm` pays and starts construction. `RailOrders.expireQuotes` removes old quotes, and a server tick calls it. `LineAction` gets a verb (resume, cancel, build). The Rail panel shows the quote row with Build and Discard.

**Tech Stack:** Java 21, Fabric (Minecraft), Mojang codecs, owo-ui, JUnit 5, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-17-rail-line-quote-design.md`

## Global Constraints

- No comments in Java code (`CLAUDE.md`). Checkstyle fails the build on them.
- One quote lives for `Simulation.DAY_TICKS` (24000) of sim time (`state.lastTick`).
- The currency word in the UI is "crowns".
- Add `QUOTED` as the **last** constant of `EdgeStatus`, so that the ordinals of the current constants do not change.
- No change to the cost formula: `RailOrders.cost(fit, settings)` must give the same numbers as today.
- Before Task 1, the working tree must be clean. If it is not, stop and ask the user to commit or stash their changes. Several files that this plan changes (for example `RailSection.java`) have uncommitted changes, and the commits of this plan must not include them.
- Unit tests: `./gradlew test`. Game tests: `./gradlew runGameTest -PgameTestFilter=<Class>`. Full check: `./gradlew check`.

## Review Focus

1. **The player confirms twice fast** (double click, or two rulers). Expected: the village pays once, and the second confirm fails because the line is not quoted. Test: `confirmTwicePaysOnce` in Task 1.
2. **The server restarts while a line is quoted.** Expected: the quote and its age persist, and it expires on time. Test: `quotedEdgeRoundTrips` in Task 1.
3. **A quote expires while the panel is open, and the player then presses Build.** Expected: a clean failure message, no payment, no crash. Test: `buildOnAMissingLineFails` in Task 2.
4. **The treasury drops between the quote and the confirm.** Expected: the "Needs N crowns, the village has M" message, and the quote stays. Test: `cannotPayKeepsTheQuote` in Task 1.
5. **A plan result arrives for a line that the player discarded during planning.** Expected: it is ignored, as today. Covered by the existing game test `lateResultIsIgnored`. Keep it green.

---

### Task 1: Quote state in the simulation

**Files:**
- Create: `src/main/java/io/github/suhass3106/civilizations/sim/rail/LineQuote.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/sim/rail/EdgeStatus.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/sim/rail/RailEdge.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/sim/rail/RailOrders.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/persist/RailCodecs.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/sim/rail/RailOrdersTest.java`
- Test: the current `RailCodecs` round-trip test class (find it with `grep -rl RailCodecs src/test`)

**Interfaces:**
- Produces:
  - `enum EdgeStatus { PLANNING, BUILDING, BLOCKED, ACTIVE, ABANDONED, FAILED, QUOTED }`
  - `record LineQuote(long track, long earthwork, long bridges, long cantilevers, long quotedAt)` with `long total()` and `long expiresAt()` (`quotedAt + Simulation.DAY_TICKS`).
  - `RailEdge.quote` (`LineQuote`, `null` when there is no quote). It is in `copy`, `equals`, `hashCode`, and persisted as the optional field `"quote"`.
  - `static LineQuote RailOrders.quote(FitResult fit, RailSettings settings, long now)`. Each part is the `Math.ceil` of its own product, so `cost(fit, settings)` stays equal to the old formula. If rounding of the parts makes the sum differ from `cost`, put the difference into `track`.
  - `static void RailOrders.planned(CivWorldState state, int edgeId, FitResult fit, RailSettings settings, long now)` replaces the 4-argument form.
  - `sealed interface RailOrders.ConfirmResult permits Confirmed, CannotPay, NotQuoted`; `record Confirmed(long cost)`, `record CannotPay(long cost, long balance)`, `record NotQuoted()`.
  - `static ConfirmResult RailOrders.confirm(CivWorldState state, int edgeId, RailSettings settings)`.
  - `static List<RailEdge> RailOrders.expireQuotes(CivWorldState state, long now)` returns the removed edges.

- [ ] **Step 1: Change the current tests and write the new failing tests in `RailOrdersTest`**

Use `NOW = 5000L`. Change every `RailOrders.planned(state, id, fit, SETTINGS)` call to pass `NOW`. Tests that need a `BUILDING` edge (`cancelAfterBuildingLeavesDeadTrack`, `buildingEdgeWithSpans`) call `RailOrders.confirm(state, id, SETTINGS)` after `planned`. Replace `plannedEdgeIsPaidAndBuilding` and `cannotPayRemovesTheEdge` with:

```java
@Test
void plannedEdgeIsQuotedAndNotPaid() {
	int id = order();
	RailOrders.planned(state, id, fit(100, 30, 10), SETTINGS, NOW);
	RailEdge edge = state.rail.edge(id).orElseThrow();
	assertEquals(EdgeStatus.QUOTED, edge.status);
	assertFalse(edge.segments.isEmpty());
	assertEquals(new LineQuote(200, 30, 40, 0, NOW), edge.quote);
	assertEquals(270, edge.cost);
	assertEquals(1000, village(1).treasury.balance());
	assertTrue(village(1).chronicle.getLast().contains("270"));
}

@Test
void confirmPaysAndStartsBuilding() {
	int id = order();
	RailOrders.planned(state, id, fit(100, 30, 10), SETTINGS, NOW);
	assertEquals(new RailOrders.Confirmed(270), RailOrders.confirm(state, id, SETTINGS));
	assertEquals(EdgeStatus.BUILDING, state.rail.edge(id).orElseThrow().status);
	assertEquals(1000 - 270, village(1).treasury.balance());
}

@Test
void confirmTwicePaysOnce() {
	int id = order();
	RailOrders.planned(state, id, fit(100, 30, 10), SETTINGS, NOW);
	RailOrders.confirm(state, id, SETTINGS);
	assertEquals(new RailOrders.NotQuoted(), RailOrders.confirm(state, id, SETTINGS));
	assertEquals(1000 - 270, village(1).treasury.balance());
}

@Test
void cannotPayKeepsTheQuote() {
	int id = order();
	RailOrders.planned(state, id, fit(1000, 0, 0), SETTINGS, NOW);
	assertEquals(new RailOrders.CannotPay(2000, 1000), RailOrders.confirm(state, id, SETTINGS));
	assertEquals(EdgeStatus.QUOTED, state.rail.edge(id).orElseThrow().status);
	assertEquals(1000, village(1).treasury.balance());
}

@Test
void confirmWhilePlanningIsNotQuoted() {
	int id = order();
	assertEquals(new RailOrders.NotQuoted(), RailOrders.confirm(state, id, SETTINGS));
}

@Test
void cancelOfAQuoteRemovesTheEdgeAndPaysNothing() {
	int id = order();
	RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
	RailOrders.cancel(state, id);
	assertTrue(state.rail.edge(id).isEmpty());
	assertEquals(1000, village(1).treasury.balance());
}

@Test
void quoteExpiresAfterOneDay() {
	int id = order();
	RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
	assertTrue(RailOrders.expireQuotes(state, NOW + Simulation.DAY_TICKS - 1).isEmpty());
	assertEquals(1, RailOrders.expireQuotes(state, NOW + Simulation.DAY_TICKS).size());
	assertTrue(state.rail.edge(id).isEmpty());
	assertTrue(village(1).chronicle.getLast().contains("expired"));
}

@Test
void expiryIgnoresBuildingLines() {
	int id = order();
	RailOrders.planned(state, id, fit(100, 0, 0), SETTINGS, NOW);
	RailOrders.confirm(state, id, SETTINGS);
	assertTrue(RailOrders.expireQuotes(state, NOW + 10 * Simulation.DAY_TICKS).isEmpty());
}

@Test
void quotedLineHoldsItsStations() {
	RailOrders.planned(state, order(), fit(100, 0, 0), SETTINGS, NOW);
	assertInstanceOf(Refused.class, RailOrders.order(state, 1, nodeB, nodeA));
}
```

In the `RailCodecs` round-trip test, add `quotedEdgeRoundTrips`: an edge with `status = QUOTED` and `quote = new LineQuote(200, 30, 40, 5, 5000)` encodes and decodes to an equal edge. An edge with no `"quote"` field decodes with `quote == null`.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew test --tests "*RailOrdersTest" --tests "*RailCodecs*"`
Expected: compile errors for `LineQuote`, `QUOTED`, `confirm` and `expireQuotes`.

- [ ] **Step 3: Implement**

- `planned(..., now)`: the current checks, then set segments, bridges, `ChunkIndex.reindex`, `quote`, `cost = quote.total()`, `status = QUOTED`. Do not pay and do not call `RailProgress.assign`. Chronicle: `"Line <from> → <to> planned: <total> crowns. Open the Rail panel to build it."`, with the village names of the two nodes.
- `confirm`: `NotQuoted` if the edge is missing or not `QUOTED`. `CannotPay(total, balance)` if the owner cannot pay. Otherwise pay, set `BUILDING`, `RailProgress.assign`, chronicle `"Line <from> → <to> paid: <total> crowns"`, and return `Confirmed(total)`.
- `expireQuotes`: remove every `QUOTED` edge where `now >= quote.expiresAt()`. Write `"The quote for the line <from> → <to> expired"` to the owner chronicle. Call `RailProgress.release(state)` once if any edge was removed.
- `cancel`: a `QUOTED` edge is not started, so the current "remove" branch applies. Check that no change is necessary.

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew test`
Expected: PASS, with no failures in the other test classes.

- [ ] **Step 5: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/sim/rail src/main/java/io/github/suhass3106/civilizations/persist/RailCodecs.java src/test/java
git commit -m "feat(rail): quote a planned line before payment"
```

---

### Task 2: Server wiring: planner result, confirm request, expiry tick

**Files:**
- Modify: `src/main/java/io/github/suhass3106/civilizations/rail/RailRoutePlanner.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/network/RealmPayloads.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/realm/RailRequests.java`
- Modify: `src/main/resources/assets/civilizations/lang/en_us.json`
- Test: `src/gametest/java/io/github/suhass3106/civilizations/rail/RailRoutePlannerGameTest.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/network/RealmPayloadsTest.java`

**Interfaces:**
- Consumes: `RailOrders.planned(..., now)`, `confirm`, `expireQuotes` (Task 1).
- Produces:
  - `enum LineVerb { RESUME, CANCEL, BUILD }` nested in `RealmPayloads`. `record LineAction(int edgeId, LineVerb verb)` replaces the `boolean cancel` form and is encoded with `writeEnum`.
  - Message keys: `civilizations.message.line_building` ("Construction starts. %s crowns paid"), `civilizations.message.line_cannot_pay` ("Needs %s crowns, the village has %s"), `civilizations.message.line_not_quoted` ("The line has no quote to build").

- [ ] **Step 1: Write the failing tests**

- `RealmPayloadsTest`: `lineActionRoundTripsEachVerb`. Each `LineVerb` encodes and decodes to an equal `LineAction`.
- `RailRoutePlannerGameTest`: in `planOnFlatGroundBecomesBuilding` (rename it to `planOnFlatGroundBecomesQuoted`), `planningEdgesResumeOnStart` and `secondLineFromSameNodePlans`, the expected status after planning is `QUOTED`. Add `buildOnAQuoteStartsConstruction`: plan on flat ground, wait for `QUOTED`, call `RailRequests.lineAction(player, new LineAction(id, LineVerb.BUILD))` with a mock ruler player (use the pattern of the current realm request game tests), and assert `BUILDING` and a lower treasury. Add `buildOnAMissingLineFails`: `BUILD` for an edge id that does not exist gives a failed `ActionResult` and the treasury does not change.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew test --tests "*RealmPayloadsTest"` and `./gradlew runGameTest -PgameTestFilter=RailRoutePlannerGameTest`
Expected: compile errors, then status assertion failures.

- [ ] **Step 3: Implement**

- `RailRoutePlanner.finish` passes `civ.state().lastTick` as `now`.
- `RailRoutePlanner.register` adds `ServerTickEvents.END_SERVER_TICK`. Every 100 ticks it calls `RailOrders.expireQuotes(state, state.lastTick)`. If it removes edges, it calls `civ.markDirty()` and, for each removed edge, `Notifications.tellRulers` with the chronicle line of the owner village.
- `RailRequests.lineAction` switches on the verb. `CANCEL` and `RESUME` keep their current behaviour. `BUILD` maps `Confirmed` → `ok` with `line_building` and the cost, `CannotPay` → fail with `line_cannot_pay` and both numbers, `NotQuoted` → fail with `line_not_quoted`. The `ownLine` check comes first for all verbs, as today.
- Lang: `civilizations.message.line_ordered` becomes "Surveyors are planning the route. Planning is free".

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew test` and `./gradlew runGameTest -PgameTestFilter=RailRoutePlannerGameTest`
Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/rail/RailRoutePlanner.java src/main/java/io/github/suhass3106/civilizations/network/RealmPayloads.java src/main/java/io/github/suhass3106/civilizations/realm/RailRequests.java src/main/resources/assets/civilizations/lang/en_us.json src/gametest/java src/test/java
git commit -m "feat(rail): build or discard a quoted line from the server"
```

---

### Task 3: Rail panel: quote row, Build and Discard, Plan line

**Files:**
- Modify: `src/main/java/io/github/suhass3106/civilizations/ui/view/ViewPart.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/ui/view/RailLines.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/ui/view/RailForms.java`
- Modify: `src/main/java/io/github/suhass3106/civilizations/network/RealmPartCodec.java`
- Modify: `src/client/java/io/github/suhass3106/civilizations/client/screen/section/RailSection.java`
- Modify: `src/main/resources/assets/civilizations/lang/en_us.json`
- Test: `src/test/java/io/github/suhass3106/civilizations/network/RealmPayloadsTest.java`
- Test: `src/test/java/io/github/suhass3106/civilizations/ui/view/RailFormsTest.java`

**Interfaces:**
- Consumes: `RailEdge.quote`, `LineQuote`, `LineVerb` (Tasks 1 and 2).
- Produces:
  - `record QuoteRow(long track, long earthwork, long bridges, long cantilevers, long expiresInTicks)` in `ViewPart`, with `long total()`.
  - `LineRow` gets a last component `Optional<QuoteRow> quote`. It is present only when the status is `QUOTED`.
  - `static List<String> RailForms.quoteParts(QuoteRow quote)` gives the translation keys and values of the parts that are not zero, in the order track, earthwork, bridges, cantilevers. The client formats them.
  - `RailForms.estimate` and its lang keys `civilizations.rail.estimate` and `civilizations.rail.estimate_note` are removed.

- [ ] **Step 1: Write the failing tests**

- `RealmPayloadsTest`: the current `LineRow` fixture gets `Optional.empty()`. Add `quotedLineRowRoundTrips` with `Optional.of(new QuoteRow(1648, 860, 452, 0, 12000))`.
- `RailFormsTest`: `quotePartsSkipZeros`. For `new QuoteRow(1648, 860, 0, 0, 1)` the result has exactly the track and earthwork entries. Delete the tests of `estimate`.

- [ ] **Step 2: Run the tests and make sure they fail**

Run: `./gradlew test --tests "*RealmPayloadsTest" --tests "*RailFormsTest"`
Expected: compile errors.

- [ ] **Step 3: Implement**

- `RailLines.row`: if the edge is `QUOTED` and has a quote, add `QuoteRow` with `expiresInTicks = max(0, quote.expiresAt() - state.lastTick)`.
- `RealmPartCodec`: write a boolean and then the five values. Read them in the same order.
- `RailSection`:
  - `lineButtons`: case `QUOTED` gives a button "Build for %s" (`civilizations.rail.build_quote`) that sends `LineVerb.BUILD`, and a button "Discard" (`civilizations.rail.discard`) that sends `LineVerb.CANCEL` with no arm step. Change the current `RESUME` and `CANCEL` sends to the verb form.
  - `detail`: case `QUOTED` gives `"%s blocks · %s crowns"` (`civilizations.rail.quote_detail`), a second line with the parts from `quoteParts`, joined with " · " (keys `civilizations.rail.part.track`, `.earthwork`, `.bridges`, `.cantilevers` with "track %s" and so on), and "Quote expires in %s hours" (`civilizations.rail.quote_expires`, hours = ticks / 1000, rounded up).
  - Status colour: `QUOTED` uses `"accent"`.
  - `summary`: remove the estimate lines. The order button text is "Plan line" (`civilizations.rail.order`).
- Lang: `civilizations.rail.planning_detail` becomes "Surveyors are planning the route. You see the cost before you pay." Add a status label for `QUOTED` next to the current status labels, with the text "Quoted".

- [ ] **Step 4: Run the tests and make sure they pass**

Run: `./gradlew check`
Expected: PASS (unit tests and Checkstyle).

- [ ] **Step 5: Commit**

```bash
git add -- src/main/java/io/github/suhass3106/civilizations/ui src/main/java/io/github/suhass3106/civilizations/network/RealmPartCodec.java src/client/java/io/github/suhass3106/civilizations/client/screen/section/RailSection.java src/main/resources/assets/civilizations/lang/en_us.json src/test/java
git commit -m "feat(rail): show the quote with Build and Discard in the Rail panel"
```

---

### Task 4: In-game check

**Files:**
- Modify: `docs/to-be-tested.md`

- [ ] **Step 1: Add the manual checks to `docs/to-be-tested.md`**

Add these items:
- Plan line: the panel shows "Quoted" with the total, the parts and the expiry, and the treasury does not change.
- A quoted line shows (or does not show) as a ghost in the world. Write down which.
- Build with enough crowns: construction starts. Build with too few crowns: the message shows both numbers.
- Discard removes the row. `/civ` time advance by one day removes a quote, and the rulers get the message.

- [ ] **Step 2: Commit**

```bash
git add -- docs/to-be-tested.md
git commit -m "docs: manual checks for rail line quotes"
```
