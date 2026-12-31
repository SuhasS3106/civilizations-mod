package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.List;
import org.junit.jupiter.api.Test;

class RailLinesTest {
	private static final RailSettings SETTINGS = RailSettings.defaults();

	private static CivWorldState state() {
		CivWorldState state = new CivWorldState();
		for (int id = 1; id <= 3; id++) {
			state.villages.add(new Village(id, "V" + id, new Pos(id * 100, 64, 0), id));
		}
		Kingdom kingdom = new Kingdom(1);
		kingdom.villageIds.addAll(List.of(1, 2));
		state.kingdoms.add(kingdom);
		for (int id = 1; id <= 3; id++) {
			state.rail.nodes.add(new RailNode(state.rail.newId(), new Vec3d(id * 100, 64, 0), CardinalDir.EAST, id,
				RailNode.NO_STATION));
		}
		line(state, 1, 2, 1);
		line(state, 2, 3, 3);
		return state;
	}

	private static void line(CivWorldState state, int from, int to, int owner) {
		RailEdge edge = new RailEdge(state.rail.newId(), EdgeKind.MAIN, from, to, List.of(CubicBezier3D.line(
			new Vec3d(from * 100, 64, 0), new Vec3d(to * 100, 64, 0))));
		edge.ownerVillageId = owner;
		edge.status = EdgeStatus.ACTIVE;
		edge.builtDistance = 100;
		edge.cost = 250;
		state.rail.edges.add(edge);
	}

	@Test
	void onlyLinesOfTheKingdomAreListed() {
		ViewPart.LinesPart part = RailLines.of(state(), 2, SETTINGS);
		assertEquals(1, part.lines().size());
		assertEquals("V1", part.lines().get(0).from());
		assertEquals("V2", part.lines().get(0).to());
		assertEquals(250, part.lines().get(0).cost());
		assertEquals(1, part.lines().get(0).fromVillageId());
		assertEquals(2, part.lines().get(0).toVillageId());
	}

	@Test
	void trainsAreListedUnderTheirLine() {
		RailScene scene = new RailScene();
		CivWorldState state = scene.state;
		int home = scene.station(0, 0, 1);
		TrainState train = scene.train(home, scene.line(home, scene.station(1000, 0, 1)));
		train.cargo.put("minecraft:oak_log", 4L);
		train.orders.put("minecraft:wheat", 32L);
		ViewPart.TrainRow row = RailLines.of(state, 1, SETTINGS).lines().get(0).trains().get(0);
		assertEquals(train.id, row.trainId());
		assertEquals(4L, row.cargo().get("minecraft:oak_log"));
		assertEquals(List.of(CarKind.LOCOMOTIVE, CarKind.WAGON), row.cars());
		assertEquals(32L, row.orders().get("minecraft:wheat"));
	}

	@Test
	void onlyKingdomVillagesWithAStationAreStations() {
		CivWorldState state = state();
		state.rail.nodes.add(new RailNode(state.rail.newId(), new Vec3d(110, 64, 20), CardinalDir.EAST, 1, 7));
		state.rail.nodes.add(new RailNode(state.rail.newId(), new Vec3d(130, 64, 40), CardinalDir.WEST, 1, 7));
		state.rail.nodes.add(new RailNode(state.rail.newId(), new Vec3d(300, 64, 0), CardinalDir.WEST, 3, 9));
		List<ViewPart.StationRow> stations = RailLines.of(state, 1, SETTINGS).stations();
		assertEquals(List.of(new ViewPart.StationRow(1, "V1", 120, 30)), stations);
	}

	@Test
	void termsComeFromTheSettings() {
		ViewPart.RailTerms terms = RailLines.of(state(), 1, SETTINGS).terms();
		assertEquals(SETTINGS.coinsPerBlock(), terms.coinsPerBlock());
		assertEquals(SETTINGS.maxRouteLength(), terms.maxRouteLength());
	}
}
