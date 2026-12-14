package io.github.suhass3106.civilizations.sim.rail;

import static io.github.suhass3106.civilizations.sim.rail.CardinalDir.EAST;
import static io.github.suhass3106.civilizations.sim.rail.CardinalDir.NORTH;
import static io.github.suhass3106.civilizations.sim.rail.CardinalDir.SOUTH;
import static io.github.suhass3106.civilizations.sim.rail.CardinalDir.WEST;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class TrackPortsTest {
	private static final String EAST_WEST = "minecraft:rail[shape=east_west]";

	private static Set<Pos> footprint(int width, int depth) {
		Set<Pos> columns = new HashSet<>();
		for (int x = 0; x < width; x++) {
			for (int z = 0; z < depth; z++) {
				columns.add(new Pos(x, 0, z));
			}
		}
		return columns;
	}

	private static void eastWestRow(Map<Pos, String> blocks, int fromX, int toX, int z, String block) {
		for (int x = fromX; x <= toX; x++) {
			blocks.put(new Pos(x, 1, z), block);
		}
	}

	@Test
	void levelOneStationHasTwoPorts() {
		Map<Pos, String> blocks = new HashMap<>();
		eastWestRow(blocks, 0, 16, 2, EAST_WEST);
		blocks.put(new Pos(5, 0, 2), "minecraft:stone");
		assertEquals(List.of(new TrackPort(new Pos(16, 1, 2), EAST, 0), new TrackPort(new Pos(0, 1, 2), WEST, 0)),
			TrackPorts.find(blocks, footprint(17, 13)));
	}

	@Test
	void twoTracksGetTwoIndices() {
		Map<Pos, String> blocks = new HashMap<>();
		eastWestRow(blocks, 0, 16, 7, EAST_WEST);
		eastWestRow(blocks, 0, 16, 2, "minecraft:powered_rail[powered=false,shape=east_west,waterlogged=false]");
		List<TrackPort> ports = TrackPorts.find(blocks, footprint(17, 13));
		assertEquals(Set.of(0, 1), ports.stream().map(TrackPort::trackIndex).collect(Collectors.toSet()));
		assertEquals(2, ports.get(0).localPos().z());
		assertEquals(7, ports.get(3).localPos().z());
	}

	@Test
	void northSouthRailsGiveNorthAndSouthPorts() {
		Map<Pos, String> blocks = new HashMap<>();
		for (int z = -16; z <= 0; z++) {
			blocks.put(new Pos(-2, 1, z), "minecraft:rail[shape=north_south]");
		}
		Set<Pos> columns = new HashSet<>();
		for (int x = -12; x <= 0; x++) {
			for (int z = -16; z <= 0; z++) {
				columns.add(new Pos(x, 0, z));
			}
		}
		assertEquals(List.of(new TrackPort(new Pos(-2, 1, -16), NORTH, 0), new TrackPort(new Pos(-2, 1, 0), SOUTH, 0)),
			TrackPorts.find(blocks, columns));
	}

	@Test
	void innerRailEndIsNotAPort() {
		Map<Pos, String> blocks = new HashMap<>();
		eastWestRow(blocks, 3, 10, 2, EAST_WEST);
		assertTrue(TrackPorts.find(blocks, footprint(17, 13)).isEmpty());
	}

	@Test
	void ascendingRailIsNotAPort() {
		Map<Pos, String> blocks = new HashMap<>();
		blocks.put(new Pos(16, 1, 2), "minecraft:rail[shape=ascending_east]");
		blocks.put(new Pos(0, 1, 2), "minecraft:rail[shape=ascending_west]");
		assertTrue(TrackPorts.find(blocks, footprint(17, 13)).isEmpty());
	}

	@Test
	void railOnAnotherLayerIsNotAPort() {
		Map<Pos, String> blocks = new HashMap<>();
		blocks.put(new Pos(16, 2, 2), EAST_WEST);
		assertTrue(TrackPorts.find(blocks, footprint(17, 13)).isEmpty());
	}
}
