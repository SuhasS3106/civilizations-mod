package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.rail.NoiseTerrainProbe;
import io.github.suhass3106.civilizations.sim.world.SettlementSite;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.StructureTags;

final class SettlementChecks {
	private static final int VILLAGE_SEARCH_CHUNKS = 100;
	private static final int SEARCH_CELLS = 6;

	private SettlementChecks() {
	}

	static void register() {
		WorldgenCheck.register("noVanillaVillage", SettlementChecks::noVanillaVillage);
		WorldgenCheck.register("railProbeSeesThePad", SettlementChecks::railProbeSeesThePad);
	}

	private static WorldPlan plan(CheckContext context) {
		return WorldPlan.of(context.level()).orElseThrow(() -> new IllegalStateException("The overworld has no plan"));
	}

	private static SettlementSite site(CheckContext context, boolean capital) {
		return plan(context).sites().nearest(0, 0, SEARCH_CELLS, site -> site.capital() == capital)
			.orElseThrow(() -> new IllegalStateException("No settlement near the origin"));
	}

	private static void railProbeSeesThePad(CheckContext context) {
		for (boolean capital : new boolean[] {false, true}) {
			SettlementSite site = site(context, capital);
			int groundY = new NoiseTerrainProbe(context.level()).groundY(site.x() + 60, site.z() - 60);
			if (groundY != site.surfaceY() + 1) {
				context.fail(site + " has the ground at " + groundY);
			}
			context.note(site.toString());
		}
	}

	private static void noVanillaVillage(CheckContext context) {
		BlockPos village = context.level().findNearestMapStructure(StructureTags.VILLAGE, BlockPos.ZERO,
			VILLAGE_SEARCH_CHUNKS, false);
		if (village != null) {
			context.fail("a village at " + village.toShortString());
		}
		if (WorldPlan.of(context.level()).isEmpty()) {
			context.fail("the overworld has no world plan");
		}
	}
}
