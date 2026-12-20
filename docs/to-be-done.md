# To be done by the author

These items need you, not code. Each item names the file or the command and what it unblocks.

## Structure templates (plan 6)

- [ ] Build `src/main/templates/outpost/level_1.txt`. Size: see `docs/template-dimensions.md`. Unblocks the outpost placement and `OutpostGameTest`.
- [ ] Build `src/main/templates/bunkhouse/level_1.txt`. Unblocks the bunkhouse build.
- [ ] Build `src/main/templates/lumber_camp/level_1.txt`. Put a `work` marker at a log pile. Unblocks `lumber_camp` placement.
- [ ] Build `src/main/templates/mining_camp/level_1.txt`. Put a `work` marker at a stone pile.
- [ ] Build `src/main/templates/refinery/level_1.txt` to `level_3.txt`. Put a lava furnace block on level 1 to 3.
- [ ] Run `./gradlew.bat bakeTemplates` after each template is saved. Commit the baked output if the project keeps it.

## Game tests that need the templates

- [ ] Run `./gradlew.bat runGameTest -PgameTestFilter=civilizations-gametest:outpost*` once the outpost template exists.
- [ ] Run the same with `camp*` once the camp templates exist.
- [ ] Run the same with `refinery*` once the refinery templates exist.
- [ ] Run `./gradlew.bat runGameTest -PgameTestFilter=civilizations-gametest:road_links*` after Task 4 is wired.

## Decisions that need your word

- [ ] Rich wood gives 150 % of the normal lumber camp rate (`CampStep.RICH_WOOD_PERCENT`). Confirm this, or put a second camp definition in its place.
- [ ] Outpost build radius is 12. Confirm, or change it in `Claims.OUTPOST_BUILD_RADIUS`.
- [ ] Outpost names are "Outpost <id>" for now. Choose a naming rule.
