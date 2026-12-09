package io.github.suhass3106.civilizations.economy;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class BellGameTest {
	private static final BlockPos BELL = new BlockPos(2, 1, 2);
	private static final BlockPos PLAYER_SPOT = new BlockPos(2, 1, 4);
	private static final int CROWN_SLOT = 20;
	private static final int OVERSIZED_WITHDRAWAL = 128;

	private static ServerPlayer mockPlayer(GameTestHelper context) {
		ServerPlayer player = context.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		player.setPos(Vec3.atBottomCenterOf(context.absolutePos(PLAYER_SPOT)));
		return player;
	}

	private static Village rule(GameTestHelper context, ServerPlayer player, long treasury) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		BlockPos bell = context.absolutePos(BELL);
		Village village = new Village(9000, "Test village", new Pos(bell.getX(), bell.getY(), bell.getZ()), 1L);
		village.status = Village.Status.RULED;
		village.treasury.deposit(treasury);
		Kingdom kingdom = new Kingdom(9000);
		kingdom.rulers.add(new PlayerRef(player.getUUID()));
		kingdom.villageIds.add(village.id);
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		return village;
	}

	private static void forget(GameTestHelper context, Village village) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.remove(village);
		state.kingdoms.removeIf(kingdom -> kingdom.id == 9000);
	}

	private static InteractionResult useBell(GameTestHelper context, ServerPlayer player) {
		BlockPos bell = context.absolutePos(BELL);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(bell), Direction.UP, bell, false);
		return UseBlockCallback.EVENT.invoker().interact(player, context.getLevel(), InteractionHand.MAIN_HAND, hit);
	}

	private static void fillInventoryExcept(ServerPlayer player, int... free) {
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			player.getInventory().setItem(slot, new ItemStack(Items.DIRT, 64));
		}
		for (int slot : free) {
			player.getInventory().setItem(slot, ItemStack.EMPTY);
		}
	}

	private static int crownsHeld(ServerPlayer player) {
		int total = 0;
		for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
			ItemStack stack = player.getInventory().getItem(slot);
			if (stack.is(CivItems.CROWN)) {
				total += stack.getCount();
			}
		}
		return total;
	}

	private static int crownsOnGround(GameTestHelper context, ServerPlayer player) {
		return context.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(player.blockPosition()).inflate(4))
			.stream()
			.filter(item -> item.getItem().is(CivItems.CROWN))
			.mapToInt(item -> item.getItem().getCount())
			.sum();
	}

	@GameTest(setupTicks = 0)
	public void withdrawWithFullInventoryDropsTheRest(GameTestHelper context) {
		context.setBlock(BELL, Blocks.BELL);
		ServerPlayer player = mockPlayer(context);
		Village village = rule(context, player, 200);
		int original = CivilizationsMod.CONFIG.withdrawStack();
		try {
			CivilizationsMod.CONFIG.withdrawStack(OVERSIZED_WITHDRAWAL);
			fillInventoryExcept(player, 0);
			player.getInventory().setItem(CROWN_SLOT, new ItemStack(CivItems.CROWN, 60));
			player.setShiftKeyDown(true);
			InteractionResult result = useBell(context, player);
			context.assertTrue(result == InteractionResult.SUCCESS, "the bell use succeeds");
			context.assertValueEqual(village.treasury.balance(), 200L - OVERSIZED_WITHDRAWAL, "treasury balance");
			context.assertValueEqual(crownsHeld(player), 64 + 64, "crowns held");
			context.assertValueEqual(crownsOnGround(context, player), OVERSIZED_WITHDRAWAL - 4 - 64, "crowns on the ground");
		} finally {
			CivilizationsMod.CONFIG.withdrawStack(original);
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void withdrawIntoRoomGivesAllCrownsAndDropsNothing(GameTestHelper context) {
		context.setBlock(BELL, Blocks.BELL);
		ServerPlayer player = mockPlayer(context);
		Village village = rule(context, player, 100);
		try {
			fillInventoryExcept(player, 0);
			player.setShiftKeyDown(true);
			useBell(context, player);
			context.assertValueEqual(village.treasury.balance(), 36L, "treasury balance");
			context.assertValueEqual(crownsHeld(player), 64, "crowns held");
			context.assertValueEqual(crownsOnGround(context, player), 0, "crowns on the ground");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void depositTakesTheWholeStack(GameTestHelper context) {
		context.setBlock(BELL, Blocks.BELL);
		ServerPlayer player = mockPlayer(context);
		Village village = rule(context, player, 5);
		try {
			player.getInventory().setItem(0, new ItemStack(CivItems.CROWN, 30));
			InteractionResult result = useBell(context, player);
			context.assertTrue(result == InteractionResult.SUCCESS, "the bell use succeeds");
			context.assertValueEqual(village.treasury.balance(), 35L, "treasury balance");
			context.assertTrue(player.getMainHandItem().isEmpty(), "the main hand is empty");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void emeraldsAreExchanged(GameTestHelper context) {
		context.setBlock(BELL, Blocks.BELL);
		ServerPlayer player = mockPlayer(context);
		Village village = rule(context, player, 0);
		try {
			player.getInventory().setItem(0, new ItemStack(Items.EMERALD, 3));
			useBell(context, player);
			context.assertValueEqual(village.treasury.balance(), 3 * CivilizationsMod.CONFIG.emeraldRate(), "treasury balance");
			context.assertTrue(player.getMainHandItem().isEmpty(), "the main hand is empty");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void aNonRulerRingsTheBellNormally(GameTestHelper context) {
		context.setBlock(BELL, Blocks.BELL);
		ServerPlayer ruler = mockPlayer(context);
		ServerPlayer stranger = mockPlayer(context);
		Village village = rule(context, ruler, 100);
		try {
			stranger.getInventory().setItem(0, new ItemStack(CivItems.CROWN, 30));
			InteractionResult result = useBell(context, stranger);
			context.assertTrue(result == InteractionResult.PASS, "the bell use passes");
			context.assertValueEqual(village.treasury.balance(), 100L, "treasury balance");
			context.assertValueEqual(stranger.getMainHandItem().getCount(), 30, "crowns kept");
		} finally {
			forget(context, village);
		}
		context.succeed();
	}
}
