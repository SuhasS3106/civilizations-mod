package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ResourceLandsTest {
	@Test
	void sixtyThreeChunksAreNotALand() {
		FakeSampler sampler = new FakeSampler().land((x, z) -> {
			int cx = Math.floorDiv(x, 16);
			int cz = Math.floorDiv(z, 16);
			return cx >= 8 && cx < 16 && cz >= 8 && cz < 16 && !(cx == 15 && cz == 15) ? Land.FOREST : Land.FARMLAND;
		});
		ResourceLands lands = new ResourceLands(1L, sampler, new SettlementSites(1L, sampler));
		assertEquals(Optional.empty(), lands.at(8, 8));
	}

	@Test
	void sixtyFourAre() {
		FakeSampler sampler = new FakeSampler().land((x, z) -> {
			int cx = Math.floorDiv(x, 16);
			int cz = Math.floorDiv(z, 16);
			return cx >= 8 && cx < 16 && cz >= 8 && cz < 16 ? Land.FOREST : Land.FARMLAND;
		});
		ResourceLands lands = new ResourceLands(1L, sampler, new SettlementSites(1L, sampler));
		Optional<ResourceLand> found = lands.at(8, 8);
		assertTrue(found.isPresent());
		assertEquals(Resource.WOOD, found.get().resource());
		assertEquals(64, found.get().chunks().size());
	}

	@Test
	void largeForestIsDivided() {
		FakeSampler sampler = new FakeSampler().land((x, z) -> Land.FOREST);
		ResourceLands lands = new ResourceLands(42L, sampler, new SettlementSites(42L, sampler));
		Set<String> keys = new HashSet<>();
		for (int cx = 0; cx < 96; cx += 16) {
			for (int cz = 0; cz < 96; cz += 16) {
				lands.at(cx, cz).ifPresent(land -> keys.add(land.key()));
			}
		}
		assertTrue(keys.size() > 1);
	}

	@Test
	void padIsNotResourceLand() {
		FakeSampler sampler = new FakeSampler().land((x, z) ->
			x >= 0 && x < 1024 && z >= 0 && z < 512 ? Land.FARMLAND : Land.ROCKY);
		SettlementSites sites = new SettlementSites(7L, sampler);
		SettlementSite site = sites.inCell(0, 0).getFirst();
		FakeSampler mixed = new FakeSampler().land((x, z) -> Land.ROCKY);
		ResourceLands lands = new ResourceLands(7L, mixed, sites);
		int padChunkX = Math.floorDiv(site.x(), 16);
		int padChunkZ = Math.floorDiv(site.z(), 16);
		assertEquals(Optional.empty(), lands.at(padChunkX, padChunkZ));
	}
}
