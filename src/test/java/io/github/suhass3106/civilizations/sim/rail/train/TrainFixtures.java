package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

final class TrainFixtures {
	static final int A = 1;
	static final int B = 2;
	static final int STATION_A = 10;
	static final int STATION_B = 20;
	static final double LINE = 200;
	static final double PORT = 55;
	static final double PLATFORM_HALF = 15;

	private TrainFixtures() {
	}

	static CivWorldState state(int platformsA, int platformsB) {
		CivWorldState state = new CivWorldState();
		Village a = new Village(A, "Alpha", new Pos(-40, 64, 0), 1L);
		Village b = new Village(B, "Beta", new Pos((int) LINE + 40, 64, 0), 2L);
		a.status = Village.Status.RULED;
		b.status = Village.Status.RULED;
		state.villages.add(a);
		state.villages.add(b);
		int nodeA = state.rail.newId();
		int nodeB = state.rail.newId();
		state.rail.nodes.add(new RailNode(nodeA, new Vec3d(0, 64, 0), CardinalDir.EAST, A, STATION_A));
		state.rail.nodes.add(new RailNode(nodeB, new Vec3d(LINE, 64, 0), CardinalDir.WEST, B, STATION_B));
		RailEdge main = new RailEdge(state.rail.newId(), EdgeKind.MAIN, nodeA, nodeB,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(LINE, 64, 0))));
		main.ownerVillageId = A;
		main.status = EdgeStatus.ACTIVE;
		main.builtDistance = main.length();
		state.rail.edges.add(main);
		for (int i = 0; i < platformsA; i++) {
			throat(state, nodeA, -1, A, STATION_A, i);
		}
		for (int i = 0; i < platformsB; i++) {
			throat(state, nodeB, 1, B, STATION_B, i);
		}
		return state;
	}

	static CivWorldState centredState(int platformsA, int platformsB) {
		CivWorldState state = state(0, 0);
		int nodeA = state.rail.nodes.get(0).id();
		int nodeB = state.rail.nodes.get(1).id();
		int farA = state.rail.newId();
		int farB = state.rail.newId();
		state.rail.nodes.add(new RailNode(farA, new Vec3d(-2 * PORT - PLATFORM_HALF * 2, 64, 0), CardinalDir.EAST, A,
			STATION_A));
		state.rail.nodes.add(new RailNode(farB, new Vec3d(LINE + 2 * PORT + PLATFORM_HALF * 2, 64, 0), CardinalDir.WEST,
			B, STATION_B));
		for (int i = 0; i < platformsA; i++) {
			centredThroat(state, nodeA, 0, -1, A, STATION_A, i);
			centredThroat(state, farA, -2 * PORT - PLATFORM_HALF * 2, 1, A, STATION_A, i);
		}
		for (int i = 0; i < platformsB; i++) {
			centredThroat(state, nodeB, LINE, 1, B, STATION_B, i);
			centredThroat(state, farB, LINE + 2 * PORT + PLATFORM_HALF * 2, -1, B, STATION_B, i);
		}
		return state;
	}

	private static void centredThroat(CivWorldState state, int node, double nodeX, int direction, int village,
			int building, int track) {
		double port = nodeX + direction * PORT;
		double middle = port + direction * PLATFORM_HALF;
		double z = track * 4;
		RailEdge edge = new RailEdge(state.rail.newId(), EdgeKind.THROAT, node, node, List.of(
			CubicBezier3D.line(new Vec3d(nodeX, 64, 0), new Vec3d(port, 64, z)),
			CubicBezier3D.line(new Vec3d(port, 64, z), new Vec3d(middle, 64, z))));
		edge.status = EdgeStatus.ACTIVE;
		edge.builtDistance = edge.length();
		edge.stationVillageId = village;
		edge.stationBuildingId = building;
		edge.platformTrack = track;
		state.rail.edges.add(edge);
	}

	private static void throat(CivWorldState state, int node, int direction, int village, int building, int track) {
		double x = direction < 0 ? 0 : LINE;
		RailEdge edge = new RailEdge(state.rail.newId(), EdgeKind.THROAT, node, node, List.of(CubicBezier3D.line(
			new Vec3d(x, 64, 0), new Vec3d(x + direction * 55, 64, track * 4))));
		edge.status = EdgeStatus.ACTIVE;
		edge.builtDistance = edge.length();
		edge.stationVillageId = village;
		edge.stationBuildingId = building;
		edge.platformTrack = track;
		state.rail.edges.add(edge);
	}

	static RailEdge main(CivWorldState state) {
		return state.rail.edges.stream().filter(e -> e.kind == EdgeKind.MAIN).findFirst().orElseThrow();
	}

	static int buy(CivWorldState state) {
		return buy(state, List.of(CarKind.LOCOMOTIVE, CarKind.WAGON, CarKind.COACH));
	}

	static int buy(CivWorldState state, List<CarKind> cars) {
		TrainDispatch.PurchaseResult result = TrainDispatch.buy(state, A, main(state).id, cars);
		return ((TrainDispatch.Bought) result).trainId();
	}
}
