Apply the patches from `civilizations-mod-open-items.zip` onto the `civilizations-mod` repository cleanly.

Instructions for the agent:
1. Ensure you are in the root of `civilizations-mod` on a clean `main` branch (base commit `4b8d8e3` or newer). Create a feature branch:
   ```bash
   git checkout -b war/open-items
   ```
2. Preferred method — apply the 7 numbered patches in `patches/` with `git am` (preserves commit history and messages):
   ```bash
   git am --3way /path/to/unzipped/patches/*.patch
   ```
   If `main` has moved ahead and `git am --3way` hits a minor conflict, resolve the conflict while strictly following all codebase rules:
   - Zero Java comments (`//`, `/* */`, Javadoc) — Checkstyle fails on any comment.
   - Tabs for Java indentation.
   - `sim/` must never import `net.minecraft`, `com.mojang`, or `net.fabricmc`.
   - New persisted fields must use `optionalFieldOf` with defaults and stay within DFU's 16-field `RecordCodecBuilder.group` limit.
3. Fallback method (if you prefer a single squashed diff):
   ```bash
   git apply --3way /path/to/unzipped/changes.diff
   ```
4. Verify everything compiles and passes unit tests + Checkstyle on Java 25:
   ```bash
   ./gradlew test --tests "*WarOpenItemsTest" --tests "*FarBattleStatisticsTest" --tests "*CraftPartsTest" --tests "*MinefieldsTest" --tests "*AirFireTest" --tests "*MissionsTest" --tests "*TelegraphTest" --tests "*EncountersTest" --tests "*TownHallClockTest" --tests "*KingWarTest" --tests "*KingBuildingsTest" --tests "*FlagsTest" --tests "*GunsmithTest" --tests "*KnownVillagesTest" --tests "*GatesTest" --tests "*NetherJourneyTest" --tests "*StateCodecsTest" --tests "*CoreIsolationTest" checkstyleMain checkstyleTest
   ```
5. Review `SUMMARY.md` for the full list of changes and the few author-asset / long in-game test items to follow up on.
