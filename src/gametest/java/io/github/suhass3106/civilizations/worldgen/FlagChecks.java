package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.construction.WorldTerrain;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.kingdom.FlagGround;
import io.github.suhass3106.civilizations.sim.kingdom.FlagRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Flags;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import java.util.Map;
import java.util.TreeMap;

final class FlagChecks {
	private static final int PLACES_ACROSS = 9;
	private static final int STEP = 350;
	private static final int LOADED_RADIUS = FlagGround.RADIUS + 1;
	private static final int DRY_PLACES_FOR_A_GOOD_ONE = 10;
	private static final String GOOD = "GOOD";

	private FlagChecks() {
	}

	static void register() {
		WorldgenCheck.register("naturalLandTakesAFlag", FlagChecks::naturalLandTakesAFlag);
	}

	private static void naturalLandTakesAFlag(CheckContext context) {
		WorldPlan world = WorldPlan.of(context.level()).orElseThrow();
		SettlementSite home = world.sites().nearest(0, 0, WorldPlan.SEARCH_CELLS, SettlementSite::capital).orElseThrow();
		WorldTerrain terrain = new WorldTerrain(context.level());
		Map<String, Integer> results = new TreeMap<>();
		for (int across = 0; across < PLACES_ACROSS; across++) {
			for (int down = 0; down < PLACES_ACROSS; down++) {
				int x = home.x() + (across - PLACES_ACROSS / 2) * STEP;
				int z = home.z() + (down - PLACES_ACROSS / 2) * STEP;
				if (world.sites().near(x, z, Flags.MIN_DISTANCE).isEmpty()) {
					context.generate(x, z, LOADED_RADIUS);
					Pos flag = new Pos(x, terrain.surfaceY(x, z) + 1, z);
					results.merge(FlagGround.refusal(terrain, flag).map(Enum::name).orElse(GOOD), 1, Integer::sum);
				}
			}
		}
		int good = results.getOrDefault(GOOD, 0);
		int dry = good + results.getOrDefault(FlagRefusal.UNEVEN_GROUND.name(), 0);
		context.note("places far from each settlement: " + results);
		if (good * DRY_PLACES_FOR_A_GOOD_ONE < dry || good == 0) {
			context.fail("only " + good + " of " + dry + " dry places take a flag");
		}
	}
}
