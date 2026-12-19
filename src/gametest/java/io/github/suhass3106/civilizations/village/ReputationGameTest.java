package io.github.suhass3106.civilizations.village;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.reputation.ReputationEvent;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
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
	private static final int VILLAGE_ID = 9250;

	private static BlockPos surfaceMob(GameTestHelper context) {
		BlockPos column = context.absolutePos(MOB);
		int surfaceY = context.getLevel().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
		return context.relativePos(new BlockPos(column.getX(), surfaceY, column.getZ()));
	}

	private static CivWorldState state(GameTestHelper context) {
		return CivServer.get(context.getLevel().getServer()).state();
	}

	private static ServerPlayer mockPlayer(GameTestHelper context) {
		return (ServerPlayer) context.makeMockServerPlayer(GameType.SURVIVAL);
	}

	private static void killAsPlayer(GameTestHelper context, ServerPlayer player, LivingEntity victim) {
		ServerLevel level = context.getLevel();
		victim.hurtServer(level, level.damageSources().playerAttack(player), 1000.0f);
	}

	private static void runInVillage(GameTestHelper context, ServerPlayer player, Consumer<ServerPlayer> action) {
		BlockPos bell = context.absolutePos(BELL);
		Village village = new Village(VILLAGE_ID, "Reputation village", new Pos(bell.getX(), bell.getY(), bell.getZ()), 1L);
		village.buildRadius = 8;
		TestKingdoms.npc(state(context), village);
		try {
			action.accept(player);
		} finally {
			TestKingdoms.remove(state(context), village);
		}
	}

	private static void inVillage(GameTestHelper context, Consumer<ServerPlayer> action) {
		runInVillage(context, mockPlayer(context), action);
		context.succeed();
	}

	private static void assertReputation(GameTestHelper context, ServerPlayer player, int reputation) {
		Village village = state(context).villages.stream().filter(v -> v.id == VILLAGE_ID).findFirst().orElseThrow();
		context.assertValueEqual(village.reputation.getOrDefault(new PlayerRef(player.getUUID()), 0), reputation, "player reputation");
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void eventAtABellOutsideAllVillagesMakesNoVillage(GameTestHelper context) {
		context.setBlock(BELL, Blocks.BELL);
		CivWorldState before = state(context).copy();
		ReputationListeners.record(context.getLevel(), mockPlayer(context), context.absolutePos(BELL).offset(0, 0, 5000),
			ReputationEvent.TRADE);
		context.assertValueEqual(state(context), before, "state after the event");
		context.succeed();
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void surfaceKillNearBellGivesReputation(GameTestHelper context) {
		inVillage(context, player -> {
			Zombie zombie = context.spawnWithNoFreeWill(EntityTypes.ZOMBIE, surfaceMob(context));
			killAsPlayer(context, player, zombie);
			assertReputation(context, player, 3);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void deepKillNearBellGivesNothing(GameTestHelper context) {
		inVillage(context, player -> {
			Zombie zombie = context.spawnWithNoFreeWill(EntityTypes.ZOMBIE, MOB);
			killAsPlayer(context, player, zombie);
			assertReputation(context, player, 0);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void villagerKillCostsReputation(GameTestHelper context) {
		inVillage(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			killAsPlayer(context, player, villager);
			assertReputation(context, player, -50);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void golemRepairCountsOnceForOneClick(GameTestHelper context) {
		inVillage(context, player -> {
			IronGolem golem = context.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, MOB);
			golem.setHealth(golem.getMaxHealth() - 20.0f);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT));
			player.interactOn(golem, InteractionHand.MAIN_HAND, Vec3.ZERO);
			assertReputation(context, player, 5);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void failedGolemRepairGivesNothing(GameTestHelper context) {
		inVillage(context, player -> {
			IronGolem golem = context.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, MOB);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_INGOT));
			player.interactOn(golem, InteractionHand.MAIN_HAND, Vec3.ZERO);
			assertReputation(context, player, 0);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void takingFromAChestCostsReputation(GameTestHelper context) {
		inVillage(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			chest.setItem(0, ItemStack.EMPTY);
			player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
			closeMenu(player);
			assertReputation(context, player, -5);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void automaticDrainOfAChestGivesNothing(GameTestHelper context) {
		inVillage(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			chest.setItem(0, ItemStack.EMPTY);
			closeMenu(player);
			assertReputation(context, player, 0);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void openingAChestAndTakingNothingGivesNothing(GameTestHelper context) {
		inVillage(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			closeMenu(player);
			assertReputation(context, player, 0);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void closingAnotherMenuAfterABlockedChestClickGivesNothing(GameTestHelper context) {
		ServerPlayer player = mockPlayer(context);
		ChestBlockEntity chest = placeFilledChest(context);
		context.setBlock(CHEST.above(), Blocks.STONE);
		context.startSequence()
			.thenExecute(() -> clickChest(context, player))
			.thenIdle(2)
			.thenExecute(() -> runInVillage(context, player, forgetful -> {
				chest.setItem(0, ItemStack.EMPTY);
				openMenu(forgetful, new CraftingMenu(MENU_ID + 1, forgetful.getInventory(), ContainerLevelAccess.NULL));
				closeMenu(forgetful);
				assertReputation(context, forgetful, 0);
			}))
			.thenSucceed();
	}

	private static int amount(GameTestHelper context, ReputationEvent event) {
		return CivServer.get(context.getLevel().getServer()).reputationAmounts().amount(event);
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void tradeGivesReputation(GameTestHelper context) {
		inVillage(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			villager.setTradingPlayer(player);
			ReputationListeners.onTrade(villager);
			assertReputation(context, player, amount(context, ReputationEvent.TRADE));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void completedTradeReachesTheListenerThroughTheMixin(GameTestHelper context) {
		inVillage(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			villager.setTradingPlayer(player);
			villager.notifyTrade(new MerchantOffer(new ItemCost(Items.EMERALD), new ItemStack(Items.BREAD), 10, 1, 0.05f));
			assertReputation(context, player, amount(context, ReputationEvent.TRADE));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void wanderingTraderGivesNoReputation(GameTestHelper context) {
		inVillage(context, player -> {
			WanderingTrader trader = context.spawnWithNoFreeWill(EntityTypes.WANDERING_TRADER, MOB);
			trader.setTradingPlayer(player);
			ReputationListeners.onTrade(trader);
			assertReputation(context, player, 0);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void hurtVillagerLosesReputation(GameTestHelper context) {
		inVillage(context, player -> {
			Villager villager = context.spawnWithNoFreeWill(EntityTypes.VILLAGER, MOB);
			ServerLevel level = context.getLevel();
			villager.hurtServer(level, level.damageSources().playerAttack(player), 1.0f);
			assertReputation(context, player, amount(context, ReputationEvent.HURT_VILLAGER));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void killGolemLosesReputation(GameTestHelper context) {
		inVillage(context, player -> {
			IronGolem golem = context.spawnWithNoFreeWill(EntityTypes.IRON_GOLEM, MOB);
			killAsPlayer(context, player, golem);
			assertReputation(context, player, amount(context, ReputationEvent.KILL_GOLEM));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void takeThenDisconnectIsPenalised(GameTestHelper context) {
		inVillage(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			chest.setItem(0, ItemStack.EMPTY);
			player.getInventory().add(new ItemStack(Items.DIAMOND, 5));
			ContainerWatcher.onDisconnect(player);
			assertReputation(context, player, amount(context, ReputationEvent.TAKE_FROM_CONTAINER));
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void otherMenuSameTickIsIgnored(GameTestHelper context) {
		inVillage(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			clickChest(context, player);
			openMenu(player, new CraftingMenu(MENU_ID, player.getInventory(), ContainerLevelAccess.NULL));
			chest.setItem(0, ItemStack.EMPTY);
			closeMenu(player);
			assertReputation(context, player, 0);
		});
	}

	@GameTest(environment = "civilizations:reputation", setupTicks = 0)
	public void disconnectClearsState(GameTestHelper context) {
		inVillage(context, player -> {
			ChestBlockEntity chest = placeFilledChest(context);
			openChest(context, player, chest);
			ContainerWatcher.onDisconnect(player);
			chest.setItem(0, ItemStack.EMPTY);
			closeMenu(player);
			assertReputation(context, player, 0);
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
