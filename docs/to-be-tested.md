# To be tested by a human

Each item has steps, an expected result and the commit SHA.

## Construction executor and placement, Task 8, Step 2

Commit: see `git log` for `test(construction): stabilise executor game tests`.

- [ ] Find a vanilla village. Stand near its bell. Do not trade or fight first. Run `/civ crown`. Expected: the reply counts citizens and legacy buildings.
- [ ] Run `/civ citizen spawn builder` twice. Run `/civ build place civilizations:town_hall`. Put the entrance on a village path and confirm. Expected: plants and logs go first, then the ground levels, then the walls rise from the bottom, torches and doors last.
- [ ] Order a house and a wheat field the same way. Expected: both sites build as above.
- [ ] Go 1,000 or more blocks away. Run `/civ sim advance 1 days`. Run `/civ build list`. Expected: the list shows progress numbers. Go back. Expected: the backlog applies with no visible lag spike (check the frame and tick times on the debug screen), and the site matches the numbers.
- [ ] When 2 houses are done, run `/civ build upgrade <town hall id>`, then `/civ build finish`. Run `/civ debug village`. Expected: the radius ring shows at 96.
- [ ] Deposit at the town hall lectern. Expected: the deposit works, and the bell does not take coins.

## Builder dispatch

Commit: see `git log` for `feat(construction): builders take near work from the backlog`.

- [ ] Run `/civ citizen spawn builder` once. Run `/civ build place civilizations:house` and confirm. Stand within 10 blocks. Expected: the builder walks to each item, swings its arm twice, and the block appears in backlog order.
- [ ] Spawn 3 builders and order a town hall. Expected: the builders work at different places and the blocks still appear in order.
- [ ] Walk 200 blocks away while the site builds. Expected: the site continues with no builder walking and no error in the log.

## Clock jump limit

Commit: see `git log` for `fix(sim): limit the forward clock jump to one day per tick`.

- [ ] Rule 3 villages. Run `/time add 10000000`. Expected: the server does not freeze. The villages catch up over a few seconds.

## Overlap with another village

Commit: see `git log` for `fix(placement): refuse orders over another village`.

- [ ] Make two villages with bells 40 blocks apart. Rule one. Order a house over a house of the other village. Expected: the order is refused with "other village".

## Emigration, food, reputation decay, claims (queue 3)

Commits: see `git log` for T1 to T4 (`fix(sim): emigration is not cancelled by growth`, `feat(sim): food production from building effects`, `feat(sim): reputation decays`, `fix(sim): reached flag marks only the current claim`).

- [ ] Run `/civ approval set 10` and `/civ sim advance 3 days`. Expected: the population goes down by 1 each day. The chronicle shows "<name> left".
- [ ] Put 2 farmers on 1 wheat field. Run `/civ sim advance 1 days` and `/civ debug village`. Expected: food production is 12.
- [ ] Run `/civ rep set 100` on an unclaimed village and `/civ sim advance 20 days`. Expected: the reputation is below 100.
- [ ] Run `runClient`. Kill a builder in the middle of its work. Expected: after the respawn, no block appears with no builder near.

## Raid victory, hero, bell, definitions, ledger (queue 4)

Commits: see `git log` for T1 to T6 (`feat(village): approval event for a defended raid` and later).

- [ ] Rule a village. Run `/effect give @s minecraft:bad_omen`. Enter the village and win the raid. Expected: the chronicle shows "raid defended" one time. The events part of the approval shows `raid_defended`.
- [ ] Win a raid in a ruled village. Save and quit within 30 seconds. Load the world again. Expected: the chronicle has one "raid defended" line, and the event timer does not restart.
- [ ] Win a raid in an unclaimed village to get Hero of the Village. Expected: the player is eligible to be crowned with reputation 0.
- [ ] In creative mode, fill the inventory. Sneak and use the bell of your village with an empty hand. Expected: the coins drop at your feet.
- [ ] Put a building JSON with `"buffer": -1` in a datapack. Run `/reload`. Expected: a log line names the bad file. The other buildings load. The server keeps running.
- [ ] Note the treasury. Run `/civ sim advance 1 days`. Expected: the treasury changes by taxes plus levy minus wages and upkeep, as before the ledger.
- [ ] Put an old `civilizations.json5` that has `foodPerFarmerField` in the config folder. Start the game. Expected: the game starts and the log shows no error for that key.
- [ ] Run `/civ crown` in a generated village that has a storehouse. Expected: the stockpile capacity and the build radius include the legacy buildings at once.

## Queue 5

- [ ] T1 (SHA: see `git log`, `fix(village): container penalty`). Take an item from a village chest. Disconnect. Connect again. Expected: your reputation in that village went down.
- [ ] T2 (`fix(sim): moved bell keeps its unclaimed village`). Earn reputation in an unclaimed village. Move the bell 20 blocks. Earn reputation again. Expected: it is the same village, and the old reputation is kept.

## Village growth (plan 7, tasks 1 to 5)

Commits: see `git log` for `feat(sim): village growth needs` to `feat(command): /civ growth on, off, status, now`.

- [ ] Crown a village. Build the town hall (`/civ build finish`). Run `/civ treasury add 1000`. Run `/civ citizen spawn builder` 3 times. Run `/civ sim advance 1 days` and `/civ growth status`. Expected: `growth on, need beds`. Within 10 seconds, a house job appears next to a road (`/civ build list`).
- [ ] Stand near the new house site. Expected: the builders build it. No road block is removed.
- [ ] Run `/civ growth off` and `/civ sim advance 3 days`. Expected: no new growth job.
- [ ] Run `/civ growth on`. Set the treasury to a value just below the reserve (50) plus the house cost (30). Expected: no order happens until the treasury is at least 80.
- [ ] Walk 1,000 blocks away. Run `/civ sim advance 3 days`. Return. Expected: a growth job appears within 10 seconds of the return, not while away. The debug screen shows no tick spike.
- [ ] Run `/civ growth now`. Expected: the reply is `nothing needed` or the result of the order.

## Royal screen server side (plan 5, tasks 3 to 6)

Commits: see `git log` for `feat(network): realm view snapshot` to `feat(realm): completion and hint toast logic`.

- [ ] Rule a village. Die and respawn. Expected: hints that you saw before are not shown again (`HintsSeen` is copied on death). No game test covers this: the mock player does not copy attachments.
- [ ] Use the bell of an unclaimed village with reputation 100. Expected: the server sends a coronation offer. The screens for it come in plan 5 task 8, so check the log or a debug packet listener.
- [ ] Rule a village and finish a house with `/civ build finish`. Expected: one building toast is sent. The toast look comes in plan 5 task 8.
