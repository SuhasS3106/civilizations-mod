package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.military.gun.GunOrder;
import io.github.suhass3106.civilizations.military.gun.GunParts;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.gun.GunBuild;
import io.github.suhass3106.civilizations.sim.military.gun.GunsmithWork;
import io.github.suhass3106.civilizations.sim.research.ResearchState;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.clock.WorldClock;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;

public final class GunsmithGameTest {
	private static final int FIRST_ID = 9871;
	private static final int DAY = 24000;
	private static final int MORNING = 3000;
	private static final int RESULT_SLOT = 2;
	private static final BlockPos CORNER = new BlockPos(12, 1, 12);
	private static final BlockPos TABLE = CORNER.offset(2, 0, 2);

	private record Shop(Village village, Citizen smith, CitizenEntity body) {
	}

	private static void morning(GameTestHelper context) {
		MinecraftServer server = context.getLevel().getServer();
		CivServer civ = CivServer.get(server);
		boolean wasPaused = civ.clock().paused();
		civ.clock().pause();
		TestCleanup.onFinish(context, () -> {
			civ.clock().simTime(civ.worldTime(server));
			if (!wasPaused) {
				civ.clock().resume();
			}
		});
		Holder<WorldClock> clock = server.registryAccess().get(WorldClocks.OVERWORLD).orElseThrow();
		long now = Math.floorMod(server.overworld().getOverworldClockTime(), DAY);
		server.clockManager().addTicks(clock, (int) Math.floorMod(MORNING - now, DAY));
	}

	private static Shop shop(GameTestHelper context, int number, BlockPos start) {
		ServerLevel level = context.getLevel();
		CivWorldState state = CivServer.get(level.getServer()).state();
		BlockPos centre = context.absolutePos(new BlockPos(4, 1, 4));
		Village village = TestVillages.contented(level.getServer(), FIRST_ID + number,
			new Pos(centre.getX(), centre.getY(), centre.getZ()));
		village.buildRadius = 20;
		village.stockpile.setCapacity(1000);
		int kingdom = Kingdoms.of(state, village.id).orElseThrow().id;
		ResearchState research = new ResearchState();
		research.finished.add(CivilizationsMod.GUNS.shop().topic());
		state.military.research.put(kingdom, research);

		BlockPos corner = context.absolutePos(CORNER);
		Set<Pos> footprint = new HashSet<>();
		for (int x = 0; x < 5; x++) {
			for (int z = 0; z < 5; z++) {
				footprint.add(new Pos(corner.getX() + x, corner.getY(), corner.getZ() + z));
			}
		}
		Building building = new Building(village.newId(), "civilizations:gunsmith_shop", 1,
			new Pos(corner.getX(), corner.getY(), corner.getZ()), 0, footprint, 0, 1);
		village.buildings.add(building);
		village.buildingEffects.put(building.id(), new Effects(0, 1, 0, 0, false, 0, 0, null, 0, 0, 0, 1));
		context.setBlock(TABLE, CivBlocks.GUN_TABLE);

		Citizen smith = new Citizen(village.newId(), "Aldric", false, false);
		smith.job = Job.GUNSMITH;
		smith.jobOverride = Job.GUNSMITH;
		smith.workplaceId = building.id();
		village.citizens.add(smith);

		CitizenEntity body = CivEntities.CITIZEN.create(level, EntitySpawnReason.EVENT);
		body.bind(village.id, smith.id);
		BlockPos feet = context.absolutePos(start);
		body.setPos(feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5);
		body.setPersistenceRequired();
		level.addFreshEntity(body);
		body.show(smith);
		TestCleanup.onFinish(context, () -> {
			body.discard();
			state.military.research.remove(kingdom);
			state.military.gunsmiths.remove(new SoldierId(village.id, smith.id));
			TestKingdoms.remove(state, village);
		});
		return new Shop(village, smith, body);
	}

	private static ServerPlayer customer(GameTestHelper context, CitizenEntity smith) {
		ServerPlayer player = MockPlayers.make(context);
		player.setNoGravity(true);
		player.setPos(smith.getX() + 1, smith.getY(), smith.getZ());
		player.getInventory().clearContent();
		return player;
	}

	private static MerchantMenu open(GameTestHelper context, ServerPlayer player, CitizenEntity smith) {
		player.closeContainer();
		smith.mobInteract(player, InteractionHand.MAIN_HAND);
		context.assertTrue(player.containerMenu instanceof MerchantMenu, "the shop opens");
		return (MerchantMenu) player.containerMenu;
	}

	private static ItemStack buy(GameTestHelper context, ServerPlayer player, MerchantMenu menu, Predicate<MerchantOffer> wanted) {
		int index = IntStream.range(0, menu.getOffers().size())
			.filter(i -> wanted.test(menu.getOffers().get(i))).findFirst().orElse(-1);
		context.assertTrue(index >= 0, "the offer is there");
		menu.setSelectionHint(index);
		menu.tryMoveItems(index);
		ItemStack result = menu.getSlot(RESULT_SLOT).getItem().copy();
		menu.clicked(RESULT_SLOT, 0, ContainerInput.QUICK_MOVE, player);
		return result;
	}

