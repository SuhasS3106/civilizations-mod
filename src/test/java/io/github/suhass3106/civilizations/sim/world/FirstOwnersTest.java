package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.kingdom.KingdomSettings;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.ResourceLand;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FirstOwnersTest {
	@Test
	void neighbourLandStartsWithAKingdom() {
		FakeSampler sampler = new FakeSampler().land((x, z) -> {
			int cx = Math.floorDiv(x, 16);
			int cz = Math.floorDiv(z, 16);
			if (cx >= 12 && cx < 20 && cz >= 38 && cz < 46) {
				return Land.FOREST;
			}
			return x >= 0 && x < 1024 && z >= 0 && z < 512 ? Land.FARMLAND : Land.OTHER;
		});
		SettlementSites sites = new SettlementSites(3L, sampler);
		ResourceLands lands = new ResourceLands(3L, sampler, sites);
		ResourceLand forest = lands.at(16, 42).orElseThrow();
		FirstOwners owners = new FirstOwners(3L, sites, lands, false, KingdomSettings.defaults());
		assertEquals(Optional.of("0:0"), owners.siteCell(forest.key()));
	}

	@Test
	void settingOffLeavesTheRestUnclaimed() {
		FakeSampler sampler = new FakeSampler().land((x, z) -> {
			int cx = Math.floorDiv(x, 16);
			int cz = Math.floorDiv(z, 16);
			if (cx >= 76 && cx < 84 && cz >= 76 && cz < 84) {
				return Land.ROCKY;
			}
			return x >= 0 && x < 1024 && z >= 0 && z < 512 ? Land.FARMLAND : Land.OTHER;
		});
		SettlementSites sites = new SettlementSites(5L, sampler);
		ResourceLands lands = new ResourceLands(5L, sampler, sites);
		ResourceLand far = lands.at(80, 80).orElseThrow();
		FirstOwners owners = new FirstOwners(5L, sites, lands, false, KingdomSettings.defaults());
		assertEquals(Optional.empty(), owners.siteCell(far.key()));
	}

	@Test
	void settingOnGivesAboutHalf() {
		FakeSampler sampler = new FakeSampler().land((x, z) -> {
			int cellX = Math.floorDiv(x, SettlementSites.CELL);
			int cellZ = Math.floorDiv(z, SettlementSites.CELL);
			if (Math.floorMod(cellZ, 3) == 0 && Math.floorMod(x, SettlementSites.CELL) < 1024
					&& Math.floorMod(z, SettlementSites.CELL) < 512) {
				return Land.FARMLAND;
			}
			if (Math.floorMod(cellZ, 3) == 1) {
				int cx = Math.floorDiv(x, 16);
				int cz = Math.floorDiv(z, 16);
				int lx = Math.floorMod(cx, 32);
				int lz = Math.floorMod(cz, 32);
				if (lx >= 12 && lx < 20 && lz >= 12 && lz < 20) {
					return Land.FOREST;
				}
			}
			return Land.OTHER;
		});
		SettlementSites sites = new SettlementSites(11L, sampler);
		ResourceLands lands = new ResourceLands(11L, sampler, sites);
		FirstOwners owners = new FirstOwners(11L, sites, lands, true, KingdomSettings.defaults());
		Set<String> keys = new HashSet<>();
		int owned = 0;
		for (int tz = 0; keys.size() < 200; tz++) {
			for (int tx = 0; tx < 20 && keys.size() < 200; tx++) {
				Optional<ResourceLand> land = lands.at(tx * 32 + 15, tz * 32 + 15);
				if (land.isPresent() && keys.add(land.get().key())) {
					if (owners.siteCell(land.get().key()).isPresent()) {
						owned++;
					}
				}
			}
		}
		assertEquals(200, keys.size());
		assertTrue(owned >= 80 && owned <= 120, "owned=" + owned);
	}
}
