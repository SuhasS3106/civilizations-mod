package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.PayFine;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.network.RealmPayloads.RenameKingdom;
import io.github.suhass3106.civilizations.network.RealmPayloads.SelectSettlement;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetAutoGrowth;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetBanner;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobOverride;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobTarget;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetKingdomColour;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTaxRate;
import io.github.suhass3106.civilizations.network.RealmPayloads.UpgradeRequest;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.network.RealmPayloads.CancelResearch;
import io.github.suhass3106.civilizations.network.RealmPayloads.StartResearch;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Research;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;

public final class RealmRequestsGameTest {
	private static final int VILLAGE_ID = 9200;

	private static Village rule(GameTestHelper context, ServerPlayer player, Pos centre) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		Village village = new Village(VILLAGE_ID, "Request village", centre, 1L);
		village.treasury.deposit(1000);
		village.stockpile.add(Goods.WOOD, 200);
		Kingdom kingdom = new Kingdom(VILLAGE_ID);
		kingdom.rulers.add(new PlayerRef(player.getUUID()));
		kingdom.villageIds.add(village.id);
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		return village;
	}

	private static Village rule(GameTestHelper context, ServerPlayer player) {
		BlockPos base = context.absolutePos(BlockPos.ZERO);
		return rule(context, player, new Pos(base.getX(), base.getY(), base.getZ()));
	}

	private static void forget(GameTestHelper context) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.removeIf(v -> v.id == VILLAGE_ID);
		state.kingdoms.removeIf(kingdom -> kingdom.id == VILLAGE_ID);
		MockPlayers.leaveAll(context.getLevel().getServer());
	}

	private static Citizen addCitizen(Village village) {
		Citizen citizen = new Citizen(village.newId(), "C" + village.citizens.size(), false, false);
		village.citizens.add(citizen);
		return citizen;
	}

	private static Building addTownHall(Village village, Pos origin) {
		Set<Pos> footprint = new HashSet<>();
		for (int x = 0; x < 7; x++) {
			for (int z = 0; z < 7; z++) {
				footprint.add(new Pos(origin.x() + x, origin.y(), origin.z() + z));
			}
		}
		Building hall = new Building(village.newId(), Building.TOWN_HALL, 1, origin, 0, footprint, 0, 0);
		village.buildings.add(hall);
		return hall;
	}

	private static void assertRefused(GameTestHelper context, Optional<ActionResult> result, String key) {
		context.assertTrue(result.isPresent(), "a reply was sent");
		context.assertTrue(!result.get().ok(), "the request was refused");
		context.assertValueEqual(result.get().messageKey(), key, "message key");
	}

	@GameTest(setupTicks = 0)
	public void jobTargetIsClampedAndAssigned(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		try {
			addCitizen(village);
			addCitizen(village);
			addCitizen(village);
			Optional<ActionResult> result = RealmRequests.setJobTarget(player, new SetJobTarget(Job.BUILDER, 9));
			context.assertTrue(result.isPresent() && result.get().ok(), "the request is accepted");
			context.assertValueEqual(village.jobTargets.get(Job.BUILDER), 3, "builder target");
			context.assertValueEqual(village.citizens.stream().filter(c -> c.job == Job.BUILDER).count(), 3L,
				"builders");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void setJobTargetSyncsOpenViewerImmediately(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		ViewSync sync = CivServer.get(context.getLevel().getServer()).viewSync();
		List<RealmDelta> sent = new ArrayList<>();
		sync.sender((p, payload) -> {
			if (payload instanceof RealmDelta delta) {
				sent.add(delta);
			}
		});
		try {
			addCitizen(village);
			sync.open(player);
			sent.clear();
			Optional<ActionResult> result = RealmRequests.setJobTarget(player, new SetJobTarget(Job.BUILDER, 1));
			context.assertTrue(result.isPresent() && result.get().ok(), "the request is accepted");
			context.assertValueEqual(sent.size(), 1, "delta count");
			ViewPart.CitizensPart citizens = sent.get(0).parts().stream()
				.filter(ViewPart.CitizensPart.class::isInstance)
				.map(ViewPart.CitizensPart.class::cast)
				.findFirst()
				.orElseThrow(() -> new AssertionError("expected CitizensPart in delta"));
			context.assertValueEqual(citizens.targets().get(Job.BUILDER), 1, "synced builder target");
		} finally {
			sync.close(player);
			sync.sender(ServerPlayNetworking::send);
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void traderTargetIsRefused(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		try {
			addCitizen(village);
			assertRefused(context, RealmRequests.setJobTarget(player, new SetJobTarget(Job.TRADER, 1)),
				"civilizations.message.trader_target_fixed");
			context.assertTrue(!village.jobTargets.containsKey(Job.TRADER), "no trader target");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void overrideForDeadCitizenIsRefused(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		try {
			Citizen dead = addCitizen(village);
			dead.dead = true;
			Village before = village.copy();
			assertRefused(context, RealmRequests.setJobOverride(player, new SetJobOverride(dead.id, Optional.of(Job.FARMER))),
				"civilizations.message.no_citizen");
			context.assertTrue(village.sameContent(before), "village after the refused request");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void nanTaxRateIsRefused(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		try {
			double before = village.taxRate;
			assertRefused(context, RealmRequests.setTaxRate(player, new SetTaxRate(Double.NaN)),
				"civilizations.message.bad_tax_rate");
			context.assertValueEqual(village.taxRate, before, "tax rate");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void setAutoGrowthUsesTheRuledVillage(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		try {
			context.assertTrue(RealmRequests.setAutoGrowth(player, new SetAutoGrowth(true)).get().ok(), "accepted");
			context.assertTrue(village.autoGrowth, "growth on");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void nonRulerSetAutoGrowthIsRefused(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		assertRefused(context, RealmRequests.setAutoGrowth(player, new SetAutoGrowth(true)),
			"civilizations.message.no_village");
		forget(context);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void taxRateIsClamped(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		try {
			context.assertTrue(RealmRequests.setTaxRate(player, new SetTaxRate(5.0)).get().ok(), "accepted");
			context.assertValueEqual(village.taxRate, 2.0, "tax rate");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void upgradeOfDemolishedBuildingIsRefused(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		try {
			Village before = village.copy();
			assertRefused(context, RealmRequests.upgrade(player, new UpgradeRequest(777)),
				"civilizations.command.no_such_building");
			context.assertTrue(village.sameContent(before), "village after the refused request");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void farUpgradeLoadsNoChunk(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Pos far = new Pos(3_000_000, 64, 3_000_000);
		Village village = rule(context, player, far);
		try {
			Building hall = addTownHall(village, far);
			assertRefused(context, RealmRequests.upgrade(player, new UpgradeRequest(hall.id())),
				"civilizations.message.site_not_loaded");
			context.assertTrue(village.constructionQueue.isEmpty(), "no job queued");
			context.assertTrue(context.getLevel().getChunkSource().getChunkNow(far.x() >> 4, far.z() >> 4) == null,
				"the site chunk is still not loaded");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void upgradeNeedsTheRoadScanArea(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		village.buildRadius = 400;
		try {
			BlockPos base = context.absolutePos(BlockPos.ZERO);
			Building hall = addTownHall(village, new Pos(base.getX(), base.getY(), base.getZ()));
			int edgeChunkX = (base.getX() + village.buildRadius) >> 4;
			int edgeChunkZ = base.getZ() >> 4;
			context.assertTrue(context.getLevel().getChunkSource().getChunkNow(edgeChunkX, edgeChunkZ) == null,
				"the edge chunk starts unloaded");
			assertRefused(context, RealmRequests.upgrade(player, new UpgradeRequest(hall.id())),
				"civilizations.message.site_not_loaded");
			context.assertTrue(context.getLevel().getChunkSource().getChunkNow(edgeChunkX, edgeChunkZ) == null,
				"the edge chunk is still not loaded");
			context.assertTrue(village.constructionQueue.isEmpty(), "no job queued");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void nonRulerIsRefused(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		assertRefused(context, RealmRequests.setTaxRate(player, new SetTaxRate(1.5)),
			"civilizations.message.no_village");
		forget(context);
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void secondRequestInSameTickIsIgnored(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		Village village = rule(context, player);
		try {
			context.assertTrue(RealmRequests.setTaxRate(player, new SetTaxRate(1.5)).isPresent(), "first request");
			context.assertTrue(RealmRequests.setTaxRate(player, new SetTaxRate(0.5)).isEmpty(), "second request");
			context.assertValueEqual(village.taxRate, 1.5, "tax rate");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0)
	public void foreignSettlementCannotBeSelected(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		rule(context, player);
		Village foreign = new Village(VILLAGE_ID + 1, "Foreign", new Pos(500, 64, 500), 2L);
		CivServer civ = CivServer.get(context.getLevel().getServer());
		TestKingdoms.npc(civ.state(), foreign);
		TestCleanup.onFinish(context, () -> TestKingdoms.remove(civ.state(), foreign));
		try {
			assertRefused(context, RealmRequests.selectSettlement(player, new SelectSettlement(foreign.id)),
				"civilizations.message.not_your_settlement");
		} finally {
			forget(context);
		}
		context.succeed();
	}

	@GameTest(setupTicks = 0, maxTicks = 40)
	public void selectedSettlementSwitchesUntilClose(GameTestHelper context) {
		ServerPlayer player = MockPlayers.make(context);
		BlockPos base = context.absolutePos(BlockPos.ZERO);
		player.setPos(Vec3.atBottomCenterOf(base));
		Village near = rule(context, player);
		Village second = new Village(VILLAGE_ID + 1, "Second",
			new Pos(base.getX() + 800, base.getY(), base.getZ() + 800), 2L);
		CivServer civ = CivServer.get(context.getLevel().getServer());
		civ.state().villages.add(second);
		civ.state().kingdoms.stream().filter(k -> k.id == VILLAGE_ID).findFirst().orElseThrow()
			.villageIds.add(second.id);
		TestCleanup.onFinish(context, () -> {
			civ.viewSync().close(player);
			civ.state().villages.remove(second);
			forget(context);
		});
		civ.viewSync().open(player);
		context.assertValueEqual(civ.viewSync().villageFor(player).orElseThrow().id, near.id,
			"defaults to nearest");
		Optional<ActionResult> selected = RealmRequests.selectSettlement(player, new SelectSettlement(second.id));
		context.assertTrue(selected.isPresent() && selected.get().ok(), "selection accepted");
		context.assertValueEqual(civ.viewSync().villageFor(player).orElseThrow().id, second.id,
			"uses selected settlement");
		civ.viewSync().close(player);
		context.assertValueEqual(civ.viewSync().villageFor(player).orElseThrow().id, near.id,
			"resets to nearest after close");
		context.succeed();
	}

	private static Village ruleId(GameTestHelper context, ServerPlayer player, int id) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		BlockPos base = context.absolutePos(BlockPos.ZERO);
		Village village = new Village(id, "Request village " + id, new Pos(base.getX(), base.getY(), base.getZ()), 1L);
		village.treasury.deposit(1000);
		village.stockpile.add(Goods.WOOD, 200);
		Kingdom kingdom = new Kingdom(id);
		kingdom.rulers.add(new PlayerRef(player.getUUID()));
		kingdom.villageIds.add(village.id);
		state.villages.add(village);
		state.kingdoms.add(kingdom);
		return village;
	}

	private static void forgetId(GameTestHelper context, int id, ServerPlayer player) {
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		state.villages.removeIf(v -> v.id == id);
		state.kingdoms.removeIf(kingdom -> kingdom.id == id);
		context.getLevel().getServer().getPlayerList().remove(player);
	}

	@GameTest(setupTicks = 0, maxTicks = 40)
	public void badNameIsRefused(GameTestHelper context) {
		int id = 9210;
		ServerPlayer player = MockPlayers.make(context);
		ruleId(context, player, id);
		TestCleanup.onFinish(context, () -> forgetId(context, id, player));
		context.startSequence()
			.thenExecute(() -> assertRefused(context,
				RealmRequests.renameKingdom(player, new RenameKingdom("ab")),
				"civilizations.message.bad_kingdom_name"))
			.thenIdle(3)
			.thenExecute(() -> assertRefused(context,
				RealmRequests.renameKingdom(player, new RenameKingdom("§a§b")),
				"civilizations.message.bad_kingdom_name"))
			.thenIdle(3)
			.thenExecute(() -> assertRefused(context,
				RealmRequests.renameKingdom(player, new RenameKingdom("A".repeat(25))),
				"civilizations.message.bad_kingdom_name"))
			.thenIdle(3)
			.thenExecute(() -> {
				Optional<ActionResult> ok = RealmRequests.renameKingdom(player, new RenameKingdom("§6Arden§r"));
				context.assertTrue(ok.isPresent() && ok.get().ok(), "clean name accepted");
				String name = CivServer.get(context.getLevel().getServer()).state().kingdoms.stream()
					.filter(k -> k.id == id).findFirst().orElseThrow().name;
				context.assertValueEqual(name, "Arden", "formatting stripped");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 40)
	public void usedColourIsRefused(GameTestHelper context) {
		int id = 9220;
		int otherId = 9221;
		ServerPlayer player = MockPlayers.make(context);
		ruleId(context, player, id);
		Village otherVillage = new Village(otherId, "Other", new Pos(500, 64, 500), 2L);
		CivServer civ = CivServer.get(context.getLevel().getServer());
		Kingdom other = TestKingdoms.npc(civ.state(), otherVillage);
		other.colour = 0x2E86C1;
		TestCleanup.onFinish(context, () -> {
			TestKingdoms.remove(civ.state(), otherVillage);
			forgetId(context, id, player);
		});
		context.startSequence()
			.thenExecute(() -> assertRefused(context,
				RealmRequests.setKingdomColour(player, new SetKingdomColour(0x2E86C1)),
				"civilizations.message.colour_in_use"))
			.thenIdle(3)
			.thenExecute(() -> {
				Optional<ActionResult> ok = RealmRequests.setKingdomColour(player, new SetKingdomColour(0xC0392B));
				context.assertTrue(ok.isPresent() && ok.get().ok(), "unused colour accepted");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 40)
	public void onlyARulerStartsResearch(GameTestHelper context) {
		int id = 9250;
		ServerPlayer ruler = MockPlayers.make(context);
		ServerPlayer stranger = MockPlayers.make(context);
		Village village = ruleId(context, ruler, id);
		CivWorldState state = CivServer.get(context.getLevel().getServer()).state();
		Kingdom kingdom = Kingdoms.byId(state, id).orElseThrow();
		kingdom.capitalId = village.id;
		String topic = "siege_tactics";
		village.buildings.add(new Building(village.newId(), Knowledge.LIBRARY, 3, village.centre, 0, Set.of(), 0, 0));
		for (int i = 0; i < 3; i++) {
			village.buildings.add(new Building(village.newId(), "test:building_" + i, 3, village.centre, 0, Set.of(), 0, 0));
		}
		TestCleanup.onFinish(context, () -> {
			state.military.research.remove(id);
			forgetId(context, id, ruler);
			context.getLevel().getServer().getPlayerList().remove(stranger);
		});
		context.startSequence()
			.thenExecute(() -> {
				assertRefused(context, RealmRequests.startResearch(stranger, new StartResearch(topic)),
					"civilizations.message.no_village");
				context.assertTrue(Research.of(state, id).isEmpty(), "nothing starts for a stranger");
				Optional<ActionResult> started = RealmRequests.startResearch(ruler, new StartResearch(topic));
				context.assertTrue(started.isPresent() && started.get().ok(), "the ruler starts a topic: " + started);
				context.assertValueEqual(Research.of(state, id).orElseThrow().active, topic, "active topic");
			})
			.thenIdle(3)
			.thenExecute(() -> {
				Optional<ActionResult> cancelled = RealmRequests.cancelResearch(ruler, new CancelResearch(topic));
				context.assertTrue(cancelled.isPresent() && cancelled.get().ok(), "the ruler cancels the topic");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 40)
	public void aRulerPaysAFineFromTheTreasury(GameTestHelper context) {
		int id = 9240;
		ServerPlayer player = MockPlayers.make(context);
		Village village = ruleId(context, player, id);
		Village otherVillage = new Village(id + 1, "Other", new Pos(7000, 64, 7000), 2L);
		CivServer civ = CivServer.get(context.getLevel().getServer());
		Kingdom other = TestKingdoms.npc(civ.state(), otherVillage);
		PlayerRef ref = new PlayerRef(player.getUUID());
		other.reputation.put(ref, -170);
		player.getInventory().add(new ItemStack(CivItems.CROWN, 10));
		TestCleanup.onFinish(context, () -> {
			TestKingdoms.remove(civ.state(), otherVillage);
			forgetId(context, id, player);
		});
		context.startSequence()
			.thenExecute(() -> {
				Optional<ActionResult> paid = RealmRequests.payFine(player, new PayFine(other.id));
				context.assertTrue(paid.isPresent() && paid.get().ok(), "the treasury pays the fine");
				context.assertValueEqual(village.treasury.balance(), 660L, "treasury after a fine of 340");
				context.assertValueEqual(player.getInventory().countItem(CivItems.CROWN), 10, "carried coins stay");
				context.assertValueEqual(other.reputation.get(ref), 0, "reputation cleared");
				village.treasury.withdraw(655);
				other.reputation.put(ref, -10);
			})
			.thenIdle(3)
			.thenExecute(() -> {
				assertRefused(context, RealmRequests.payFine(player, new PayFine(other.id)),
					"civilizations.invalid.cannot_afford");
				context.assertValueEqual(village.treasury.balance(), 5L, "a refused fine takes nothing");
				village.treasury.deposit(7);
			})
			.thenIdle(3)
			.thenExecute(() -> {
				Optional<ActionResult> paid = RealmRequests.payFine(player, new PayFine(other.id));
				context.assertTrue(paid.isPresent() && paid.get().ok(), "carried coins pay the rest");
				context.assertValueEqual(village.treasury.balance(), 0L, "treasury is used first");
				context.assertValueEqual(player.getInventory().countItem(CivItems.CROWN), 2, "coins after the rest");
			})
			.thenSucceed();
	}

	@GameTest(setupTicks = 0, maxTicks = 40)
	public void bannerAndFineRequestsWork(GameTestHelper context) {
		int id = 9230;
		int otherId = 9231;
		ServerPlayer player = MockPlayers.make(context);
		ruleId(context, player, id);
		Village otherVillage = new Village(otherId, "Other", new Pos(5000, 64, 5000), 2L);
		CivServer civ = CivServer.get(context.getLevel().getServer());
		Kingdom other = TestKingdoms.npc(civ.state(), otherVillage);
		PlayerRef ref = new PlayerRef(player.getUUID());
		other.reputation.put(ref, -30);
		player.getInventory().add(new ItemStack(CivItems.CROWN, 60));
		TestCleanup.onFinish(context, () -> {
			TestKingdoms.remove(civ.state(), otherVillage);
			forgetId(context, id, player);
		});
		context.startSequence()
			.thenExecute(() -> {
				Banner banner = new Banner(0xC0392B, List.of(new Banner.Layer("minecraft:cross", 0xFFFFFF)));
				Optional<ActionResult> bannerOk = RealmRequests.setBanner(player, new SetBanner(banner));
				context.assertTrue(bannerOk.isPresent() && bannerOk.get().ok(), "banner saved");
			})
			.thenIdle(3)
			.thenExecute(() -> {
				Optional<ActionResult> fineOk = RealmRequests.payFine(player, new PayFine(other.id));
				context.assertTrue(fineOk.isPresent() && fineOk.get().ok(), "fine paid from anywhere");
				context.assertValueEqual(other.reputation.getOrDefault(ref, 0), 0, "reputation cleared");
			})
			.thenSucceed();
	}
}
