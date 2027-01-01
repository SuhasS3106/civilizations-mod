# Rail network, step 7: shared railways

**Goal:** Two or more kingdoms agree on one line, pay for it together and use it together. War and hostile relations close it.

**Architecture:** A deal is one record in the rail network. `RailDeals` owns its rules. The one planner gets foreign land as closed input and the land of the partners as open input. `RailPaths` does not use a closed line. The holder of the land below a track owns that piece, and step 5 already keeps that answer on the line.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-31-rail-network-design.md`, sections 5, 7, 9.3, 9.4, 10.1 to 10.4 and 14 to 17.

## Global constraints

- Keep Minecraft out of the simulation. Keep old saves. Use one owner for each rule.
- Keep the changes in the files of step 6 small.
- Test each commit in a separate worktree. At the end run check and the game tests of the rail.

## Review focus

- On the tick when a war starts, no train enters the land of the enemy.
- A deal that ends early gives back exactly what was not used, in the same shares.
- Land that is not ready never becomes "nobody".
- A proposal cannot be built before all partners agree and pay.

## Facts about the present code

`RailOrders.order` permits only one kingdom. `RailClosedCells` does not close foreign land. `RailMaintenance.checkLand` keeps the holder of each chunk only for a divided line. Trains earn nothing.

## Tasks

- [ ] Task 1, the deal: `RailDeal`, `RailDeals` (propose, answer, change, payment, refund, expiry), codec, settings, computer king answers. Test the money and the save. Commit: `feat(rail): make and pay a deal for a shared line`
- [ ] Task 2, the planner: foreign land is closed, the land of partners is open, a third kingdom on the route joins the deal. Commit: `feat(rail): plan a shared line over the land of partners`
- [ ] Task 3, owners and war: holder of the land owns and repairs, hostile relation, war, train at the border, one day to get home, capture, peace. Commit: `feat(rail): close shared lines in war and keep the border shut`
- [ ] Task 4, use: open stations, train stops of both kingdoms, soldiers with consent, the war reason. Commit: `feat(rail): let partner trains and soldiers use a shared line`
- [ ] Task 5, income: goods sales and visitors. Commit: `feat(rail): earn money from goods and visitors on a shared line`
- [ ] Task 6, player: requests, rail screen, commands, texts. Commit: `feat(rail): make deals from the rail screen`
- [ ] Task 7, documents: ADR 0133, owners, checks for the user. Commit: `docs(rail): decision record, owners and test list of step 7`
