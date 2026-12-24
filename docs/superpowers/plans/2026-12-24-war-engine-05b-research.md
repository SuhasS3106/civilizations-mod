# Step 5b: Knowledge and Research Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A kingdom gets Knowledge from its buildings, pays for topics, waits for a timer, and starts a new era with the last topic.

**Architecture:** Knowledge is a function of the state. Topics are data files. `ResearchState` is a part of `MilitaryState` for each kingdom. The tree screen shows a view that the server builds.

**Tech Stack:** Java 25, owo-ui, Fabric networking, JUnit.

**Spec:** D 2 (all), D 12.7; the approved [example page](https://claude.ai/artifact/9uuYh4H4o1QoRuFqXj8yC9#tree); M 1.2 for the key buildings.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Knowledge: for each building type, sort by level; the first gives its level, the second one half, the third one third, and so on. Add all types. It is not stored.
- One topic at a time, with a queue. The ruler pays at the start. The timer uses game time and runs when the ruler is offline.
- The last topic of an era needs all other topics of that era and the key buildings. It starts the next era. The era never goes down.
- No topic needs a building that only a coast permits.
- NPC kings use the same rules. No fixed dates.

## Review Focus

- The library is destroyed during research: the topic stops and continues when a library exists again. The payment is not lost.
- Knowledge falls below a queued topic: the topic waits, and the next one that is possible does not jump over it without a message.
- An ally that helps loses the alliance: the time that it paid for stays.
- A jump of 10 days ends three queued topics in the correct order, and each one is paid at its own start.
- Two rulers click on two topics in the same tick: one starts, one is in the queue.

---

### Task 1: Knowledge and topics

**Files:** Create in `M/sim/research/`: `Knowledge.java`, `Topic.java`, `TopicTree.java`; `M/data/TopicDefinitions.java`, `M/persist/TopicCodecs.java`; data in `civ_topic/`; `civ_building/library.json`; tests `KnowledgeTest`, `TopicTreeTest`, `TopicCodecsTest`.

**Produces:**
- `Knowledge.of(CivWorldState, Kingdom) -> double`
- `record Topic(String id, String branch, String era, int row, int knowledge, List<Cost> cost, int hours, List<String> needs, Map<String, Integer> buildings, int libraryLevel, List<String> unlocks, boolean last)`
- `TopicTree.check(Collection<Topic>) -> List<String>` (problems), `TopicTree.missing(Topic, state, kingdom) -> List<Missing>`

- [ ] Tests: levels 3, 2, 1 of one type give `3 + 2/2 + 1/3 = 4.333`; `hundredHousesOfLevelOneGiveLessThanSix`; `capturedSettlementCountsWhenApprovalIsGood` (first value: approval 50 or more); `destroyedBuildingDoesNotCount`; `treeHasNoCircle`; `lastTopicNeedsAllOthersOfItsEra`; `noTopicNeedsACoast`; `unlocksExistInTheData` (a unit or building that does not exist yet is a warning, not an error).
- [ ] Write all topics of the table in D 2.4, with the 8 branches and the 4 last topics Powder, Steam and steel, Engines and fuel, and Electronics. "Hold the line", "all-out charge" and "fighting retreat" need no topic. First values: `hours` 6 (row 1) to 72 (last topic) in the medieval era, two times longer for each era; library levels 1 to 3, then university, then laboratory. Commit.

### Task 2: Research in the simulation

**Files:** Create `M/sim/research/ResearchState.java`, `Research.java`; test `ResearchTest`; `docs/adr/0071-research-is-a-timer.md`. Modify `MilitaryState`, `MilitaryCodecs`, `Simulation`, `sim/construction/Requirement` (new `ResearchRequirement(String topic)`), `DefinitionCodecs`.

**Produces:** `ResearchState(Set<String> finished, String active, long remainingTicks, List<String> queue, Set<String> speededBy)`; `Research.start(state, topics, kingdomId, topicId) -> Result`, `enqueue`, `cancel`, `advance(state, topics, long ticks)`, `speedUp(state, allyKingdomId, kingdomId)`, `capture(state, winnerId, loserId, buildingId)`, `has(kingdom, topicId)`.

- [ ] Tests: `paymentIsTakenAtTheStart`; `noStartWithoutKnowledge`; `finishedTopicStaysWhenKnowledgeFalls`; `lostLibraryPausesTheTimer`; `jumpOfTenDaysFinishesThreeTopicsInOrder`; `oneJumpEqualsManySteps`; `lastTopicStartsTheNextEra`; `lastTopicNeedsTheKeyBuildings`; `allyNeedsTheTopicToHelp`; `allyPaysHalfTheCostAndSavesHalfTheTime` (first value, one ally for each topic); `capturedLibraryGivesHalfOfOneTopic` and `onlyATopicOfTheOldOwner`; `buildingIsRefusedWithoutItsTopic`; `brokenAllianceKeepsThePaidTime`; `secondStartInOneTickGoesToTheQueue`; `queuedTopicAboveTheKnowledgeWaitsWithAMessage`. Cancel gives 50 percent back (first value). Commit.

### Task 3: NPC kings

**Files:** Create `M/sim/kingdom/KingResearch.java`, `KingResearchTest`. Modify `KingAi`, `KingOrder`, `KingOrders`.

**Produces:** `KingResearch.next(state, kingdom, topics) -> Optional<String>`; `KingOrder.Research(String topicId)`.

- [ ] Tests: `aggressiveKingStartsWithSoldiers`; `defensiveKingStartsWithDefences`; `kingKeepsAReserveOf200Crowns`; `kingBuildsALibraryBeforeResearch`; `eachPersonalityCanFinishTheMedievalEra`. In `kingdomSurvivesAYear`, report the topics of each kingdom. Commit.

### Task 4: The tree screen

**Files:** Create `M/ui/view/ResearchViews.java`, `C/screen/section/ResearchSection.java`, `C/screen/TopicTreeComponent.java`; tests `ResearchViewsTest`. Modify `ViewPart` (`ResearchPart`), `RealmPartCodec`, `RealmRequests`, `RoyalScreen` (`Section.RESEARCH`), `themes/medieval.json`, `en_us.json`.

**Produces:** `ViewPart.ResearchPart(double knowledge, List<EraBand> bands, Optional<ActiveRow> active, List<String> queue)`; `TopicRow(String id, State state, int branch, int row, List<CostRow> cost, List<String> missing, List<String> unlocks)` with `FINISHED, ACTIVE, QUEUED, OPEN, LOCKED`; requests `StartResearch`, `CancelResearch`, `SpeedUpResearch`.

- [ ] View tests: `lockedTopicSaysWhatIsMissing`, `finishedTopicsHaveAGoldLine`, `lastTopicIsAFullBar`, `otherKingdomsAreNotShown`. Game test in `RealmRequestsGameTest`: `onlyARulerStartsResearch`.
- [ ] Layout of D 2.4: from top (Medieval) to bottom (Modern), 8 branches, wide bars, gold for finished, dashed edge for locked. A click shows the unlocks and what is missing. The screen scrolls and keeps its position (`KeptScroll`).
- [ ] Add screenshots at GUI scales 2, 3 and 4 to `docs/to-be-tested.md`. Commit.

**Proof:** a simulated kingdom goes from the first topic to the era `gunpowder` with paid costs only, and the author accepts the screen.
