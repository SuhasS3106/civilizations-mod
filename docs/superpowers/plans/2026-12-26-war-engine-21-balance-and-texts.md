# Step 21: Balance and Texts Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A player can play from era 1 to era 5 at each difficulty. The wars are fair, the research has a reasonable length, and each text on the screen is a real text.

**Architecture:** Tests measure the balance first and print a table. Then only data files change, until the tests pass. The code changes in three places: a war difficulty for each world, a correct estimate of the strength of an army, and the fear of a kingdom that grows quickly. One test compares all data files with the language file.

**Tech Stack:** Java 25, Fabric, JUnit, game tests.

**Spec:** Row 19 of M 10, M 4.5 ("the difficulty setting changes the skill, not the information") and M 7.6 in the [master plan](../specs/2026-12-23-military-master-plan.md); D 11 of the [author decisions](../specs/2026-12-24-war-engine-author-decisions.md); the difficulty rule in the [war engine decisions](../specs/2026-12-19-war-engine-decisions.md); decisions 3, 4 and 5 of the [decisions of 2026-12-26](../specs/2026-12-26-author-decisions.md).

**Gate:** Tasks 1 to 6 can start now. Task 7 needs [step 10](2026-12-26-war-engine-10-army-screens.md), [step 20](2026-12-26-war-engine-20-large-multiplayer.md), [step 22](2026-12-26-war-engine-22-author-decisions.md) and [step 23](2026-12-26-war-engine-23-models-and-structures.md).

`J` = `src/main/java/io/github/suhass3106/civilizations`, `C` = `src/client/java/io/github/suhass3106/civilizations/client`, `T` = `src/test/java/io/github/suhass3106/civilizations`, `D` = `src/main/resources/data/civilizations`, `L` = `src/main/resources/assets/civilizations/lang/en_us.json`.

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md): no comments in code, no Minecraft types in `sim/`, no era names or unit names in code, player texts in `en_us.json`.
- Measure before you change a number. Write the old number, the new number and the reason in the index.
- Correct a balance error in the data files. Do not change a limit in a test to make it pass.
- The author sets the submachine gun by hand (decision 3). Do not change `D/civ_weapon/submachine_gun.json`.
- Difficulty never gives a king more information, health, damage, money or goods.
- No NPC kingdom attacks a player in the first 10 days as king, at any difficulty.

## Facts from the code (checked on 2026-12-26)

- No setting for the difficulty of wars exists. The limits of a king are constants in `KingWar`, `WarReason` and `Commander`.
- `VictoryChance.strength` counts each ready soldier as 1, multiplied by the health. It ignores the unit and all craft. Each unit file has `counts_as` (tank 10, battle tank 16), but no code reads `UnitType.countsAs`. A king thus thinks that 24 militia are equal to 24 riflemen with a tank.
- Nothing in `sim/` makes neighbours fear a kingdom that grows quickly.
- `KingAllErasTest` fills the treasury to 100,000 crowns each day. No test shows that a kingdom can pay for the eras.
- One hour of research is 1,000 ticks, and one topic is active at a time. The sum of all topics is:

| Era | Topics | Hours | Real time | Crowns |
|---|---|---|---|---|
| Medieval | 11 | 234 | 3.3 h | 3,200 |
| Gunpowder | 8 | 336 | 4.7 h | 7,200 |
| Industrial | 11 | 780 | 10.8 h | 21,000 |
| Machine | 11 | 1,632 | 22.7 h | 56,500 |
| Modern | 9 | 1,392 | 19.3 h | 95,000 |
| **Total** | 50 | 4,374 | 60.8 h | 182,900 |

- `L` has 1,008 texts. The library has no `civilizations.building.library`, and fabric has no name. `BuildingNames` hides the first error, because it makes a name from the id. Approximately 20 messages are fixed English texts in `Component.literal`, most of them in `WeaponCommands`, `CivCommands` and the rail commands.

## Decisions of the agent

- The difficulty has the values `easy`, `normal` and `hard`. The default is `normal`, which keeps the present limits. The world saves it. It does not depend on the difficulty of Minecraft.
- All topics together take 30 real hours and not 61. This is a first value. The author can change it before Task 5 starts.
- A kingdom grows quickly when it has at least 4 settlements and at least two times the mean number of the other kingdoms.
- The mod has English texts only.

## Review Focus

