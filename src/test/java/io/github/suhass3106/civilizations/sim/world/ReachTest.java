package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class ReachTest {
	@Test
	void sameOwnerInAllQueryOrders() {
		FakeSampler sampler = new FakeSampler().biome((x, z) -> x < 160 ? "minecraft:plains" : "minecraft:forest");
		Map<String, Map<Long, Integer>> reaches = Map.of(
			"s:0:0:0", Reach.from(new Reach.ReachSite("s:0:0:0", 8, 8), sampler, Reach.DEFAULT_MAX_COST),
			"s:0:0:1", Reach.from(new Reach.ReachSite("s:0:0:1", 328, 8), sampler, Reach.DEFAULT_MAX_COST),
			"s:0:0:2", Reach.from(new Reach.ReachSite("s:0:0:2", 168, 248), sampler, Reach.DEFAULT_MAX_COST)
		);
		List<Long> chunks = new ArrayList<>();
		for (int x = -10; x < 30; x++) {
			for (int z = -5; z < 20; z++) {
				if (chunks.size() < 400) {
					chunks.add(new ChunkKey(x, z).packed());
				}
			}
		}
		List<Optional<String>> forward = chunks.stream().map(c -> Reach.owner(c, reaches)).toList();
		List<Long> reversed = new ArrayList<>(chunks);
		Collections.reverse(reversed);
		for (int i = 0; i < chunks.size(); i++) {
			assertEquals(forward.get(i), Reach.owner(chunks.get(i), reaches));
			assertEquals(forward.get(chunks.size() - 1 - i), Reach.owner(reversed.get(i), reaches));
		}
		List<Long> shuffled = new ArrayList<>(chunks);
		Collections.shuffle(shuffled, new Random(7));
		for (long chunk : shuffled) {
			int idx = chunks.indexOf(chunk);
			assertEquals(forward.get(idx), Reach.owner(chunk, reaches));
		}
	}

	@Test
	void bordersFollowARiver() {
		FakeSampler sampler = new FakeSampler()
			.land((x, z) -> x >= 512 && x < 544 ? Land.RIVER : Land.FARMLAND)
			.biome((x, z) -> x >= 512 && x < 544 ? "minecraft:river" : "minecraft:plains");
		Map<String, Map<Long, Integer>> reaches = Map.of(
			"s:0:0:0", Reach.from(new Reach.ReachSite("s:0:0:0", 8, 8), sampler, 360),
			"s:0:0:1", Reach.from(new Reach.ReachSite("s:0:0:1", 648, 8), sampler, 360)
		);
		for (int cx = 0; cx < 32; cx++) {
			assertEquals(Optional.of("s:0:0:0"), Reach.owner(new ChunkKey(cx, 0).packed(), reaches), "chunk " + cx);
		}
		assertEquals(Optional.of("s:0:0:1"), Reach.owner(new ChunkKey(34, 0).packed(), reaches));
	}

	@Test
	void oceanStopsTheReach() {
		FakeSampler sampler = new FakeSampler().land((x, z) -> x >= 80 ? Land.OCEAN : Land.FARMLAND);
		Map<Long, Integer> reach = Reach.from(new Reach.ReachSite("s:0:0:0", 8, 8), sampler, Reach.DEFAULT_MAX_COST);
		assertTrue(reach.containsKey(new ChunkKey(4, 0).packed()));
		assertFalse(reach.containsKey(new ChunkKey(5, 0).packed()));
		assertFalse(reach.containsKey(new ChunkKey(6, 0).packed()));
	}

	@Test
	void aSettlementHoldsItsGroundOverARiverAndTheSea() {
		FakeSampler sampler = new FakeSampler()
			.land((x, z) -> x >= 32 && x < 48 ? Land.RIVER : x >= 64 ? Land.OCEAN : Land.FARMLAND)
			.biome((x, z) -> "minecraft:biome_" + Math.floorDiv(x, 16));
		SettlementSite capital = new SettlementSite(new SiteKey(0, 0, 0), true, 8, 8, 64, "minecraft:plains", 1L);
		Map<Long, Integer> reach = Reach.from(Reach.ReachSite.of(capital), sampler, Reach.DEFAULT_MAX_COST);
		capital.pad().chunks().forEach(chunk -> assertTrue(reach.containsKey(chunk.packed()), chunk.toString()));
		assertFalse(reach.containsKey(new ChunkKey(8, 0).packed()));
	}

	@Test
	void equalCostGoesToTheLowerKey() {
		FakeSampler sampler = new FakeSampler();
		Map<String, Map<Long, Integer>> reaches = Map.of(
			"s:10:0:0", Reach.from(new Reach.ReachSite("s:10:0:0", 8, 8), sampler, Reach.DEFAULT_MAX_COST),
			"s:2:0:0", Reach.from(new Reach.ReachSite("s:2:0:0", 168, 8), sampler, Reach.DEFAULT_MAX_COST)
		);
		assertEquals(Optional.of("s:2:0:0"), Reach.owner(new ChunkKey(5, 0).packed(), reaches));
	}

	@Test
	void biomeChangeMovesTheBorder() {
		FakeSampler sampler = new FakeSampler()
			.biome((x, z) -> x >= 80 ? "minecraft:forest" : "minecraft:plains");
		Map<String, Map<Long, Integer>> reaches = Map.of(
			"s:0:0:0", Reach.from(new Reach.ReachSite("s:0:0:0", 8, 8), sampler, Reach.DEFAULT_MAX_COST),
			"s:0:0:1", Reach.from(new Reach.ReachSite("s:0:0:1", 200, 8), sampler, Reach.DEFAULT_MAX_COST)
		);
		assertEquals(Optional.of("s:0:0:0"), Reach.owner(new ChunkKey(5, 0).packed(), reaches));
		assertEquals(Optional.of("s:0:0:1"), Reach.owner(new ChunkKey(6, 0).packed(), reaches));
	}

	@Test
	void anOldSeatWinsATie() {
		long chunk = new ChunkKey(0, 0).packed();
		Map<Long, Integer> reach = Map.of(chunk, 40);
		assertEquals(Optional.of("s:0:0:0"), Reach.owner(chunk, Map.of("v:7", reach, "s:0:0:0", reach)));
		assertEquals(Optional.of("v:3"), Reach.owner(chunk, Map.of("v:12", reach, "v:3", reach)));
		assertEquals(Optional.of("v:12"), Reach.owner(chunk, Map.of("v:12", reach, "v:3", Map.of(chunk, 41))));
	}

	@Test
	void farLandIsWilderness() {
		FakeSampler sampler = new FakeSampler();
		Map<String, Map<Long, Integer>> reaches = Map.of(
			"s:0:0:0", Reach.from(new Reach.ReachSite("s:0:0:0", 8, 8), sampler, Reach.DEFAULT_MAX_COST)
		);
		assertEquals(Optional.empty(), Reach.owner(new ChunkKey(30, 0).packed(), reaches));
	}
}
