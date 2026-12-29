# Waystones in the town square: design and plan

Date: 2026-12-29. Status: approved by the author in chat.

## Purpose

The mod works together with the mod Waystones (BlayTheNinth) if that mod is installed. The mod does not require it.

## Goals

- A waystone stands in the centre of each town square, at all five levels.
- The town bell and the block below it move two blocks behind the waystone. All functions of the bell stay: treasury, crowning, alarm and meeting point.
- An upgrade of the town square or of the town hall does not destroy the waystone.
- Squares in existing worlds get the waystone, but only if the original block and bell are there.
- If Waystones is removed, the bell goes back to the centre.
- Without Waystones, nothing changes.

## Not in scope

- The waystone does not get the name of the settlement.
- The mod does not use the API of Waystones, thus the build does not need the mod.

## Approaches

1. **Change the blocks when the template loads (selected).** All users of a template get the same blocks: world generation, builders and upgrades.
2. A second set of five templates. Each change of a square must then be made two times.
3. Put the bell in the town hall. Some settlements have no town hall, and the lectern there is already the seat of the ruler.

The author asked for a temporary place for the waystone during an upgrade. This is not necessary. An upgrade changes only the blocks that are different between two levels. The waystone is the same block at the same place in all levels, thus the builders do not touch it.

## Rules

- The waystone is `waystones:andesite_waystone` at all levels. If this block does not exist, the mod acts as if Waystones is not installed.
- The front of the waystone points to the entrance of the square.
- If a data pack changes the square and there is no bell, or no space behind it, the template stays as it is.
- The mod does not convert a square while a construction job for it is in the queue.
- If the bell of an existing square is still in the centre, all functions use that bell.

## Plan

1. `construction/SquareWaystone`: the change of the template, called from `Templates`. Unit tests with the five real templates and four rotations. A test shows that no upgrade has a work item at the waystone.
2. `construction/TownBell`: the position of the bell. `SeatLocator`, `Coronation`, `BellTickets`, `StructureEvents` and `ViewSync` use it. `PlanBlocks` does not put a bell on the waystone.
3. `construction/SquareConversion`: converts existing squares in both directions, from the clock of `BellTickets`.
4. `BlockApplier` puts the two halves of each double block at the same time, not only of doors.
5. Game tests without Waystones, and with Waystones if its files are in `run/mods` (`-PwithWaystones`).
6. ADR 0116 and a list for the playtest.
