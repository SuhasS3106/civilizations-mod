package io.github.suhass3106.civilizations.worldgen;

import com.mojang.authlib.GameProfile;
import io.github.suhass3106.civilizations.network.RealmPayloads.MapFocus;
import io.github.suhass3106.civilizations.network.RealmPayloads.RealmDelta;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.TerritoryRegion;
import io.github.suhass3106.civilizations.world.TerritoryRegion.Area;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

final class RoyalScreenChecks {
	private static final int VIEWERS = 3;
	private static final int CELL_STEP = 3;
	private static final int CELLS = 15;
	private static final long OPEN_LIMIT_MS = 300;
	private static final long LOOKUP_LIMIT_MS = 50;
	private static final long SETTLE_LIMIT_MS = 60_000;
	private static final long PAUSE_NS = 100_000_000L;
	private static final int QUIET_SYNCS = 10;
	private static final int BORDER_STEP_CHUNKS = 24;
	private static final int BORDER_POINTS = 12;
	private static final int BORDER_START_CHUNK = 5000;
	private static final int MOVE_CHUNKS = 16;
	private static final int FIRST_HOLDER = 2;

	private RoyalScreenChecks() {
	}

	static void register() {
		WorldgenCheck.register("royalScreenNeverWaitsForTerritory", RoyalScreenChecks::screen);
		WorldgenCheck.register("bordersNeverWaitForTerritory", RoyalScreenChecks::borders);
		WorldgenCheck.register("bordersStayWhenTheMapMoves", RoyalScreenChecks::movedMap);
	}

	private static void movedMap(CheckContext context) {
		ServerLevel level = context.level();
		CivServer civ = CivServer.get(level.getServer());
		List<ViewPart.TerritoryPart> sent = new ArrayList<>();
		civ.viewSync().sender((player, payload) -> {
			if (payload instanceof RealmDelta delta) {
				delta.parts().stream().filter(ViewPart.TerritoryPart.class::isInstance)
					.map(ViewPart.TerritoryPart.class::cast).forEach(sent::add);
			}
		});
		ServerPlayer ruler = ruler(context, civ, distantCapitals(WorldPlan.of(level).orElseThrow()).getFirst());
		civ.viewSync().open(ruler);
		boolean complete = await(() -> {
			civ.viewSync().sync(level.getServer());
			ViewPart.TerritoryPart map = sent.getLast();
			return !map.holders().isEmpty() && regionOf(civ, level, map).complete();
		});
		if (!complete) {
			context.fail("the map is not complete");
		}
		civ.viewSync().sync(level.getServer());
		ViewPart.TerritoryPart before = sent.getLast();
		int middle = before.size() / 2;
		civ.viewSync().focus(ruler, new MapFocus(before.minChunkX() + middle,
			before.minChunkZ() + middle - MOVE_CHUNKS));
		civ.viewSync().sync(level.getServer());
		ViewPart.TerritoryPart after = sent.getLast();
		if (after.minChunkZ() != before.minChunkZ() - MOVE_CHUNKS) {
			context.fail("the map did not follow the focus");
		}
		int held = 0;
		int lost = 0;
		for (int row = 0; row < before.size() - MOVE_CHUNKS; row++) {
			for (int column = 0; column < before.size(); column++) {
				if (before.holderIndex()[row * before.size() + column] >= FIRST_HOLDER) {
					held++;
					lost += after.holderIndex()[(row + MOVE_CHUNKS) * after.size() + column] < FIRST_HOLDER ? 1 : 0;
				}
			}
		}
		context.note("a move of " + MOVE_CHUNKS + " chunks: " + held + " chunks with a holder, " + lost + " lost");
		if (held == 0 || lost > 0) {
			context.fail("the borders of " + lost + " of " + held + " chunks went out when the map moved");
		}
		civ.viewSync().close(ruler);
		civ.viewSync().sender(ServerPlayNetworking::send);
	}

	private static TerritoryRegion regionOf(CivServer civ, ServerLevel level, ViewPart.TerritoryPart map) {
		return civ.territory().region(civ, level, new Area(map.minChunkX(), map.minChunkZ(), map.size()));
	}

