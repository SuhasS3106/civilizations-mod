# Step 5c: Gun Table and Gunsmith Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Players assemble and change the guns of era 2 at a gun table, enchant them, and trade with a gunsmith.

**Architecture:** A gun is one item with a build record: parts, attachments, colour and name. `GunBuild.stats` makes the final numbers from the weapon file and the attachment files. The table has a server menu with two screens.

**Tech Stack:** Java 25, Fabric menus, owo-ui, data-driven enchantments, JUnit, game tests.

**Spec:** D 13.2 to 13.7; [gun table concepts](https://claude.ai/artifact/8m98tk2zE7HDLt9ftvAd7f) "Assemble it" and "Workbench".

## Global Constraints

- The shared rules of the [index](2026-12-24-war-engine-00-index.md).
- Pistol: damage 8, 1 shot, range 24. Musket: 14, 1, 60. Blunderbuss: 8 pellets of 2.5, 1, 12, strong push.
- Attachments of era 2: bayonet, long barrel, iron ring sight, heavy stock. A change costs only the attachment, and the player gets the old one back.
- The wood of the stock changes only the look. The metal of the barrel (iron or copper) changes the numbers.
- Ricochet and Through Shot exclude each other. Kickback and Ender Round exclude each other. Soldiers have no gun enchantments.
- Topic Musketeers unlocks the recipes, the table and the gunsmith. A captured gun works for each player.
- Gunpowder factory: levels with staff 2, 4, 6 and powder 24, 60, 140; costs 150 crowns and 60 wood; 400, 150 and 20 metal; 900, 400 and 60 metal. 1 wood and 1 ore make 2 powder. No energy.

## Review Focus

- The player closes the table with parts in it, or the table breaks: all items come back.
- Shift-click with a full inventory: no item is lost or doubled.
- Ender Round at a wall, over the void, or into a different kingdom in peace.
- Kickback at the ground while the player falls: normal fall rules, no unlimited flight.
- A musket from step 2c without a build record: it works as a plain iron musket.

---

### Task 1: Gun build and attachments

**Files:** Create `M/sim/military/gun/GunBuild.java`, `Attachment.java`, `M/persist/AttachmentCodecs.java`; data `civ_attachment/` (4 files), `civ_weapon/pistol.json`, `civ_weapon/blunderbuss.json`; `GunBuildTest`. Modify `GunItem`, `GunActions`, `MilitaryDefinitions`.

**Produces:** `record GunBuild(String weaponId, String barrelMetal, String stockWood, Map<String, String> attachments, int stockColour, String name, String maker, int extraSlots)`, data component `civilizations:gun_build`; `record Attachment(String id, String slot, String era, Map<String, Double> factors)`; `GunBuild.stats(GunStats base, Function<String, Attachment>) -> GunStats`.

- [ ] First factors: bayonet close combat damage 6 and aim time 1.2; long barrel range 1.3 and aim time 1.25; ring sight aimed spread 0.7 and view 0.9; heavy stock recoil 0.7 and aimed walk speed 0.85; copper barrel reload 0.85 and damage 0.9.
- [ ] Tests: `eachAttachmentHasOneBetterAndOneWorseValue`, `twoAttachmentsInOneSlotAreRefused`, `woodChangesNoNumber`, `copperChangesReloadAndDamage`, `missingBuildIsAPlainMusket`. Game tests: `blunderbussFiresEightPellets`, `bayonetHitsInCloseCombat`. Commit.

### Task 2: The table

**Files:** Create `M/block/GunTableBlock.java`, `M/military/gun/GunTableMenu.java`, `C/screen/GunTableScreen.java`, `C/screen/GunAssembleView.java`, `C/screen/GunWorkbenchView.java`, recipes, `G/military/GunTableGameTest.java`. Modify `CivBlocks`, `CivItems`, `CivPayloads`.

**Produces:** `GunTableMenu` with modes `ASSEMBLE` and `WORKBENCH`; serverbound `GunAssemble(String weaponId)`, `GunAttach(String slot, int inventorySlot)`, `GunDetach(String slot)`, `GunStyle(int colour, String name)`.

- [ ] Game tests: `partsBecomeAMusket`, `wrongPartsMakeNothing`, `closeGivesThePartsBack`, `brokenTableGivesThePartsBack`, `attachmentIsSwappedAndReturned`, `fullInventoryDropsTheOldAttachment`, `recipeNeedsTheTopic` (player with a kingdom without Musketeers), `kinglessPlayerIsRefusedWithAReason`, `nameIsLimitedTo32Characters`.
- [ ] Remove the simple musket recipe of step 2c. Keep the part and cartridge recipes. The gun table costs 3 iron ingots, 1 crafting table and 2 planks. The Workbench shows the numbers before and after a change. Each part clicks into its place. Commit.

### Task 3: Enchantments

**Files:** Create 8 files in `src/main/resources/data/civilizations/enchantment/`, tags for the enchanting table, `M/military/gun/GunEnchantments.java`, `GunEnchantmentsGameTest`. Modify `Bullets`, `GunActions`.

- [ ] First values: Quick Hands reload -20 percent for each level; Ricochet 1 bounce for each level; Through Shot 1 more body for each level; Hellfire 4 seconds of fire; Frostbite slowness for 2 seconds for each level; Kickback push 0.6 for each level; Lucky Round 10 percent for each level; Ender Round cooldown 400 ticks.
- [ ] Game tests: one test for each enchantment with its value; `ricochetAndThroughShotExcludeEachOther`; `kickbackAndEnderRoundExcludeEachOther`; `enderRoundDoesNotEnterAProtectedKingdomInPeace`; `enderRoundStopsAtAWall`; `unbreakingAndMendingWork`; `soldierIgnoresGunEnchantments`. Commit.

### Task 4: Gunpowder factory

**Files:** Create `civ_building/gunpowder_factory.json`, `M/sim/economy/PowderStep.java`, `PowderStepTest`, a stand-in in `docs/template-dimensions.md` (11 by 11, 13 by 13, 15 by 15). Modify `Goods` (`POWDER`), `Effects` and `DefinitionCodecs.EFFECTS` (`powder_per_day`), `DailyStep`, `ResourcesViews`.

- [ ] Tests: `fullStaffMakes24`, `halfStaffMakes12`, `oneWoodAndOneOreMakeTwoPowder`, `noEnergyIsUsed`, `fullWarehouseStopsIt`, `refineryAndFactoryShareTheOreById` (building id order). The player can take 1 powder as 1 gunpowder item. The explosion of stored powder is a task of plan 12, because it needs structure damage. Commit.

### Task 5: Gunsmith

**Files:** Create `Job.GUNSMITH`, `civ_building/gunsmith_shop.json`, `M/sim/military/gun/Gunsmith.java`, `M/military/gun/GunsmithTrades.java`, `GunsmithTest`, `G/military/GunsmithGameTest.java`. Modify `JobTargets`, `JobAssigner`, `WorkSpots`, `CitizenLooks`, `MilitaryState` (experience and month of the last masterwork for each gunsmith).

**Produces:** `Gunsmith.level(int guns) -> 1..5` (first value: 0, 10, 30, 70, 150 guns made); `masterwork(state, SoldierId, long day) -> Optional<GunBuild>`.

- [ ] Tests: `higherLevelSellsBetterAttachments`; `levelFourMakesNoMasterwork`; `oneMasterworkInThirtyDays`; `masterworkHasANameAMarkAndOneMoreSlot`; `deadGunsmithLosesTheExperience`; `shopWithoutTheTopicSellsNothing`. Game tests: `sellsRepairsAndTakesAnOrder`, `workshopStandsAtTheTable`.
- [ ] Equipment of a full squad and work in an arsenal are step 14, because soldiers get guns there. Record this in the index. Commit.

**Proof:** all tests pass, the author approves the gun models and plays: parts, assemble, attach, enchant, buy.
