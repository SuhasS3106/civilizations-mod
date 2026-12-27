package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.rail.RailConstructionService;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class WorldExecutor {
	private WorldExecutor() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(WorldExecutor::tick);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> ScaffoldPlan.clear());
	}

	public static void tick(MinecraftServer server) {
		CivServer civ = CivServer.get(server);
		ServerLevel level = server.overworld();
		int sharedBudget = civ.executionSettings().catchUpPerTick();
		List<Village> villages = civ.state().villages.stream()
			.filter(v -> !v.backlog.isEmpty() || !v.scaffolding.isEmpty())
			.sorted(Comparator.comparingInt(v -> v.id))
			.toList();
		for (Village village : villages) {
			if (village.backlog.isEmpty()) {
				sharedBudget = teardownRemote(level, civ, village, sharedBudget);
				continue;
			}
			if (!isLoaded(level, village.backlog.get(0).pos()) && !startsWithLoadedWork(level, village)) {
				continue;
			}
			if (BuilderDispatch.watched(level, civ, village) && !BuilderDispatch.buildersAreAway(level, civ, village)) {
				if (BuilderDispatch.hasBuilderBodies(civ, village)) {
					BuilderDispatch.work(level, civ, village);
				}
				continue;
			}
			BuilderDispatch.reset(civ, village);
			TrapGuard.Outcome guard = TrapGuard.checkHead(level, civ, village);
			if (guard != TrapGuard.Outcome.CLEAR) {
				civ.markDirty();
			}
			if (guard == TrapGuard.Outcome.HOLD) {
				continue;
			}
			int applied = applyFront(level, civ, village, sharedBudget);
			sharedBudget -= applied;
			if (applied > 0) {
				civ.markDirty();
			}
			if (village.backlog.isEmpty()) {
				civ.rushedSites().remove(village.id);
			}
		}
		RailConstructionService.drain(level, civ, Math.max(0, sharedBudget));
	}

	private static boolean startsWithLoadedWork(ServerLevel level, Village village) {
		if (village.paths.isEmpty()) {
			return false;
		}
		for (int i = 0; i < village.backlog.size(); i++) {
			if (isLoaded(level, village.backlog.get(i).pos())) {
				Collections.rotate(village.backlog, -i);
				return true;
			}
		}
		return false;
	}

	private static int applyFront(ServerLevel level, CivServer civ, Village village, int count) {
		int applied = 0;
		while (applied < count && applied < village.backlog.size()) {
			WorkItem item = village.backlog.get(applied);
			if (!isLoaded(level, item.pos()) || applied > 0 && TrapGuard.traps(level, civ, village, item)) {
				break;
			}
			BlockApplier.apply(level, Optional.of(village), item, false);
			applied++;
		}
		village.backlog.subList(0, applied).clear();
		return applied;
	}

	private static int teardownRemote(ServerLevel level, CivServer civ, Village village, int sharedBudget) {
		if (village.scaffolding.isEmpty() || sharedBudget <= 0) {
			return sharedBudget;
		}
		Set<Pos> retired = ScaffoldingSupport.retired(level, village, civ.builderReach()).stream()
			.filter(pos -> isLoaded(level, pos))
			.collect(java.util.stream.Collectors.toSet());
		if (retired.isEmpty()) {
			return sharedBudget;
		}
		boolean near = retired.stream().anyMatch(pos -> nearPlayer(level, pos, civ.visibleRadius()));
		if (near && BuilderDispatch.hasBuilderBodies(civ, village)) {
			return sharedBudget;
		}
		BuilderDispatch.reset(civ, village);
		int removed = 0;
		for (Pos pos : ScaffoldingSupport.sortedForTeardown(level, retired)) {
			if (removed >= sharedBudget) {
				break;
			}
			if (ScaffoldingSupport.removeScaffolding(level, village, pos, false)) {
				removed++;
			}
		}
		if (removed > 0) {
			civ.markDirty();
		}
		return sharedBudget - removed;
	}

	private static boolean isLoaded(ServerLevel level, Pos pos) {
		return level.getChunkSource().getChunkNow(pos.x() >> 4, pos.z() >> 4) != null;
	}

	public static boolean nearPlayer(ServerLevel level, Pos pos, int radius) {
		for (ServerPlayer player : level.players()) {
			double dx = player.getX() - pos.x();
			double dz = player.getZ() - pos.z();
			if (dx * dx + dz * dz <= (double) radius * radius) {
				return true;
			}
		}
		return false;
	}
}
