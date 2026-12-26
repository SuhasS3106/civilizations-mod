package io.github.suhass3106.civilizations.realm;

import io.github.suhass3106.civilizations.construction.BlockApplier;
import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.network.RealmPayloads.ClaimLand;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.world.Deposits;
import io.github.suhass3106.civilizations.sim.world.Deposits.Deposit;
import io.github.suhass3106.civilizations.sim.world.Deposits.Kind;
import io.github.suhass3106.civilizations.sim.world.FirstOwners;
import io.github.suhass3106.civilizations.sim.world.Land;
import io.github.suhass3106.civilizations.sim.world.ResourceLands;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.WorldPlanView;
import io.github.suhass3106.civilizations.sim.world.WorldSampler;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.stream.IntStream;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

final class ClaimSite {
	private static final int FAR_AWAY = 40_000;
	private static final int COAL_ROW = 44_000;
	private static final int COAL_TILES = 20;
	private static final int SPACING = 1_000;
	private static final int LOADED_CHUNKS = 5;
	private static final int CAMP_REACH = 12;
	private static final int PARENT_ID = 9700;
	private static final long SURVEY_SECONDS = 20;

	final ServerLevel level;
	final CivServer civ;
	final ServerPlayer player;
	final Village parent;
	final Kingdom kingdom;
	final String land;

	private record Plan(SettlementSites sites, ResourceLands lands, Deposits deposits, FirstOwners firstOwners,
			WorldSampler sampler)
			implements WorldPlanView {
		static Plan of(Land land, CivServer civ) {
			WorldSampler sampler = new Everywhere(land);
			SettlementSites sites = new SettlementSites(1L, sampler);
			ResourceLands lands = new ResourceLands(1L, sampler, sites);
			return new Plan(sites, lands, new Deposits(1L, sampler, sites),
				new FirstOwners(1L, sites, lands, false, civ.kingdomSettings()), sampler);
		}
	}

	private record Everywhere(Land kind) implements WorldSampler {
		@Override
		public Land land(int x, int z) {
			return kind;
		}

		@Override
		public String biome(int x, int z) {
			return "minecraft:plains";
		}

		@Override
		public int naturalY(int x, int z) {
			return 64;
		}

		@Override
		public int roughY(int x, int z) {
			return 64;
		}

		@Override
		public int seaLevel() {
			return 63;
		}
	}

	static ClaimSite onCoal(GameTestHelper context, int place, int parentDistance) {
		CivServer civ = CivServer.get(context.getLevel().getServer());
		Deposits deposits = Plan.of(Land.ROCKY, civ).deposits();
		int firstTile = (FAR_AWAY + place * SPACING >> 4) / Deposits.TILE_CHUNKS;
		int rowOfTiles = (COAL_ROW >> 4) / Deposits.TILE_CHUNKS;
		Deposit coal = IntStream.range(firstTile, firstTile + COAL_TILES).boxed()
			.flatMap(tile -> deposits.inTile(tile, rowOfTiles).stream())
			.filter(deposit -> deposit.kind() == Kind.COAL).findFirst().orElseThrow();
		ClaimSite site = new ClaimSite(context, place, Land.ROCKY, parentDistance,
			new Pos((coal.chunkX() << 4) + 8, 0, (coal.chunkZ() << 4) + 8));
		civ.deposits().setTestDeposits(Optional.of(deposits));
		site.kingdom.era = "gunpowder";
		return site;
	}

	ClaimSite(GameTestHelper context, int place, Land kind, int parentDistance) {
		this(context, place, kind, parentDistance, new Pos(FAR_AWAY + place * SPACING, 0, FAR_AWAY));
	}

