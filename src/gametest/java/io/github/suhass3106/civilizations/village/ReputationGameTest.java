package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.entity.ai.village.poi.PoiTypes;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.npc.wanderingtrader.WanderingTrader;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ReputationGameTest {
	private static final BlockPos BELL = new BlockPos(2, 1, 2);
	private static final BlockPos MOB = new BlockPos(3, 1, 3);
	private static final BlockPos CHEST = new BlockPos(4, 1, 2);
	private static final int MENU_ID = 7;

	private static BlockPos surfaceMob(GameTestHelper context) {
		BlockPos column = context.absolutePos(MOB);
		int surfaceY = context.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
		return context.relativePos(new BlockPos(column.getX(), surfaceY, column.getZ()));
	}

	private static CivWorldState state(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer()).state();
	}

	private static List<Village> villagesAt(GameTestHelper context, BlockPos relative) {
		BlockPos absolute = context.absolutePos(relative);
		Pos centre = new Pos(absolute.getX(), absolute.getY(), absolute.getZ());
		return state(context).villages.stream().filter(v -> v.centre.equals(centre)).toList();
	}

	private static ServerPlayer mockPlayer(GameTestHelper context) {
		return (ServerPlayer) context.makeMockServerPlayer(GameType.SURVIVAL);
	}

	private static void killAsPlayer(GameTestHelper context, ServerPlayer player, LivingEntity victim) {
		ServerLevel level = context.getLevel();
		victim.hurtServer(level, level.damageSources().playerAttack(player), 1000.0f);
	}

	private static void assertBellPoiExists(GameTestHelper context) {
		boolean exists = context.getLevel().getPoiManager()
			.findClosest(holder -> holder.is(PoiTypes.MEETING), context.absolutePos(BELL), 1, PoiManager.Occupancy.ANY)
			.isPresent();
		context.assertTrue(exists, "the bell point of interest exists");
	}

	private static void runAndForgetVillage(GameTestHelper context, ServerPlayer player, Consumer<ServerPlayer> action) {
		try {
			action.accept(player);
		} finally {
			List<Village> created = villagesAt(context, BELL);
			state(context).villages.removeAll(created);
		}
	}

	private static void withBellReady(GameTestHelper context, Consumer<ServerPlayer> action) {
		context.setBlock(BELL, Blocks.BELL);
		ServerPlayer player = mockPlayer(context);
		context.startSequence()
			.thenWaitUntil(() -> assertBellPoiExists(context))
			.thenExecute(() -> runAndForgetVillage(context, player, action))
			.thenSucceed();
	}

	private static void assertVillageAtBell(GameTestHelper context, ServerPlayer player, int reputation) {
		List<Village> found = villagesAt(context, BELL);
		context.assertValueEqual(found.size(), 1, "villages discovered at the bell");
		Village village = found.get(0);
		context.assertValueEqual(village.reputation.getOrDefault(new PlayerRef(player.getUUID()), 0), reputation, "player reputation");
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void surfaceKillNearBellGivesReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			Zombie zombie = context.spawnWithNoFreeWill(EntityTypes.ZOMBIE, surfaceMob(context));
			killAsPlayer(context, player, zombie);
			assertVillageAtBell(context, player, 3);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void deepKillNearBellGivesNothing(GameTestHelper context) {
		withBellReady(context, player -> {
			Zombie zombie = context.spawnWithNoFreeWill(EntityTypes.ZOMBIE, MOB);
			killAsPlayer(context, player, zombie);
			context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void villagerKillCostsReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			killAsPlayer(context, player, villager);
			assertVillageAtBell(context, player, -50);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void golemRepairCountsOnceForOneClick(GameTestHelper context) {
		withBellReady(context, player -> {
			IronGolem golem = context.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, MOB);
			golem.setHealth(golem.getMaxHealth() - 20.0f);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT));
			player.interactOn(golem, InteractionHand.MAIN_HAND, Vec3.ZERO);
			assertVillageAtBell(context, player, 5);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void failedGolemRepairGivesNothing(GameTestHelper context) {
		withBellReady(context, player -> {
			IronGolem golem = context.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, MOB);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT));
			player.interactOn(golem, InteractionHand.MAIN_HAND, Vec3.ZERO);
			context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void takingFromAChestCostsReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			chest.setItem(0, ItemStack.EMPTY);
			player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
			closeMenu(player);
			assertVillageAtBell(context, player, -5);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void automaticDrainOfAChestGivesNothing(GameTestHelper context) {
		withBellReady(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			chest.setItem(0, ItemStack.EMPTY);
			closeMenu(player);
			context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void openingAChestAndTakingNothingGivesNothing(GameTestHelper context) {
		withBellReady(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			closeMenu(player);
			context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void closingAnotherMenuAfterABlockedChestClickGivesNothing(GameTestHelper context) {
		context.setBlock(BELL, Blocks.BELL);
		ServerPlayer player = mockPlayer(context);
		ChestBlockEntity chest = placeFilledChest(context);
		context.setBlock(CHEST.above(), Blocks.STONE);
		context.startSequence()
			.thenWaitUntil(() -> assertBellPoiExists(context))
			.thenExecute(() -> clickChest(context, player))
			.thenIdle(2)
			.thenExecute(() -> runAndForgetVillage(context, player, forgetful -> {
				chest.setItem(0, ItemStack.EMPTY);
				openMenu(forgetful, new CraftingMenu(MENU_ID + 1, forgetful.getInventory(), ContainerLevelAccess.NULL));
				closeMenu(forgetful);
				context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
			}))
			.thenSucceed();
	}

	private static int amount(GameTestHelper context, ReputationEvent event) {
		return CivServer.get(context.getLevel().getServer()).reputationAmounts().amount(event);
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void tradeGivesReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			villager.setTradingPlayer(player);
			ReputationListeners.onTrade(villager);
			assertVillageAtBell(context, player, amount(context, ReputationEvent.TRADE));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void completedTradeReachesTheListenerThroughTheMixin(GameTestHelper context) {
		withBellReady(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			villager.setTradingPlayer(player);
			villager.notifyTrade(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.BREAD), 10, 1, 0.05f));
			assertVillageAtBell(context, player, amount(context, ReputationEvent.TRADE));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void wanderingTraderGivesNoReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			WanderingTrader trader = context.spawnWithNoFreeWill(EntityTypes.WANDERING_TRADER, MOB);
			trader.setTradingPlayer(player);
			ReputationListeners.onTrade(trader);
			context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void hurtVillagerLosesReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			ServerLevel level = context.getLevel();
			villager.hurtServer(level, level.damageSources().playerAttack(player), 1.0f);
			assertVillageAtBell(context, player, amount(context, ReputationEvent.HURT_VILLAGER));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void killGolemLosesReputation(GameTestHelper context) {
		withBellReady(context, player -> {
			IronGolem golem = context.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, MOB);
			killAsPlayer(context, player, golem);
			assertVillageAtBell(context, player, amount(context, ReputationEvent.KILL_GOLEM));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void takeThenDisconnectIsPenalised(GameTestHelper context) {
		withBellReady(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			chest.setItem(0, ItemStack.EMPTY);
			player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
			ContainerWatcher.onDisconnect(player);
			assertVillageAtBell(context, player, amount(context, ReputationEvent.TAKE_FROM_CONTAINER));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void otherMenuSameTickIsIgnored(GameTestHelper context) {
		withBellReady(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			clickChest(context, player);
			openMenu(player, new CraftingMenu(MENU_ID, player.getInventory(), ContainerLevelAccess.NULL));
			chest.setItem(0, ItemStack.EMPTY);
			closeMenu(player);
			context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void disconnectClearsState(GameTestHelper context) {
		withBellReady(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			ContainerWatcher.onDisconnect(player);
			chest.setItem(0, ItemStack.EMPTY);
			closeMenu(player);
			context.assertValueEqual(villagesAt(context, BELL).size(), 0, "villages discovered at the bell");
		});
	}

	private static ChestBlockEntity placeFilledChest(GameTestHelper context) {
		context.setBlock(CHEST, Blocks.CHEST);
		ChestBlockEntity chest = (ChestBlockEntity) context.getLevel().getBlockEntity(context.absolutePos(CHEST));
		chest.setItem(0, new ItemStack(Items.DIAMOND, 5));
		return chest;
	}

	private static void clickChest(GameTestHelper context, ServerPlayer player) {
		BlockPos chest = context.absolutePos(CHEST);
		BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(chest), Direction.UP, chest, false);
		UseBlockCallback.EVENT.invoker().interact(player, context.getLevel(), InteractionHand.MAIN_HAND, hit);
	}

	private static void openChest(GameTestHelper context, ServerPlayer player, ChestBlockEntity chest) {
		clickChest(context, player);
		openMenu(player, ChestMenu.threeRows(MENU_ID, player.getInventory(), chest));
	}

	private static void openMenu(ServerPlayer player, AbstractContainerMenu menu) {
		player.containerMenu = menu;
		ContainerWatcher.onMenuOpened(player);
	}

	private static void closeMenu(ServerPlayer player) {
		ContainerWatcher.onMenuClosed(player);
		player.containerMenu = player.inventoryMenu;
	}
}
