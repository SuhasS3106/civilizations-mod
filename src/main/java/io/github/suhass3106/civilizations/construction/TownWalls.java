package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;

public final class TownWalls {
	private TownWalls() {
	}

	public static Set<Pos> columns(ServerLevel level, Village village) {
		return village.siteKey == null ? Set.of() : WorldPlan.of(level)
			.map(plan -> plan.settlement(SiteKey.parse(village.siteKey)).wallColumns(plan.shapes())).orElse(Set.of());
	}
}