	private static void screen(CheckContext context) {
		ServerLevel level = context.level();
		CivServer civ = CivServer.get(level.getServer());
		Map<UUID, ViewPart.TerritoryPart> maps = new HashMap<>();
		List<ViewPart.TerritoryPart> sent = new ArrayList<>();
		civ.viewSync().sender((player, payload) -> {
			if (payload instanceof RealmDelta delta) {
				delta.parts().stream().filter(ViewPart.TerritoryPart.class::isInstance)
					.map(ViewPart.TerritoryPart.class::cast).forEach(part -> {
						maps.put(player.getUUID(), part);
						sent.add(part);
					});
			}
		});
		List<ServerPlayer> rulers = new ArrayList<>();
		for (SettlementSite capital : distantCapitals(WorldPlan.of(level).orElseThrow())) {
			ServerPlayer ruler = ruler(context, civ, capital);
			rulers.add(ruler);
			long open = millis(() -> civ.viewSync().open(ruler));
			context.note("the first open took " + open + " ms");
			if (open > OPEN_LIMIT_MS) {
				context.fail("the first open took " + open + " ms (limit " + OPEN_LIMIT_MS + " ms)");
			}
		}
		boolean quiet = await(() -> {
			sent.clear();
			for (int i = 0; i < QUIET_SYNCS; i++) {
				civ.viewSync().sync(level.getServer());
				LockSupport.parkNanos(PAUSE_NS);
			}
			return sent.isEmpty() && rulers.stream()
				.allMatch(ruler -> regionOf(civ, level, maps.get(ruler.getUUID())).complete());
		});
		if (!quiet) {
			context.fail("the territory of " + VIEWERS + " viewers changes at each sync");
		}
		for (ServerPlayer ruler : rulers) {
			ViewPart.TerritoryPart map = maps.get(ruler.getUUID());
			context.note("map with " + map.holders().size() + " holders and " + map.places().size() + " places");
			if (!regionOf(civ, level, map).complete()) {
				context.fail("the map of " + ruler.getUUID() + " is not complete");
			}
			if (map.holders().isEmpty()) {
				context.fail("the map of " + ruler.getUUID() + " shows no kingdom");
			}
			civ.viewSync().close(ruler);
		}
		civ.viewSync().sender(ServerPlayNetworking::send);
	}

	private static void borders(CheckContext context) {
		ServerLevel level = context.level();
		CivServer civ = CivServer.get(level.getServer());
		long slowest = 0;
		int held = 0;
		for (int i = 0; i < BORDER_POINTS; i++) {
			int chunkX = BORDER_START_CHUNK + i * BORDER_STEP_CHUNKS;
			long[] worst = {0};
			boolean resolved = await(() -> {
				boolean[] ready = {false};
				worst[0] = Math.max(worst[0], millis(() -> ready[0] = ready(civ, level, chunkX)));
				return ready[0];
			});
			if (!resolved) {
				context.fail("the holder of chunk " + chunkX + " is not known");
			}
			slowest = Math.max(slowest, worst[0]);
			held += civ.territory().holderAt(civ, level, chunkX, 0).isPresent() ? 1 : 0;
		}
		context.note("slowest border lookup " + slowest + " ms, chunks with a holder " + held);
		if (slowest > LOOKUP_LIMIT_MS) {
			context.fail("a border lookup took " + slowest + " ms (limit " + LOOKUP_LIMIT_MS + " ms)");
		}
	}

	private static boolean ready(CivServer civ, ServerLevel level, int chunkX) {
		var district = civ.territory().at(civ, level, chunkX, 0);
		return civ.territory().isCached(chunkX, 0)
			&& district.map(d -> civ.territory().holderReady(civ, level, d.key())).orElse(true);
	}

	private static List<SettlementSite> distantCapitals(WorldPlan world) {
		List<SettlementSite> capitals = new ArrayList<>();
		for (int cell = 0; cell < CELLS * CELL_STEP && capitals.size() < VIEWERS; cell += CELL_STEP) {
			Optional<SettlementSite> capital = world.sites().inCell(cell, cell).stream()
				.filter(SettlementSite::capital).findFirst();
			capital.ifPresent(capitals::add);
		}
		return capitals;
	}

	private static ServerPlayer ruler(CheckContext context, CivServer civ, SettlementSite capital) {
		ServerLevel level = context.level();
		WorldPlan world = WorldPlan.of(level).orElseThrow();
		List<SettlementPlan> plans = world.sites().inCell(capital.key().cellX(), capital.key().cellZ()).stream()
			.map(site -> world.settlement(site.key())).toList();
		Kingdom kingdom = Founding.found(civ.state(), plans, world.shapes(),
			plot -> civ.definitions().get(plot.definitionId()).flatMap(d -> d.level(plot.level())).orElseThrow(),
			civ.config());
		UUID id = UUID.randomUUID();
		CommonListenerCookie cookie = CommonListenerCookie.createInitial(
			new GameProfile(id, "ruler" + kingdom.id), false);
		ServerPlayer player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(),
			cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setInvulnerable(true);
		player.teleportTo(capital.x() + 0.5, capital.surfaceY() + 1, capital.z() + 0.5);
		kingdom.rulers.add(new PlayerRef(id));
		return player;
	}

	private static boolean await(BooleanSupplier done) {
		long end = System.nanoTime() + SETTLE_LIMIT_MS * 1_000_000;
		while (System.nanoTime() < end) {
			if (done.getAsBoolean()) {
				return true;
			}
			LockSupport.parkNanos(PAUSE_NS / 10);
		}
		return false;
	}

	private static long millis(Runnable work) {
		long start = System.nanoTime();
		work.run();
		return (System.nanoTime() - start) / 1_000_000;
	}
}
