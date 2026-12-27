package io.github.suhass3106.civilizations.world;

import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.kingdom.Founding;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import io.github.suhass3106.civilizations.sim.world.SettlementSites;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.concurrent.RejectedExecutionException;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class KingdomActivation {
	private static final int INTERVAL_TICKS = 100;
	private static final double SLOW_PART_MS = 5.0;
	private static final double NS_PER_MS = 1_000_000.0;
	private static final Logger LOGGER = LoggerFactory.getLogger(KingdomActivation.class);

	private record Near(SiteKey cell, double distance) {
	}

	private record PendingSettlement(Kingdom kingdom, SettlementPlan plan, WorldPlan world) {
	}

	private final Map<SiteKey, Optional<SettlementSite>> capitals = new HashMap<>();
	private final Queue<PendingSettlement> pending = new ArrayDeque<>();
	private boolean working;

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			CivServer civ = CivServer.get(server);
			civ.kingdomActivation().drainOne(server, civ);
			if (TickSlot.ACTIVATION.isDue(server.getTickCount(), INTERVAL_TICKS)) {
				civ.kingdomActivation().step(server, civ);
			}
		});
	}

	private void drainOne(MinecraftServer server, CivServer civ) {
		PendingSettlement next = pending.poll();
		if (next == null || civ.planningStopped().get()) {
			return;
		}
		long t0 = System.nanoTime();
		Founding.addSettlement(civ.state(), next.kingdom(), next.plan(), next.world().shapes(),
			plot -> civ.definitions().get(plot.definitionId()).flatMap(d -> d.level(plot.level())).orElseThrow(),
			civ.config());
		long t1 = System.nanoTime();
		civ.markDirty();
		long t2 = System.nanoTime();
		double totalMs = (t2 - t0) / NS_PER_MS;
		if (totalMs >= SLOW_PART_MS) {
			LOGGER.info(
				"KingdomActivation tick={}: drainOne kingdom={} total={} ms (addSettlement={} ms, markDirty={} ms, remaining={})",
				server.getTickCount(), next.kingdom().name, formatMs(totalMs),
				formatMs((t1 - t0) / NS_PER_MS), formatMs((t2 - t1) / NS_PER_MS), pending.size());
		}
	}

	private void step(MinecraftServer server, CivServer civ) {
		if (!working && pending.isEmpty()) {
			long t0 = System.nanoTime();
			WorldPlan.of(server.overworld())
				.ifPresent(world -> nearest(server, civ).ifPresent(cell -> work(server, civ, world, cell)));
			double totalMs = (System.nanoTime() - t0) / NS_PER_MS;
			if (totalMs >= SLOW_PART_MS) {
				LOGGER.info("KingdomActivation tick={}: step nearest+submit={} ms",
					server.getTickCount(), formatMs(totalMs));
			}
		}
	}

	private Optional<SiteKey> nearest(MinecraftServer server, CivServer civ) {
		int radius = civ.kingdomSettings().activationDistance();
		Near best = null;
		for (ServerPlayer player : server.overworld().players()) {
			int x = player.getBlockX();
			int z = player.getBlockZ();
			for (int cellX = cell(x - radius); cellX <= cell(x + radius); cellX++) {
				for (int cellZ = cell(z - radius); cellZ <= cell(z + radius); cellZ++) {
					SiteKey key = new SiteKey(cellX, cellZ, 0);
					double distance = distance(key, x, z);
					if (distance <= radius && (best == null || distance < best.distance())
							&& Founding.founded(civ.state(), key).isEmpty()) {
						best = new Near(key, distance);
					}
				}
			}
		}
		return Optional.ofNullable(best).map(Near::cell);
	}

	private double distance(SiteKey key, int x, int z) {
		Optional<SettlementSite> capital = capitals.get(key);
		if (capital == null) {
			return Math.hypot(outside(key.cellX(), x), outside(key.cellZ(), z));
		}
		return capital.map(site -> Math.hypot(site.x() - x, site.z() - z)).orElse(Double.POSITIVE_INFINITY);
	}

	private static int outside(int cell, int position) {
		int min = cell * SettlementSites.CELL;
		return position - Math.clamp(position, min, min + SettlementSites.CELL - 1);
	}

	private static int cell(int position) {
		return Math.floorDiv(position, SettlementSites.CELL);
	}

	private void work(MinecraftServer server, CivServer civ, WorldPlan world, SiteKey cell) {
		working = true;
		try {
			civ.planningExecutor().execute(() -> {
				List<SettlementPlan> plans = plans(world, cell);
				server.execute(() -> finish(server, civ, world, cell, plans));
			});
		} catch (RejectedExecutionException stopped) {
			working = false;
			LOGGER.debug("The planning pool is stopped");
		}
	}

	private static List<SettlementPlan> plans(WorldPlan world, SiteKey cell) {
		try {
			return world.sites().inCell(cell.cellX(), cell.cellZ()).stream()
				.map(site -> world.settlement(site.key())).toList();
		} catch (RuntimeException broken) {
			LOGGER.error("The kingdom of the cell {}, {} cannot start", cell.cellX(), cell.cellZ(), broken);
			return List.of();
		}
	}

	private void finish(MinecraftServer server, CivServer civ, WorldPlan world, SiteKey cell, List<SettlementPlan> plans) {
		working = false;
		if (civ.planningStopped().get()) {
			return;
		}
		Optional<SettlementSite> capital = plans.stream().findFirst().map(SettlementPlan::site);
		capitals.put(cell, capital);
		if (capital.isPresent()
				&& withinRadius(server, civ, capital.get())
				&& Founding.founded(civ.state(), cell).isEmpty()) {
			long t0 = System.nanoTime();
			Kingdom kingdom = Founding.begin(civ.state(), capital.get());
			long t1 = System.nanoTime();
			for (SettlementPlan plan : plans) {
				pending.add(new PendingSettlement(kingdom, plan, world));
			}
			drainOne(server, civ);
			long t2 = System.nanoTime();
			LOGGER.info(
				"KingdomActivation tick={}: kingdom={} settlements={} total={} ms (begin={} ms, firstDrain={} ms)",
				server.getTickCount(), kingdom.name, plans.size(), formatMs((t2 - t0) / NS_PER_MS),
				formatMs((t1 - t0) / NS_PER_MS), formatMs((t2 - t1) / NS_PER_MS));
		}
	}

	private static boolean withinRadius(MinecraftServer server, CivServer civ, SettlementSite capital) {
		int radius = civ.kingdomSettings().activationDistance();
		for (ServerPlayer player : server.overworld().players()) {
			if (Math.hypot(capital.x() - player.getBlockX(), capital.z() - player.getBlockZ()) <= radius) {
				return true;
			}
		}
		return false;
	}

	private static String formatMs(double ms) {
		return String.format(java.util.Locale.ROOT, "%.2f", ms);
	}
}
