package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

class StartPlaceTest {
	private static final WorldPlan WORLD = new WorldPlan(1, new FakeSampler(), new TestShapes(), true,
		KingdomSettings.defaults(), GreenerySettings.DEFAULT, false);

	@Test
	void theStartIsNearASettlement() {
		assertTrue(WORLD.isNearASettlement(WORLD.startNear(BlockPos.ZERO).orElseThrow()));
	}

	@Test
	void thePlaceBetweenTheSettlementsIsNotNearOne() {
		assertFalse(WORLD.isNearASettlement(emptyPlace()));
	}

	private static BlockPos emptyPlace() {
		for (int x = 0; x < SettlementSites.CELL; x += 100) {
			for (int z = 0; z < SettlementSites.CELL; z += 100) {
				if (distanceToSettlement(x, z) > 500) {
					return new BlockPos(x, 0, z);
				}
			}
		}
		throw new IllegalStateException("each place has a settlement");
	}

	private static double distanceToSettlement(int x, int z) {
		return WORLD.sites().nearest(x, z, WorldPlan.SEARCH_CELLS, site -> true)
			.map(site -> Math.hypot(site.x() - x, site.z() - z)).orElse(Double.POSITIVE_INFINITY);
	}
}
