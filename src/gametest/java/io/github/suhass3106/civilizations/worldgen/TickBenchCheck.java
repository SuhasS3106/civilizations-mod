package io.github.suhass3106.civilizations.worldgen;

import com.mojang.authlib.GameProfile;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;

final class TickBenchCheck {
	static final String NAME = "kingdomTickCost";

	private static final int TARGET_KINGDOMS = 20;
	private static final int WARMUP_TICKS = 40;
	private static final int MEASURE_TICKS = 1200;
	private static final double MAX_P95_MS = 10.0;
	private static final int GENERATED_RADIUS = 112;

	private final CheckContext context;
	private final Runnable done;
	private final long[] modSamples = new long[MEASURE_TICKS];
	private final long[] totalSamples = new long[MEASURE_TICKS];
	private ServerPlayer player;
	private long tickStartNs;
	private long worldEndNs;
	private int tickCount;
	private boolean finished;
	private int kingdomsAtStart;

	private TickBenchCheck(CheckContext context, Runnable done) {
		this.context = context;
		this.done = done;
	}

	static void start(CheckContext context, Runnable done) {
		TickBenchCheck bench = new TickBenchCheck(context, done);
		bench.setup();
		ServerTickEvents.START_SERVER_TICK.register(server -> bench.tickStartNs = System.nanoTime());
		ServerTickEvents.END_LEVEL_TICK.register(level -> bench.worldEndNs = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(server -> bench.afterServerTick());
	}

	private void setup() {
		ServerLevel level = context.level();
		CivServer civ = CivServer.get(level.getServer());
		WorldPlan world = WorldPlan.of(level).orElseThrow();
		SettlementSite capital = SettlementChecks.site(context, true, 0, 0);
		context.generate(capital.x(), capital.z(), GENERATED_RADIUS);

		int cellRadius = 4;
		for (int cx = -cellRadius; cx <= cellRadius && activeCount(civ) < TARGET_KINGDOMS; cx++) {
			for (int cz = -cellRadius; cz <= cellRadius && activeCount(civ) < TARGET_KINGDOMS; cz++) {
				List<SettlementSite> sites = world.sites().inCell(cx, cz);
				if (sites.isEmpty()) {
					continue;
				}
				List<SettlementPlan> plans = sites.stream().map(s -> world.settlement(s.key())).toList();
				Founding.found(civ.state(), plans, world.shapes(),
					plot -> civ.definitions().get(plot.definitionId()).flatMap(d -> d.level(plot.level())).orElseThrow(),
					civ.config());
			}
		}

		CommonListenerCookie cookie =
			CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "bench-player"), false);
		player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), cookie.clientInformation());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
		player.setInvulnerable(true);
		player.teleportTo(capital.x() + 2.5, capital.surfaceY() + 1, capital.z() + 0.5);
		level.getChunkSource().move(player);
		kingdomsAtStart = activeCount(civ);
	}

	private static int activeCount(CivServer civ) {
		return civ.state().kingdoms.size();
	}

	private void afterServerTick() {
		if (finished) {
			return;
		}
		long endNs = System.nanoTime();
		if (worldEndNs == 0 || tickStartNs == 0) {
			return;
		}
		tickCount++;
		if (tickCount <= WARMUP_TICKS) {
			return;
		}
		int idx = tickCount - WARMUP_TICKS - 1;
		if (idx < MEASURE_TICKS) {
			modSamples[idx] = Math.max(0L, endNs - worldEndNs);
			totalSamples[idx] = Math.max(0L, endNs - tickStartNs);
		}
		if (idx + 1 >= MEASURE_TICKS) {
			report();
		}
	}

	private void report() {
		finished = true;
		CivServer civ = CivServer.get(context.level().getServer());
		if (player != null) {
			context.level().getServer().getPlayerList().remove(player);
		}
		long[] sortedMod = Arrays.copyOf(modSamples, MEASURE_TICKS);
		long[] sortedTotal = Arrays.copyOf(totalSamples, MEASURE_TICKS);
		Arrays.sort(sortedMod);
		Arrays.sort(sortedTotal);
		double modP50 = toMs(percentile(sortedMod, 50));
		double modP95 = toMs(percentile(sortedMod, 95));
		double modMax = toMs(sortedMod[MEASURE_TICKS - 1]);
		double totalP95 = toMs(percentile(sortedTotal, 95));
		int kingdoms = civ.state().kingdoms.size();
		int villages = civ.state().villages.size();
		int citizens = civ.state().villages.stream().mapToInt(v -> v.citizens.size()).sum();
		String stats = String.format(Locale.ROOT,
			"%d kingdoms at start, %d at end (%d villages, %d citizens), %d ticks: mod p50=%.3f ms, p95=%.3f ms, max=%.3f ms, total p95=%.3f ms",
			kingdomsAtStart, kingdoms, villages, citizens, MEASURE_TICKS, modP50, modP95, modMax, totalP95);
		if (modP95 >= MAX_P95_MS) {
			context.report().add("FAIL " + NAME + ": " + stats);
		} else {
			context.report().add("PASS " + NAME + ": " + stats);
		}
		done.run();
	}

	private static long percentile(long[] sorted, int pct) {
		int idx = Math.clamp((int) Math.ceil((pct / 100.0) * sorted.length) - 1, 0, sorted.length - 1);
		return sorted[idx];
	}

	private static double toMs(long ns) {
		return ns / 1_000_000.0;
	}
}
