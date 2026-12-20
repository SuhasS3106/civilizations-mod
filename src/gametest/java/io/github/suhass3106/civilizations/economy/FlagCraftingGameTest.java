package io.github.suhass3106.civilizations.economy;

import io.github.suhass3106.civilizations.block.FlagItem;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.CrafterMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FlagCraftingGameTest {
	private static final int MENU_ID = 91;
	private static final int KING_VILLAGE_ID = 900;
	private static final List<Item> LAYOUT = List.of(
		Items.IRON_INGOT, Items.BREAD, Items.IRON_INGOT,
		Items.BREAD, Items.GOLD_INGOT, Items.BREAD,
		Items.OAK_LOG, Items.OAK_LOG, Items.OAK_LOG);

	private static CivWorldState state(GameTestHelper h) {
		return CivServer.get(h.getLevel().getServer()).state();
	}

	private static void forgetKing(GameTestHelper h) {
		CivWorldState state = state(h);
		state.kingdoms.removeIf(k -> k.villageIds.contains(KING_VILLAGE_ID));
		state.villages.removeIf(v -> v.id == KING_VILLAGE_ID);
	}

	private static ServerPlayer kingPlayer(GameTestHelper h) {
		ServerPlayer player = h.makeMockServerPlayerInLevel();
		forgetKing(h);
		Village village = new Village(KING_VILLAGE_ID, "Flag king", new Pos(0, 64, 0), KING_VILLAGE_ID);
		state(h).villages.add(village);
		TestKingdoms.ruled(state(h), village, new PlayerRef(player.getUUID()));
		return player;
	}

	private static CraftingMenu craftingMenu(GameTestHelper h, ServerPlayer player) {
		ContainerLevelAccess access = ContainerLevelAccess.create(h.getLevel(), h.absolutePos(BlockPos.ZERO));
		CraftingMenu menu = new CraftingMenu(MENU_ID, player.getInventory(), access);
		player.containerMenu = menu;
		return menu;
	}

	private static void fillLayout(CraftingMenu menu, int count) {
		List<Slot> grid = menu.getInputGridSlots();
		for (int i = 0; i < LAYOUT.size(); i++) {
			grid.get(i).set(new ItemStack(LAYOUT.get(i), count));
		}
	}

	private static ItemStack result(CraftingMenu menu) {
		return menu.getResultSlot().getItem();
	}

	private static boolean isFlag(ItemStack stack) {
		return stack.is(CivItems.FLAG);
	}

	@GameTest(setupTicks = 0)
	public void kingPaysSixteen(GameTestHelper h) {
		CraftingMenu menu = craftingMenu(h, kingPlayer(h));
		fillLayout(menu, 15);
		h.assertValueEqual(isFlag(result(menu)), false, "fifteen is not enough for a king");
		fillLayout(menu, 16);
		h.assertValueEqual(isFlag(result(menu)), true, "sixteen makes a king's flag");
		forgetKing(h);
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void kinglessPaysSixtyFour(GameTestHelper h) {
		CraftingMenu menu = craftingMenu(h, h.makeMockServerPlayerInLevel());
		fillLayout(menu, 16);
		h.assertValueEqual(isFlag(result(menu)), false, "sixteen is not enough without a kingdom");
		fillLayout(menu, 64);
		h.assertValueEqual(isFlag(result(menu)), true, "sixty-four makes a flag without a kingdom");
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void kingFlagIsBound(GameTestHelper h) {
		ServerPlayer player = kingPlayer(h);
		Kingdom kingdom = Kingdoms.ruledBy(state(h), new PlayerRef(player.getUUID())).orElseThrow();
		CraftingMenu menu = craftingMenu(h, player);
		fillLayout(menu, 16);
		h.assertValueEqual(result(menu).get(FlagItem.FLAG_KINGDOM), kingdom.id, "the flag is bound to the kingdom");
		forgetKing(h);
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void shiftClickPaysForEachFlag(GameTestHelper h) {
		ServerPlayer player = kingPlayer(h);
		CraftingMenu menu = craftingMenu(h, player);
		fillLayout(menu, 32);
		h.assertValueEqual(isFlag(result(menu)), true, "thirty-two offers a king's flag");
		menu.clicked(CraftingMenu.RESULT_SLOT, 0, ContainerInput.QUICK_MOVE, player);
		int flags = 0;
		for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
			if (isFlag(player.getInventory().getItem(i))) {
				flags++;
			}
		}
		h.assertValueEqual(flags, 2, "shift-click crafts two flags from thirty-two per slot");
		for (Slot slot : menu.getInputGridSlots()) {
			h.assertValueEqual(slot.getItem().getCount(), 0, "shift-click drains each grid slot");
		}
		h.assertValueEqual(result(menu).isEmpty(), true, "result slot is empty after draining grid");
		forgetKing(h);
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void directTakePaysPerSlot(GameTestHelper h) {
		ServerPlayer player = kingPlayer(h);
		CraftingMenu menu = craftingMenu(h, player);
		fillLayout(menu, 32);
		menu.clicked(CraftingMenu.RESULT_SLOT, 0, ContainerInput.PICKUP, player);
		h.assertValueEqual(isFlag(menu.getCarried()), true, "direct click picks up one flag");
		for (Slot slot : menu.getInputGridSlots()) {
			h.assertValueEqual(slot.getItem().getCount(), 16, "direct click deducts sixteen from each slot");
		}
		h.assertValueEqual(isFlag(result(menu)), true, "remaining sixteen still offers a flag");
		forgetKing(h);
		h.succeed();
	}

	@GameTest(setupTicks = 0)
	public void crafterMakesNothing(GameTestHelper h) {
		ServerPlayer player = kingPlayer(h);
		CrafterMenu crafter = new CrafterMenu(MENU_ID, player.getInventory());
		List<Slot> grid = crafter.slots.subList(0, 9);
		for (int i = 0; i < LAYOUT.size(); i++) {
			grid.get(i).set(new ItemStack(LAYOUT.get(i), 64));
		}
		for (Slot slot : crafter.slots) {
			h.assertValueEqual(isFlag(slot.getItem()), false, "a crafter never makes a flag");
		}
		forgetKing(h);
		h.succeed();
	}
}