- An old world has no saved difficulty, or an unknown word: the game uses `normal`.
- An operator changes the difficulty during a war: the war continues, and the next decision uses the new values.
- A research is active when its number of hours decreases with an update: it keeps the remaining time and finishes.
- A kingdom has no enemy, or is the only kingdom: the mean number of settlements causes no division by zero and no fear.
- A data pack adds a unit or a building without a text: the screen shows a readable name and not a key.

---

### Task 1: The difficulty of wars

**Files:** Create `J/sim/kingdom/war/WarDifficulty.java`, `T/sim/kingdom/war/WarDifficultyTest.java`. Modify `J/sim/kingdom/war/KingWar.java`, `J/sim/military/tactic/Commander.java`, `J/command/ArmyCommands.java`, `L`; `KingWarTest`, `CommanderTest`.

**Produces:** `enum WarDifficulty { EASY, NORMAL, HARD }` with `static WarDifficulty of(CivWorldState state)`, `void set(CivWorldState state)`, `String id()`, `double addedChance()`, `int quietDays()`, `int choice()`, `long nearTicks()`, `long farTicks()`, `int fear()`.

| Value | `easy` | `normal` | `hard` |
|---|---|---|---|
| `addedChance`: added to the chance that a king needs for a war or a siege | 0.15 | 0 | -0.05 |
| `quietDays`: days without a war against a new ruler | 20 | 10 | 10 |
| `choice`: place of the selected strategy in the list of `Commander.ranked` | 2 | 1 | 1 |
| `nearTicks`: time between two decisions in a near battle | 200 | 100 | 60 |
| `farTicks`: the same in a far battle | 2,400 | 1,200 | 600 |
| `fear`: points for Task 3 | 0 | 10 | 20 |

- `state.military.switches` saves the value with the key `war_difficulty`. The codec already saves this map. Do not add it to `PlaytestSwitch`: it is a setting for players and not for a test.
- The needed chance never becomes more than 0.95. If the list has one strategy only, `easy` selects this one.
- The army of a player whose ruler is offline always uses the values of `normal`.
- `/civ war difficulty` shows the value. `/civ war difficulty <easy|normal|hard>` sets it and needs permission level 2.
- [ ] Write `WarDifficultyTest`: `worldWithoutAValueIsNormal`; `unknownWordIsNormal`; `valueSurvivesSaveAndLoad`; `normalKeepsTheOldLimits` (0.6, 0.5, 0.4, 0.9, 10 days, 100 and 1,200 ticks).
- [ ] Add to `KingWarTest`: `easyKingNeedsABetterChance`, a chance that starts a war on `normal` and does not on `easy`; `newRulerHasTenQuietDaysOnHard`; `aChangeDuringAWarKeepsTheWar`.
- [ ] Add to `CommanderTest`: `easyCommanderTakesTheSecondStrategy`; `hardCommanderDecidesMoreOften`; `knownBattlefieldIsTheSameAtEachDifficulty`; `armyOfAnOfflinePlayerIsNormal`.
- [ ] Run `./gradlew.bat test --tests "*WarDifficultyTest" --tests "*KingWarTest" --tests "*CommanderTest"`. Expected: the new tests fail. Write the code. Expected: all pass. Commit `feat(war): difficulty of wars`.

### Task 2: A correct estimate of the strength

**Files:** Modify `J/sim/kingdom/war/VictoryChance.java`, `J/sim/military/type/UnitType.java`, `J/persist/MilitaryTypeCodecs.java`, all callers of `VictoryChance.strength`, `J/sim/military/tactic/KnownBattlefield.java`, `D/civ_unit/*.json`. Create `T/sim/kingdom/war/VictoryChanceBattlesTest.java`.

**Produces:** `double UnitType.countsAs()` (it was `int`; the codec permits 0.25 or more, default 1); `static double VictoryChance.strength(CivWorldState state, MilitaryCatalog catalog, Army army)` and the same for `Squad`. `fieldStrength`, `alliedStrength` and `defence` get the catalog also.

