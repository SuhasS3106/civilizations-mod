# 0045. The flag is crafted by a menu hook

## Context

A settlement flag needs a different amount of each good. A king pays 16 of each slot. A player with no kingdom pays 64 of each slot. A Minecraft recipe file does not know the player. Thus, a recipe file cannot give two amounts.

The crafting table menu knows the player. The recipe book does not show the flag, so the royal screen shows the layout and the amount for the player.

The result slot removes one item of each slot for each craft. A shift-click craft runs the removal in a loop. Each removal starts a new check of the grid. The cost of each flag must be paid in full.

## Decision

The flag has no recipe file. Two mixins work on the crafting table menu:

- `CraftingMenuMixin` runs at the end of `slotChangedCraftingGrid`. If the grid matches the layout for the amount of the player, it puts the flag in the result slot and sends the menu to the client.
- `ResultSlotMixin` runs at the start of `onTake`. For a flag, it removes `perSlot - 1` from each grid slot. The vanilla code removes the last item.

The amount `perSlot` is read once at the start of each `onTake` call, so that the checks inside the vanilla removal do not change it.

A crafter block uses a different menu. It does not run these mixins, so it never makes a flag.

## Consequences

- The flag code is small. It needs no new recipe type and no data pack change.
- The recipe book does not list the flag. The screens must show the layout.
- The mixins depend on the vanilla method names `slotChangedCraftingGrid` and `onTake`. A game update can break them. The game tests `kingPaysSixteen` and `shiftClickPaysForEachFlag` detect a break.
- The bound kingdom is stored in the item component `civilizations:flag_kingdom`.
