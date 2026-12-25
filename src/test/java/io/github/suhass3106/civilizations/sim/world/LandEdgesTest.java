package io.github.suhass3106.civilizations.sim.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.kingdom.Territory.District;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.world.LandEdges.Edge;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LandEdgesTest {
	private static final District FOREST = new District("r:0:0:0", Resource.WOOD);
	private static final District ROCKS = new District("r:0:0:1", Resource.ORE);
	private static final ChunkKey CENTRE = new ChunkKey(0, 0);

	private static Map<ChunkKey, Optional<District>> surrounded(Optional<District> neighbour) {
		Map<ChunkKey, Optional<District>> known = new HashMap<>();
		for (ChunkKey side : List.of(new ChunkKey(1, 0), new ChunkKey(-1, 0), new ChunkKey(0, 1), new ChunkKey(0, -1))) {
			known.put(side, neighbour);
		}
		known.put(CENTRE, Optional.of(FOREST));
		return known;
	}

	@Test
	void aLoneChunkHasFourEdges() {
		assertEquals(Set.of(
			new Edge(15, 0, 0, 1, Resource.WOOD), new Edge(0, 0, 0, 1, Resource.WOOD),
			new Edge(0, 15, 1, 0, Resource.WOOD), new Edge(0, 0, 1, 0, Resource.WOOD)),
			Set.copyOf(LandEdges.of(surrounded(Optional.empty()))));
	}

	@Test
	void chunksOfOneLandHaveNoEdgeBetweenThem() {
		assertEquals(List.of(), LandEdges.of(surrounded(Optional.of(FOREST))));
	}

	@Test
	void twoLandsThatTouchEachHaveAnEdge() {
		List<Edge> edges = LandEdges.of(Map.of(CENTRE, Optional.of(FOREST), new ChunkKey(1, 0), Optional.of(ROCKS)));
		assertEquals(Set.of(new Edge(15, 0, 0, 1, Resource.WOOD), new Edge(16, 0, 0, 1, Resource.ORE)),
			Set.copyOf(edges));
	}

	@Test
	void anUnknownNeighbourIsNotAnEdge() {
		assertEquals(List.of(), LandEdges.of(Map.of(CENTRE, Optional.of(FOREST))));
	}

	@Test
	void aSettlementDistrictHasNoEdges() {
		District town = new District("s:0:0:0", null);
		assertEquals(List.of(), LandEdges.of(Map.of(CENTRE, Optional.of(town), new ChunkKey(1, 0), Optional.empty())));
	}
}
