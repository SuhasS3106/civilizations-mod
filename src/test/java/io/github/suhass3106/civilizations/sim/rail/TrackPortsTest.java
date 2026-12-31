package io.github.suhass3106.civilizations.sim.rail;

import static io.github.suhass3106.civilizations.sim.rail.CardinalDir.EAST;
import static io.github.suhass3106.civilizations.sim.rail.CardinalDir.NORTH;
import static io.github.suhass3106.civilizations.sim.rail.CardinalDir.SOUTH;
import static io.github.suhass3106.civilizations.sim.rail.CardinalDir.WEST;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.world.TestShapes;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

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
		assertEquals(List.of(new TrackPort(new Pos(16, 1, 2), EAST, 0, true),
			new TrackPort(new Pos(0, 1, 2), WEST, 0, true)), TrackPorts.find(blocks, footprint(17, 13)));
	}

	@Test
	void aFloorBesideTheRailsIsAPlatform() {
		Map<Pos, String> blocks = new HashMap<>();
		eastWestRow(blocks, 0, 16, 2, EAST_WEST);
		eastWestRow(blocks, 0, 16, 5, "minecraft:spruce_planks");
		assertTrue(TrackPorts.find(blocks, footprint(17, 13)).stream().noneMatch(TrackPort::passing));
	}

	@Test
	void aFewBlocksBesideTheRailsAreNoPlatform() {
		Map<Pos, String> blocks = new HashMap<>();
		eastWestRow(blocks, 0, 16, 2, EAST_WEST);
		eastWestRow(blocks, 0, 3, 5, "minecraft:spruce_planks");
		assertTrue(TrackPorts.find(blocks, footprint(17, 13)).stream().allMatch(TrackPort::passing));
	}

	@ParameterizedTest
	@CsvSource({"1,", "2,", "3,", "4,1", "5,3"})
	void levelFourAndFiveHaveOneTrackWithoutAPlatform(int level, Integer passing) {
		for (int rotation = 0; rotation < 4; rotation++) {
			Set<Integer> found = new TestShapes().get("civilizations:train_station/level_" + level, rotation).trackPorts()
				.stream().filter(TrackPort::passing).map(TrackPort::trackIndex).collect(Collectors.toSet());
			assertEquals(passing == null ? 0 : 1, found.size(), "level " + level + " rotation " + rotation);
			if (rotation == 0 && passing != null) {
				assertEquals(Set.of(passing), found);
			}
		}
	}

	@ParameterizedTest
	@CsvSource({"1,1", "2,1", "3,2", "4,3", "5,5"})
	void trainsSideBySideInAStationDoNotTouch(int level, int tracks) {
		List<Integer> rows = new TestShapes().get("civilizations:train_station/level_" + level, 0).trackPorts().stream()
			.filter(port -> port.outward() == EAST).map(port -> port.localPos().z()).sorted().toList();
		assertEquals(tracks, rows.size());
		for (int i = 1; i < rows.size(); i++) {
			assertTrue(rows.get(i) - rows.get(i - 1) >= RailEdge.TRACK_GAP, rows.toString());
		}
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
		assertEquals(List.of(new TrackPort(new Pos(-2, 1, -16), NORTH, 0, true),
			new TrackPort(new Pos(-2, 1, 0), SOUTH, 0, true)), TrackPorts.find(blocks, columns));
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
