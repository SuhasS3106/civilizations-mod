package io.github.suhass3106.civilizations.growth;

import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;

public final class DockSearches {
	public static final long WORK_IN_A_TICK = 500;
	private final Map<Integer, DockSearch> running = new LinkedHashMap<>();

	void add(DockSearch search) {
		running.put(search.village().id, search);
	}

	public boolean isRunning(Village village) {
		DockSearch search = running.get(village.id);
		return search != null && search.village() == village;
	}

	public long tick(ServerLevel level, CivServer civ) {
		running.values().removeIf(search -> !civ.state().villages.contains(search.village()));
		if (running.isEmpty()) {
			return 0;
		}
		DockSearch search = running.values().iterator().next();
		if (!search.isFinished()) {
			return search.search(WORK_IN_A_TICK);
		}
		running.remove(search.village().id);
		GrowthService.finishDockSearch(level, civ, search);
		return 0;
	}
}
