package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.military.bench.TickSections;
import io.github.suhass3106.civilizations.show.StructureShows;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Locale;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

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
	private final BenchBattles battles = new BenchBattles();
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
		SettlementSite capital = SettlementChecks.site(context, true, 0, 0);
		context.generate(capital.x(), capital.z(), GENERATED_RADIUS);
		BenchSupport.foundKingdoms(level, TARGET_KINGDOMS);
		player = BenchSupport.player(level, capital.x() + 2.5, capital.surfaceY() + 1, capital.z() + 0.5);
		kingdomsAtStart = BenchSupport.kingdoms(level);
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
		battles.keepRunning(CivServer.get(context.level().getServer()).state());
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
		context.report().add(StructureShows.cost().report());
		context.level().getServer().getPlayerList().remove(player);
		double modP50 = TickSections.percentile(modSamples, 50);
		double modP95 = TickSections.percentile(modSamples, 95);
		double modMax = TickSections.percentile(modSamples, 100);
		double totalP95 = TickSections.percentile(totalSamples, 95);
		int kingdoms = civ.state().kingdoms.size();
		int villages = civ.state().villages.size();
		int citizens = civ.state().villages.stream().mapToInt(v -> v.citizens.size()).sum();
		String stats = String.format(Locale.ROOT,
			"%d kingdoms at start, %d at end (%d villages, %d citizens), %d far battles, %d ticks: mod p50=%.3f ms, p95=%.3f ms, max=%.3f ms, total p95=%.3f ms",
			kingdomsAtStart, kingdoms, villages, citizens, battles.started(), MEASURE_TICKS, modP50, modP95, modMax, totalP95);
		if (modP95 >= MAX_P95_MS) {
			context.report().add("FAIL " + NAME + ": " + stats);
		} else {
			context.report().add("PASS " + NAME + ": " + stats);
		}
		done.run();
	}
}