	private ClaimSite(GameTestHelper context, int place, Land kind, int parentDistance, Pos middle) {
		level = context.getLevel().getServer().overworld();
		civ = CivServer.get(level.getServer());
		int x = middle.x();
		int z = middle.z();
		for (int cx = -LOADED_CHUNKS; cx <= LOADED_CHUNKS; cx++) {
			for (int cz = -LOADED_CHUNKS; cz <= LOADED_CHUNKS; cz++) {
				level.setChunkForced((x >> 4) + cx, (z >> 4) + cz, true);
				level.getChunk((x >> 4) + cx, (z >> 4) + cz);
			}
		}
		int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
		player = MockPlayers.make(context);
		player.setPos(x + 0.5, y, z + 0.5);
		parent = new Village(PARENT_ID + place, "Claim parent " + place, new Pos(x + parentDistance, y, z), 1L);
		parent.treasury.deposit(1000);
		parent.food = 10_000;
		parent.approval.set(100);
		parent.stockpile.add(Goods.WOOD, 200);
		addCitizens(Claims.OUTPOST_BUILDERS, Job.BUILDER);
		kingdom = TestKingdoms.ruled(civ.state(), parent, new PlayerRef(player.getUUID()));
		civ.territory().setTestPlan(Plan.of(kind, civ));
		TestCleanup.onFinish(context, () -> close(x, z));
		survey(position());
		land = LandSurvey.district(civ, level, position()).orElseThrow().key();
	}

	void surveyForCamp() {
		for (int dx = -CAMP_REACH; dx <= CAMP_REACH; dx++) {
			for (int dz = -CAMP_REACH; dz <= CAMP_REACH; dz++) {
				survey(position().offset(dx, 0, dz));
			}
		}
	}

	private void survey(Pos pos) {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(SURVEY_SECONDS);
		while (!LandSurvey.ready(civ, level, new PlayerRef(player.getUUID()), pos)) {
			if (System.nanoTime() > deadline) {
				throw new IllegalStateException("the land was not surveyed in time");
			}
			LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(2));
		}
	}

	void surveyAround(int radiusChunks) {
		long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(SURVEY_SECONDS);
		int centreX = position().x() >> 4;
		int centreZ = position().z() >> 4;
		for (int cx = centreX - radiusChunks; cx <= centreX + radiusChunks; cx++) {
			for (int cz = centreZ - radiusChunks; cz <= centreZ + radiusChunks; cz++) {
				while (!civ.territory().isCached(cx, cz)) {
					if (System.nanoTime() > deadline) {
						throw new IllegalStateException("the land was not surveyed in time");
					}
					civ.territory().at(civ, level, cx, cz);
					LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(1));
				}
			}
		}
	}

	private void close(int x, int z) {
		civ.territory().setTestPlan(null);
		civ.deposits().setTestDeposits(Optional.empty());
		civ.state().villages.stream().filter(v -> kingdom.villageIds.contains(v.id)).toList()
			.forEach(civ.state().villages::remove);
		civ.state().kingdoms.remove(kingdom);
		civ.state().claimedLands.remove(land);
		civ.state().links.removeIf(link -> kingdom.villageIds.contains(link.fromVillageId));
		civ.roads().clear();
		MockPlayers.leaveAll(level.getServer());
		for (int cx = -LOADED_CHUNKS; cx <= LOADED_CHUNKS; cx++) {
			for (int cz = -LOADED_CHUNKS; cz <= LOADED_CHUNKS; cz++) {
				level.setChunkForced((x >> 4) + cx, (z >> 4) + cz, false);
			}
		}
	}

	void addCitizens(int count, Job job) {
		for (int i = 0; i < count; i++) {
			Citizen citizen = new Citizen(parent.newId(), job + " " + i, false, false);
			citizen.job = job;
			parent.citizens.add(citizen);
		}
	}

	Pos position() {
		return Positions.toPos(player.blockPosition());
	}

	Optional<ActionResult> claim() {
		return RealmRequests.claimLand(player, new ClaimLand(land));
	}

	List<Village> outposts() {
		return civ.state().villages.stream()
			.filter(v -> v != parent && kingdom.villageIds.contains(v.id))
			.toList();
	}

	void finishFirstJob(Village outpost) {
		new Simulation(civ.config()).finishJob(outpost, outpost.constructionQueue.getFirst().id);
		outpost.backlog.forEach(item -> BlockApplier.apply(level, Optional.of(outpost), item, false));
		outpost.backlog.clear();
		civ.roads().clear();
	}
}
