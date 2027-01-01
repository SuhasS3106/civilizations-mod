# Rail network, step 8: computer kings

**Goal:** Kings build lines, buy trains, establish bases and negotiate railway deals.

**Architecture:** KingAi selects orders each day. KingOrders uses the same rules as the player.

**Tech Stack:** Java 25, Fabric, Minecraft 26.2, JUnit, Fabric game tests.

**Spec:** `docs/superpowers/specs/2026-12-31-rail-network-design.md`, section 11.

## Global constraints

- Keep old saves. Keep Minecraft out of the simulation.
- Test each commit in a separate worktree.

## Review focus

- Check costs, time limits, and the same result near and far from a player.

## Facts about the present code

RailPaths finds routes. KingWar estimates the chance of success.

### Task 1: Stations and lines

**Files:** KingAi, KingOrder, KingOrders, KingRail and settings.

- [ ] Test priorities, the reserve, current work and the interval.

### Task 2: Trains and tracks

**Files:** KingRail, train statistics and settings.

- [ ] Test goods, delays and many days of orders.

### Task 3: Bases

**Files:** KingWar, KingOrders and Complexes.

- [ ] Test the character of the king, strength and construction.

### Task 4: Deals

**Files:** KingRail and RailDeals.

- [ ] Test proposals, refusals, agreement and changes to shares.
