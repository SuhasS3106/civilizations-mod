package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.WorkItem;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;

public final class FarDocks {
	private static final double ALL_THE_LABOUR = 1_000_000;

	private FarDocks() {
	}

	public static void build(ServerLevel level, CivServer civ, Village village) {
		ConstructionJob job = village.constructionQueue.removeFirst();
		for (WorkItem item : job.addLabour(ALL_THE_LABOUR)) {
			BlockApplier.apply(level, Optional.of(village), item, false);
		}
		village.buildings.add(job.target);
		civ.roads().clear();
	}

	public static void assertPathInTheNetwork(GameTestHelper context, ServerLevel level, CivServer civ, Village village) {
		Set<Pos> network = civ.roads().network(level, village);
		Set<Pos> missing = new HashSet<>(village.paths);
		missing.removeAll(network);
		context.assertTrue(missing.isEmpty(), missing.size() + " of " + village.paths.size()
			+ " path blocks are not in the road network, for example " + missing.stream().findFirst());
	}
}
