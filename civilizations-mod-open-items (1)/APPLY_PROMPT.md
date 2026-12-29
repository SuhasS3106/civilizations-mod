Apply the incremental patches in `new-patches/` onto your repository branch (which already has the first 7 patches applied on top of `origin/main` `338d3cda`) using:

```bash
git am new-patches/*.patch
```

(If you are starting from a clean `origin/main` `338d3cda` without the first 7 patches, apply `changes.diff` instead with `git apply --3way changes.diff`.)

Note: None of `src/main/templates/bunker/level_1.txt`, `src/main/templates/coal_mine/level_1.txt`, or `src/main/templates/missile_site/level_1.txt` are modified by these patches, so your stashed WIP templates will pop cleanly.

After applying, verify with:
```bash
./gradlew test --tests '*OrderSlotsTest' --tests '*RightsTest' --tests '*VotesTest' --tests '*CraftModelFilesTest' --tests '*OpenItemsWiringTest' --tests '*Plan22DecisionsTest' --tests '*WeaponTuningTest' --tests '*FarBulletsTest' --tests '*WarOpenItemsTest' --tests '*KingBuildingsTest' --tests '*KingWarTest' --tests '*StateCodecsTest' --tests '*CoreIsolationTest' checkstyleMain checkstyleClient checkstyleTest --no-daemon
```