- A soldier has the value `countsAs * healthPart`. A craft that is not a wreck and has its minimum crew adds its `countsAs`, multiplied by the health of its body.
- A guard and a unit without a data file count as 1.
- `KnownBattlefield` uses the same values, but only for units that the side can see. A hidden tank does not change the chance.
- [ ] Write the unit tests: `tankMakesAnArmyStronger`; `craftWithoutACrewCountsNothing`; `wreckCountsNothing`; `woundedSoldierCountsLess`; `hiddenCraftDoesNotChangeTheKnownChance`.
- [ ] Write `estimateAgreesWithTheBattles`: for each pair of the five infantry units of `AllErasTest`, with and without the gun of the era, 200 far battles of 24 against 24. The difference between `VictoryChance.of` and the share of wins is a maximum of 0.2. The test prints one line for each pair. Expected: it fails.
- [ ] Write the code. Then set `counts_as` in the unit files from the printed table. Start with the infantry, where swordsman is 1, and then set the craft. Expected: the test passes.
- [ ] Run `KingWarTest`, `CommanderTest`, `LandingTest` and `WorldOfKingdomsTest`. Wars must still start and end. Commit `fix(war): kings count units and craft at their real strength`.

### Task 3: Fear of a kingdom that grows quickly

**Files:** Create `J/sim/kingdom/GrowthFear.java`, `T/sim/kingdom/GrowthFearTest.java`. Modify `J/sim/kingdom/Relations.java`.

**Produces:** `static boolean GrowthFear.growsQuickly(CivWorldState state, Kingdom kingdom)`; `static int GrowthFear.change(CivWorldState state, Kingdom a, Kingdom b)`, which `Relations.daily` adds to the target of the relation.

- An NPC kingdom whose capital is a maximum of 1,500 blocks from the capital of the kingdom that grows quickly loses `WarDifficulty.fear()` points in its relation to it. Two such neighbours get the same number of points in their relation to each other.
- The change is a part of the target. It goes away slowly when the kingdom does not grow quickly any more. Nothing is saved.
- Allies of the kingdom that grows quickly do not fear it. The relation of a player to other kingdoms changes only through what the other kingdoms think.
- [ ] Tests: `neighboursOfALargeKingdomLikeItLess`; `twoNeighboursMoveNearerToEachOther`; `farKingdomDoesNotCare`; `allyDoesNotFear`; `easyWorldHasNoFear`; `hardWorldHasMoreFear`; `threeSettlementsAreNotLarge`; `onlyKingdomCausesNoError`; `fearGoesAway`.
- [ ] Run `RelationsTest`, `KingAiTest` and `WorldOfKingdomsTest`. Expected: they pass without a change. Commit `feat(kingdom): neighbours fear a kingdom that grows quickly`.

### Task 4: The balance of the eras and the units

**Files:** Create `T/sim/military/battle/EraBalanceTest.java`, `docs/balance-report.md`. Modify `D/civ_unit/*.json`, `D/civ_weapon/*.json` (not the submachine gun).

The limits, each with 200 far battles for a pair:

| Test | Content | Limit |
|---|---|---|
| `nextEraUsuallyWins` | 24 against 24 with the gun of the era, neighbouring eras | The later era wins 55 to 90 percent |
| `threeTimesTheSoldiersCanWin` | 72 of an era against 24 of the next, without guns | The earlier era wins 50 percent or more |
| `sameUnitsAreEqual` | Each infantry unit against itself | 40 to 60 percent |
| `costGivesValue` | Two craft of one era and one domain, in numbers that cost the same | No craft wins more than 80 percent, except against its own target class |
| `antiUnitBeatsItsTarget` | Anti-tank crew against tank, mobile anti-air against jets, pikeman against knight, with equal cost | The first wins 60 percent or more |

- The cost of a unit is the sum of its goods, in crowns: wood 5, metal 20 (the price in `KingTrade`), gunpowder 20, coal 10, steel 40, electronics 120, and 0.5 for each point of labour. These prices are first values. Put them into the test and not into the game.
- [ ] Write the tests. Run them, and write the first table into `docs/balance-report.md`. Expected: some fail. On 2026-12-26 the later era won 82 to 100 percent, before the riflemen became weaker.
- [ ] Correct the data. Use this order and stop at the smallest change: cost, then `interval` of the weapon, then damage, then reach. Scale `hit_distances` with the reach. Run `AllErasTest`, `MixedEraTest`, `CavalryTest`, `MissilesTest`, `SeaBattlesTest` and `FarBulletsTest` after each change.
- [ ] Run `estimateAgreesWithTheBattles` of Task 2 again and correct `counts_as`.
- [ ] Write the last table and each changed number into the report. Commit `balance(war): eras and units`.

### Task 5: The length and the price of the eras

**Files:** Modify `D/civ_topic/*.json`. Create `T/sim/research/EraPaceTest.java`, `T/sim/kingdom/EraEconomyTest.java`. Modify `GrowingWorld` where it needs more building definitions.