	@GameTest(environment = "civilizations:gunsmith", maxTicks = 200)
	public void sellsRepairsAndTakesAnOrder(GameTestHelper context) {
		TestVillages.floor(context);
		morning(context);
		Shop shop = shop(context, 0, new BlockPos(4, 1, 4));
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		SoldierId id = new SoldierId(shop.village().id, shop.smith().id);
		state.military.gunsmiths.put(id, GunsmithWork.NEW.made(10));
		shop.village().stockpile.add("civilizations:musket", 1);
		shop.village().stockpile.add(Goods.METAL, 4);
		shop.village().stockpile.add(Goods.WOOD, 2);

		ServerPlayer player = customer(context, shop.body());
		player.getInventory().add(new ItemStack(Items.EMERALD, 64));
		ItemStack worn = GunParts.gun(GunBuild.plain("civilizations:pistol"));
		worn.setDamageValue(200);
		player.getInventory().add(worn);

		MerchantMenu menu = open(context, player, shop.body());
		buy(context, player, menu, offer -> offer.getResult().is(CivItems.MUSKET));
		context.assertValueEqual(shop.village().stockpile.count("civilizations:musket"), 0L, "muskets in the storage");
		buy(context, player, menu, offer -> offer.getResult().is(CivItems.MUSKET));
		context.assertValueEqual(player.getInventory().countItem(CivItems.MUSKET), 1, "muskets of the player");

		ItemStack repaired = buy(context, player, menu, offer -> offer.getResult().is(CivItems.PISTOL)
			&& offer.getItemCostA().item().value() == CivItems.PISTOL);
		context.assertTrue(repaired.is(CivItems.PISTOL) && !repaired.isDamaged(), "the pistol is repaired");
		context.assertValueEqual(player.getInventory().countItem(CivItems.PISTOL), 1, "pistols of the player");

		buy(context, player, menu, offer -> offer.getResult().is(CivItems.GUN_ORDER));
		context.assertValueEqual(shop.village().stockpile.count(Goods.METAL), 0L, "metal after the order");
		context.assertValueEqual(state.military.gunsmiths.get(id).gunsMade(), 11, "guns made");
		player.closeContainer();
		menu = open(context, player, shop.body());
		buy(context, player, menu, offer -> offer.getItemCostA().item().value() == CivItems.GUN_ORDER);
		player.closeContainer();
		context.assertValueEqual(player.getInventory().countItem(CivItems.GUN_ORDER), 1, "orders that are not ready");

		ItemStack slip = slip(player);
		GunOrder order = slip.get(GunOrder.TYPE);
		slip.set(GunOrder.TYPE, new GunOrder(order.villageId(), 0, order.build()));
		menu = open(context, player, shop.body());
		ItemStack ordered = buy(context, player, menu, offer -> offer.getItemCostA().item().value() == CivItems.GUN_ORDER);
		context.assertValueEqual(GunParts.build(ordered).orElseThrow().attachments().get("barrel"),
			"civilizations:bayonet", "the attachment of the ordered gun");
		context.assertValueEqual(player.getInventory().countItem(CivItems.GUN_ORDER), 0, "orders of the player");
		player.closeContainer();
		context.succeed();
	}

	private static ItemStack slip(ServerPlayer player) {
		return player.getInventory().getNonEquipmentItems().stream().filter(stack -> stack.is(CivItems.GUN_ORDER))
			.findFirst().orElseThrow();
	}

	@GameTest(environment = "civilizations:gunsmith", maxTicks = 200)
	public void masterworkIsSoldOneTime(GameTestHelper context) {
		TestVillages.floor(context);
		morning(context);
		Shop shop = shop(context, 1, new BlockPos(4, 1, 4));
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		SoldierId id = new SoldierId(shop.village().id, shop.smith().id);
		GunBuild build = GunBuild.plain("civilizations:musket").masterwork("Old Thunder", "Aldric");
		state.military.gunsmiths.put(id, GunsmithWork.NEW.made(150).finished(build, 1));
		ServerPlayer player = customer(context, shop.body());
		player.getInventory().add(new ItemStack(Items.EMERALD, 64));
		player.getInventory().add(new ItemStack(Items.EMERALD, 64));
		MerchantMenu menu = open(context, player, shop.body());
		ItemStack bought = buy(context, player, menu, offer -> !offer.getCostB().isEmpty());
		context.assertValueEqual(bought.getHoverName().getString(), "Old Thunder", "the name of the gun");
		player.closeContainer();
		context.assertValueEqual(player.getInventory().countItem(Items.EMERALD), 32, "emeralds that stay");
		context.assertTrue(state.military.gunsmiths.get(id).masterwork().isEmpty(), "the masterwork is sold");
		context.succeed();
	}

	@GameTest(environment = "civilizations:gunsmith", setupTicks = 0, maxTicks = 100000)
	public void workshopStandsAtTheTable(GameTestHelper context) {
		TestVillages.floor(context);
		AtomicReference<Shop> shop = new AtomicReference<>();
		context.startSequence()
			.thenWaitUntil(() -> TestVillages.assertEntityTicking(context))
			.thenExecute(() -> {
				morning(context);
				shop.set(shop(context, 2, new BlockPos(4, 1, 4)));
			})
			.thenWaitUntil(() -> {
				BlockPos table = context.absolutePos(TABLE);
				CitizenEntity body = shop.get().body();
				double distance = Math.hypot(body.getX() - (table.getX() + 0.5), body.getZ() - (table.getZ() + 0.5));
				context.assertTrue(distance < 2.5, "the gunsmith is far from the table: " + distance);
			})
			.thenSucceed();
	}
}
