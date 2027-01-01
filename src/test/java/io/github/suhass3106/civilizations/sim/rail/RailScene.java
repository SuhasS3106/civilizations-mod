package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.TrainDispatch;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.List;
import java.util.Set;

public final class RailScene {
	public static final double TRACK = 70;
	private static final int BUILDING = 1;
	private static final double SIDING = 120;

	public final CivWorldState state;
	public final RailNetwork network;

	public RailScene() {
		this(new CivWorldState());
	}

	public RailScene(CivWorldState state) {
		this.state = state;
		network = state.rail;
	}

	public int station(int x, int z, int tracks) {
		int village = state.villages.size() + 1;
		Village town = new Village(village, "Town " + village, new Pos(x, 64, z), village);
		town.treasury.deposit(100_000);
		state.villages.add(town);
		station(town, tracks);
		return village;
	}

	public void station(Village town, int tracks) {
		int village = town.id;
		int x = town.centre.x();
		int z = town.centre.z();
		for (CardinalDir side : List.of(CardinalDir.WEST, CardinalDir.EAST)) {
			Vec3d gate = new Vec3d(x + side.dx() * TRACK, 64, z);
			RailNode node = new RailNode(network.newId(), gate, side, village, BUILDING);
			network.nodes.add(node);
			for (int track = 0; track < tracks; track++) {
				addThroat(node, new Vec3d(x, 64, z + track * 4), track);
			}
		}
	}

	private void addThroat(RailNode node, Vec3d middle, int track) {
		Vec3d port = middle.add(node.outward().vector().scale(TRACK / 3));
		RailEdge throat = new RailEdge(network.newId(), EdgeKind.THROAT, node.id(), node.id(),
			List.of(CubicBezier3D.line(node.position(), port), CubicBezier3D.line(port, middle)));
		throat.status = EdgeStatus.ACTIVE;
		throat.builtDistance = throat.length();
		throat.stationVillageId = node.villageId();
		throat.stationBuildingId = BUILDING;
		throat.stationLevel = 1;
		throat.platformTrack = track;
		network.edges.add(throat);
	}

	public RailNode gate(int village, CardinalDir side) {
		return network.nodes.stream().filter(n -> n.villageId() == village && n.outward() == side).findFirst()
			.orElseThrow();
	}

	public RailEdge line(int from, CardinalDir fromSide, int to, CardinalDir toSide) {
		return line(gate(from, fromSide), Gate.MIDDLE, gate(to, toSide), Gate.MIDDLE);
	}

	public RailEdge line(int from, int fromPlace, int to, int toPlace) {
		return line(gate(from, CardinalDir.EAST), fromPlace, gate(to, CardinalDir.WEST), toPlace);
	}

	private RailEdge line(RailNode start, int fromPlace, RailNode end, int toPlace) {
		return line(start, end, new Gate.Places(fromPlace, toPlace, 1), 1);
	}

	public RailEdge wideLine(int from, int to, int tracks) {
		RailNode start = gate(from, CardinalDir.EAST);
		RailNode end = gate(to, CardinalDir.WEST);
		return line(start, end, Gate.choose(network, start.id(), end.id()).orElseThrow(), tracks);
	}

	public RailEdge line(RailNode start, RailNode end, Gate.Places places, int tracks) {
		RailEdge line = new RailEdge(network.newId(), EdgeKind.MAIN, start.id(), end.id(),
			List.of(CubicBezier3D.line(Gate.position(start, places.from()), Gate.position(end, places.to()))));
		line.fromPlace = places.from();
		line.toPlace = places.to();
		line.side = places.side();
		line.tracks = tracks;
		line.ownerVillageId = start.villageId();
		line.status = EdgeStatus.ACTIVE;
		line.builtDistance = line.length();
		network.edges.add(line);
		Gate.layPlaces(network);
		return line;
	}

	public RailEdge line(int from, int to) {
		return line(from, CardinalDir.EAST, to, CardinalDir.WEST);
	}

	public RailEdge siding(int village, CardinalDir side, int place) {
		Village town = state.villages.get(village - 1);
		int camp = town.newId();
		int platform = town.newId();
		town.buildings.add(building(camp, "civilizations:lumber_camp", town.centre));
		town.buildings.add(building(platform, Building.LOADING_PLATFORM, town.centre));
		RailNode gate = gate(village, side);
		Vec3d start = Gate.position(gate, place);
		Vec3d end = start.add(side.vector().scale(SIDING));
		RailNode far = new RailNode(network.newId(), end, side.opposite(), village, RailNode.NO_STATION);
		network.nodes.add(far);
		RailEdge siding = new RailEdge(network.newId(), EdgeKind.MAIN, gate.id(), far.id(),
			List.of(CubicBezier3D.line(start, end)));
		siding.fromPlace = place;
		siding.toPlace = Gate.NO_GATE;
		siding.ownerVillageId = village;
		siding.status = EdgeStatus.ACTIVE;
		siding.builtDistance = siding.length();
		network.edges.add(siding);
		network.sidings.add(new Siding(siding.id, camp, town.centre, 0, platform));
		Gate.layPlaces(network);
		return siding;
	}

	private static Building building(int id, String definition, Pos origin) {
		return new Building(id, definition, 1, origin, 0, Set.of(), 0, 0);
	}

	public void markCrossings() {
		network.edges.stream().filter(line -> line.kind == EdgeKind.MAIN)
			.forEach(line -> network.setCrossings(line.id, LineCrossings.of(network, line.id).flat(line)));
	}

	public TrainState train(int village, RailEdge line) {
		TrainDispatch.PurchaseResult result =
			TrainDispatch.buy(state, village, line.id, List.of(CarKind.LOCOMOTIVE, CarKind.WAGON));
		return network.train(assertInstanceOf(TrainDispatch.Bought.class, result, result.toString()).trainId()).orElseThrow();
	}
}
