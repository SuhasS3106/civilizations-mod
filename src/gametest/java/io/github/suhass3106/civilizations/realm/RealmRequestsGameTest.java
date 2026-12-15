package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetAutoGrowth;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobOverride;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobTarget;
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
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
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
		village.status = Village.Status.RULED;
		village.treasury.deposit(1000);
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
		Building hall = new Building(village.newId(), Building.TOWN_HALL, 1, origin, 0, footprint, false, 0, 0);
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
			context.assertValueEqual(village, before, "village after the refused request");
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
			context.assertValueEqual(village, before, "village after the refused request");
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
}
