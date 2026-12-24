package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.world.MockPlayers;
import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class MusketGameTest {
	private static final int RELOAD_TICKS = 60;
	private static final int CARTRIDGES = 5;
	private static final int CARTRIDGE_SLOT = 8;

	private static ServerPlayer shooter(GameTestHelper context, int loaded) {
		ServerPlayer player = MockPlayers.make(context);
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(context.absoluteVec(new Vec3(4.5, 2, 4.5)));
		player.setNoGravity(true);
		player.setXRot(-90);
		player.getInventory().clearContent();
		ItemStack musket = new ItemStack(CivItems.MUSKET);
		new GunState(loaded, 0).writeTo(musket);
		player.setItemInHand(InteractionHand.MAIN_HAND, musket);
		player.getInventory().setItem(CARTRIDGE_SLOT, new ItemStack(CivItems.PAPER_CARTRIDGE, CARTRIDGES));
		return player;
	}

	private static int loaded(ServerPlayer player) {
		return GunState.of(player.getMainHandItem()).loaded();
	}

	private static int cartridges(ServerPlayer player) {
		return player.getInventory().getItem(CARTRIDGE_SLOT).getCount();
	}

	private static void assertReloadStops(GameTestHelper context, ServerPlayer player, Runnable interruption) {
		context.assertTrue(GunActions.startReload(player), "the reload starts");
		context.runAfterDelay(20, interruption);
		context.runAfterDelay(RELOAD_TICKS + 10, () -> {
			context.assertTrue(!GunActions.isReloading(player), "the reload stops");
			context.assertValueEqual(cartridges(player), CARTRIDGES, "cartridges");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void loadedMusketFiresOneTime(GameTestHelper context) {
		ServerPlayer player = shooter(context, 1);
		context.assertTrue(GunActions.fire(player, true), "the first shot fires");
		context.assertValueEqual(loaded(player), 0, "loaded");
		context.runAfterDelay(15, () -> {
			context.assertTrue(!GunActions.fire(player, true), "the gun is empty");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void emptyMusketDoesNotFire(GameTestHelper context) {
		context.assertTrue(!GunActions.fire(shooter(context, 0), true), "no shot");
		context.succeed();
	}

	@GameTest(maxTicks = 100)
	public void reloadTakesSixtyTicksAndOneCartridge(GameTestHelper context) {
		ServerPlayer player = shooter(context, 0);
		context.assertTrue(GunActions.startReload(player), "the reload starts");
		context.runAfterDelay(RELOAD_TICKS - 5, () -> {
			context.assertValueEqual(loaded(player), 0, "loaded before the end");
			context.assertValueEqual(cartridges(player), CARTRIDGES, "cartridges before the end");
		});
		context.runAfterDelay(RELOAD_TICKS + 5, () -> {
			context.assertValueEqual(loaded(player), 1, "loaded");
			context.assertValueEqual(cartridges(player), CARTRIDGES - 1, "cartridges");
			context.assertTrue(!GunActions.startReload(player), "a full gun does not reload");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 100)
	public void slotChangeStopsTheReload(GameTestHelper context) {
		ServerPlayer player = shooter(context, 0);
		ItemStack musket = player.getMainHandItem();
		assertReloadStops(context, player, () -> {
			player.getInventory().setSelectedSlot(3);
			context.runAfterDelay(5, () -> {
				context.assertValueEqual(GunState.of(musket), GunState.EMPTY, "state of the gun");
				player.getInventory().setSelectedSlot(0);
			});
		});
	}

	@GameTest(maxTicks = 100)
	public void dropStopsTheReload(GameTestHelper context) {
		ServerPlayer player = shooter(context, 0);
		assertReloadStops(context, player, () -> player.drop(true));
	}

	@GameTest(maxTicks = 100)
	public void deathStopsTheReload(GameTestHelper context) {
		ServerPlayer player = shooter(context, 0);
		assertReloadStops(context, player, () -> player.setHealth(0));
	}

	@GameTest(maxTicks = 40)
	public void twentyFireRequestsGiveOneShot(GameTestHelper context) {
		ServerPlayer player = shooter(context, 1);
		int shots = 0;
		for (int i = 0; i < 20; i++) {
			shots += GunActions.fire(player, false) ? 1 : 0;
		}
		context.assertValueEqual(shots, 1, "shots");
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void reloadNeedsACartridge(GameTestHelper context) {
		ServerPlayer player = shooter(context, 0);
		player.getInventory().setItem(CARTRIDGE_SLOT, ItemStack.EMPTY);
		context.assertTrue(!GunActions.startReload(player), "no cartridge, no reload");
		context.succeed();
	}

	@GameTest(maxTicks = 100)
	public void creativeNeedsNoCartridge(GameTestHelper context) {
		ServerPlayer player = shooter(context, 0);
		player.setGameMode(GameType.CREATIVE);
		player.getInventory().setItem(CARTRIDGE_SLOT, ItemStack.EMPTY);
		context.assertTrue(GunActions.startReload(player), "the reload starts");
		context.runAfterDelay(RELOAD_TICKS + 5, () -> {
			context.assertValueEqual(loaded(player), 1, "loaded");
			context.succeed();
		});
	}

	@GameTest(maxTicks = 40)
	public void musketDoesNotBreakBlocks(GameTestHelper context) {
		BlockPos block = new BlockPos(4, 2, 6);
		context.setBlock(block, Blocks.SHORT_GRASS);
		ServerPlayer player = shooter(context, 1);
		for (GameType mode : List.of(GameType.CREATIVE, GameType.SURVIVAL)) {
			player.setGameMode(mode);
			player.gameMode.handleBlockBreakAction(context.absolutePos(block),
				ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, 319, 0);
			player.gameMode.destroyBlock(context.absolutePos(block));
			context.assertBlockPresent(Blocks.SHORT_GRASS, block);
		}
		context.succeed();
	}

	@GameTest(maxTicks = 40)
	public void recipesGiveTheParts(GameTestHelper context) {
		Item none = Items.AIR;
		assertCraft(context, 3, 1, CivItems.GUN_BARREL, 1, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT);
		assertCraft(context, 3, 1, CivItems.FLINTLOCK, 1, Items.FLINT, Items.IRON_INGOT, Items.REDSTONE);
		assertCraft(context, 2, 2, CivItems.GUN_STOCK, 1, Items.OAK_PLANKS, Items.OAK_PLANKS, Items.OAK_PLANKS, none);
		assertCraft(context, 3, 2, CivItems.GUN_TABLE, 1, Items.IRON_INGOT, Items.IRON_INGOT, Items.IRON_INGOT,
			Items.OAK_PLANKS, Items.CRAFTING_TABLE, Items.BIRCH_PLANKS);
		assertCraft(context, 3, 1, CivItems.PAPER_CARTRIDGE, 4, Items.PAPER, Items.GUNPOWDER, Items.IRON_NUGGET);
		context.succeed();
	}

	private static void assertCraft(GameTestHelper context, int width, int height, Item result, int count, Item... grid) {
		CraftingInput input = CraftingInput.of(width, height, List.of(grid).stream().map(ItemStack::new).toList());
		ItemStack made = context.getLevel().getServer().getRecipeManager()
			.getRecipeFor(RecipeType.CRAFTING, input, context.getLevel())
			.map(recipe -> recipe.value().assemble(input))
			.orElse(ItemStack.EMPTY);
		context.assertTrue(made.is(result) && made.getCount() == count, "expected " + result + ", got " + made);
	}
}
