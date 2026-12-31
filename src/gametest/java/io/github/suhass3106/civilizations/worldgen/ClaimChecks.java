package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.network.RealmPayloads.ActionResult;
import io.github.suhass3106.civilizations.realm.ClaimActions;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;

final class ClaimChecks {
	private static final int PARENT_ID = 9900;
	private static final int SCAN_STEP = 6;
	private static final int LANDS_OF_A_KIND = 2;
	private static final int PLACES_IN_A_LAND = 4;
	private static final int LOADED_RADIUS = 80;
	private static final long SURVEY_SECONDS = 10;

	private ClaimChecks() {
	}

	static void register() {
		WorldgenCheck.register("naturalLandCanBeClaimed", ClaimChecks::naturalLandCanBeClaimed);
	}

	private static void naturalLandCanBeClaimed(CheckContext context) {
		WorldPlan world = WorldPlan.of(context.level()).orElseThrow();
		SettlementSite home = world.sites().nearest(0, 0, WorldPlan.SEARCH_CELLS, SettlementSite::capital).orElseThrow();
		Map<String, ResourceLand> free = freeLands(world, home);
		context.note(free.size() + " free resource lands in reach of the capital at " + home.x() + ", " + home.z());
		for (Resource resource : List.of(Resource.WOOD, Resource.ORE)) {
			List<ResourceLand> lands = free.values().stream().filter(land -> land.resource() == resource)
				.limit(LANDS_OF_A_KIND).toList();
			if (lands.isEmpty()) {
				context.note("no free land with " + resource);
				continue;
			}
			boolean claimed = false;
			for (ResourceLand land : lands) {
				claimed |= claimSomewhere(context, home, land);
			}
			if (!claimed) {
				context.fail("no land with " + resource + " can be claimed");
			}
		}
	}

	private static Map<String, ResourceLand> freeLands(WorldPlan world, SettlementSite home) {
		Territory territory = new Territory(world, new CivWorldState());
		Map<String, ResourceLand> free = new TreeMap<>();
		int reach = Claims.MAX_DISTANCE * 2 / 3 >> 4;
		for (int dx = -reach; dx <= reach; dx += SCAN_STEP) {
			for (int dz = -reach; dz <= reach; dz += SCAN_STEP) {
				world.lands().at((home.x() >> 4) + dx, (home.z() >> 4) + dz)
					.filter(land -> !free.containsKey(land.key()))
					.filter(land -> territory.holder(land.key()).isEmpty())
					.ifPresent(land -> free.put(land.key(), land));
			}
		}
		return free;
	}

	private static boolean claimSomewhere(CheckContext context, SettlementSite home, ResourceLand land) {
		List<ChunkKey> chunks = land.chunks().stream().sorted().map(ChunkKey::unpack).toList();
		int claimed = 0;
		StringBuilder results = new StringBuilder();
		for (int place = 0; place < PLACES_IN_A_LAND; place++) {
			ChunkKey chunk = chunks.get(chunks.size() * (2 * place + 1) / (2 * PLACES_IN_A_LAND));
			ActionResult result = claim(context, home, land.key(), (chunk.x() << 4) + 8, (chunk.z() << 4) + 8);
			claimed += result.ok() ? 1 : 0;
			results.append(' ').append(result.messageKey().replace("civilizations.claim.", ""));
		}
		context.note(land.resource() + " " + land.key() + ": " + claimed + " of " + PLACES_IN_A_LAND
			+ " places can be claimed:" + results);
		return claimed > 0;
	}

	private static ActionResult claim(CheckContext context, SettlementSite home, String land, int x, int z) {
		context.generate(x, z, LOADED_RADIUS);
		CivServer civ = CivServer.get(context.level().getServer());
		CivWorldState state = civ.state();
		ServerPlayer ruler = FakePlayer.get(context.level());
		ruler.setPos(x + 0.5, context.level().getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z + 0.5);
		Village parent = parent(new Pos(home.x(), context.level().getSeaLevel(), home.z()));
		Kingdom kingdom = TestKingdoms.ruled(state, parent, new PlayerRef(ruler.getUUID()));
		try {
			long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(SURVEY_SECONDS);
			ActionResult result = ClaimActions.claim(ruler, parent, land);
			while (result.messageKey().equals(ClaimRefusal.SURVEYING.textKey()) && System.nanoTime() < deadline) {
				LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(2));
				result = ClaimActions.claim(ruler, parent, land);
			}
			return result;
		} finally {
			state.villages.removeIf(village -> kingdom.villageIds.contains(village.id));
			state.kingdoms.remove(kingdom);
		}
	}

	private static Village parent(Pos centre) {
		Village parent = new Village(PARENT_ID, "Claim parent", centre, 1L);
		parent.treasury.deposit(Claims.OUTPOST_COINS);
		parent.stockpile.add(Goods.WOOD, Claims.OUTPOST_WOOD);
		for (int i = 0; i < Claims.OUTPOST_BUILDERS; i++) {
			Citizen builder = new Citizen(parent.newId(), "Builder " + i, false, false);
			builder.job = Job.BUILDER;
			parent.citizens.add(builder);
		}
		return parent;
	}
}