| Era | Hours now | Maximum hours | Real time |
|---|---|---|---|
| Medieval | 234 | 216 | 3 h |
| Gunpowder | 336 | 288 | 4 h |
| Industrial | 780 | 432 | 6 h |
| Machine | 1,632 | 576 | 8 h |
| Modern | 1,392 | 648 | 9 h |

- [ ] Write `EraPaceTest`: `eraStaysBelowItsMaximum`; `eachEraIsLongerThanTheOneBefore`; `topicThatStartsAnEraIsTheLongestOfItsEra`. Expected: the first and the second fail.
- [ ] Multiply the hours of each topic of an era by the same factor and round down to a full hour, with a minimum of 4. Expected: the tests pass, and `TopicTreeTest` and `KingAllErasTest` still pass.
- [ ] Add `activeResearchKeepsItsRemainingTime` to the research tests: a saved research with more remaining time than the new length of its topic finishes and does not start again.
- [ ] Write `EraEconomyTest` with `GrowingWorld`, seeds 1 to 3 and each `Personality`. Give the kingdom no money and no goods. Print the day of each era, the crowns, and the number of days in which only money or goods stop the research. Limits: gunpowder before day 60, industrial before day 120, modern before day 300; not more than 20 such days in one era; no settlement ends.
- [ ] If it fails, correct the cost of the topics first, then `upkeep` in the unit files. Do not change `taxBase` or `wagePerEmployed`: they change the towns of all players. Write both tables into `docs/balance-report.md`. Commit `balance(research): length and price of the eras`.

### Task 6: All texts

**Files:** Create `T/ui/TextsTest.java`. Modify `L`, `J/command/WeaponCommands.java`, `CivCommands.java`, `RailPlanDebug.java`, `J/rail/RailConstructionService.java` and each other class that the test names; `C/screen/section/GoodLabels.java`.

- [ ] Write `TextsTest`, which reads the source files, the data files and `L`:
  - `eachDataIdHasAName`: all units, buildings, topics, strategies and eras. Goods: each constant in `Goods` that is an id of the mod. Expected: it fails with `library` and `fabric`;
  - `eachKeyInTheCodeExists`: each full key in `Component.translatable("…")` that starts with `civilizations.`;
  - `noFixedEnglishTexts`: no `Component.literal("…")` contains a word of three or more letters. Units and symbols are permitted. Expected: it fails with approximately 20 lines;
  - `placeholdersAgree`: where the key and its arguments are in one call, the number of `%s` is equal to the number of arguments;
  - `noTextIsEmptyOrTwice`: no empty text, and no key two times in the file;
  - `textsAreSimpleEnglish`: no contractions, and no text of a button (`.button`, `.action`) longer than 24 characters.
- [ ] Add the missing texts. Move the fixed texts to `L` with the keys `civilizations.command.*` and `civilizations.rail.*`. Do not change the meaning. Expected: the test passes.
- [ ] Add `unknownIdShowsAReadableName`: `BuildingNames.readable("pack:stone_mill")` gives `Stone mill`. The names of units and goods use the same fallback.
- [ ] Remove texts that no code and no data file uses. A key that the code builds from parts counts as used if its first part is in the code. Write the number in the commit message.
- [ ] Read all texts one time. Use one term for one thing: "settlement" and not "village" or "town"; "crowns" and not "coins"; "soldier" and not "troop". Keep the ids and the words of commands. Commit `feat(texts): each text is in the language file`.

### Task 7: Proof

- [ ] `./gradlew.bat build`. Expected: exit 0.
- [ ] `./gradlew.bat runGameTest`, in the background. Expected: all required tests pass.
- [ ] `WorldOfKingdomsTest` at each difficulty. Expected: wars start and end at all three, and `hard` has at least as many wars as `easy`.
- [ ] Add a section "From era 1 to era 5" to `docs/to-be-tested.md`. It has one part for each era: what to build, one war to fight, and the texts and screens to look at. It says how to set the difficulty. It ends with four questions: which era was too long, which unit had no use, which war was unfair, which text was not clear.
- [ ] Start an instance and tell the author what to test. The agent does not play the game.
- [ ] Correct what the author reports. Run Tasks 4 and 5 again if a number changes. Write the results and the rulings in the index, and close the related items in `docs/issues.md`. Commit.

**Proof:** the author plays from era 1 to era 5, and all limits of Tasks 2, 4, 5 and 6 pass.
