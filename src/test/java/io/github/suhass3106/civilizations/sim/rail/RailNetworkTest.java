package io.github.suhass3106.civilizations.sim.rail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.Passenger;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

public class RailNetworkTest {
	static RailEdge sampleEdgeWithLine10(int id) {
		RailEdge edge = new RailEdge(id, EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(10, 64, 0))));
		edge.ownerVillageId = 3;
		edge.status = EdgeStatus.BUILDING;
		edge.builtDistance = 4.5;
		edge.chunkIndex.add(new ChunkSpan(new ChunkKey(0, 0), 0, 10));
		edge.stampedTo.put(0, 2.0);
		edge.blockedAt = new Pos(5, 64, 0);
		edge.cost = 450;
		return edge;
	}

	public static RailNetwork sample() {
		RailNetwork n = new RailNetwork();
		n.nodes.add(new RailNode(n.newId(), new Vec3d(0, 64, 0), CardinalDir.WEST, 3, 7));
		n.nodes.add(new RailNode(n.newId(), new Vec3d(10, 64, 0), CardinalDir.EAST, 4, 8));
		n.edges.add(sampleEdgeWithLine10(n.newId()));
		n.reservedByNode.put(1, Set.of(new Pos(1, 64, 0), new Pos(2, 64, 0)));
		n.crossings.add(new FlatCrossing(n.newId(), new FlatCrossing.Arm(3, Map.of(0, new FlatCrossing.Range(3.5, 12))),
			new FlatCrossing.Arm(9, Map.of(0, new FlatCrossing.Range(7, 14), 1, new FlatCrossing.Range(8, 15)))));
		RailEdge retired = new RailEdge(n.newId(), EdgeKind.THROAT, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(0, 64, 5))));
		retired.stationVillageId = 3;
		retired.stationBuildingId = 7;
		retired.stationLevel = 2;
		retired.platformTrack = 0;
		n.retiredThroats.add(retired);
		TrainState train = new TrainState(n.newId(), 3, new Service(List.of(3, 5), 1), 1, List.of(CarKind.LOCOMOTIVE, CarKind.WAGON, CarKind.COACH));
		train.route = new ArrayList<>(List.of(new DirectedEdge(4, true, -1), new DirectedEdge(3, false, 1)));
		train.distance = 12.25;
		train.velocity = 0.5;
		train.phase = TrainPhase.CRUISING;
		train.phaseTicks = 9;
		train.cargo.put("minecraft:oak_log", 40L);
		train.food = 30;
		Citizen rider = new Citizen(11, "Rider", false, false);
		train.passengers.add(new Passenger(3, rider));
		train.orders.put("minecraft:cobblestone", 64L);
		train.maxDistance = 80;
		train.platformEdgeId = 4;
		train.turn = 6;
		train.exitPlace = 2;
		n.trains.add(train);
		n.hold(n.edges.getFirst(), train.id);
		n.sectionHolder.put(new Section(3, 1, 2), train.id);
		return n;
	}

	@Test
	void trainCopyIsIndependent() {
		RailNetwork n = sample();
		RailNetwork c = n.copy();
		c.trains.get(0).cargo.put("minecraft:oak_log", 1L);
		c.trains.get(0).passengers.get(0).citizen().job = Job.FARMER;
		assertNotEquals(n, c);
		assertNotEquals(c.trains.get(0).passengers.get(0).citizen(), n.trains.get(0).passengers.get(0).citizen());
	}

	@Test
	void newIdsIncrease() {
		RailNetwork n = new RailNetwork();
		assertEquals(1, n.newId());
		assertEquals(2, n.newId());
	}

	@Test
	void copyIsEqual() {
		RailNetwork n = sample();
		assertEquals(n, n.copy());
		assertEquals(n.hashCode(), n.copy().hashCode());
	}

	@Test
	void copyIsIndependent() {
		RailNetwork n = sample();
		RailNetwork c = n.copy();
		c.edges.get(0).builtDistance = 99;
		c.edges.get(0).stampedTo.put(0, 5.0);
		assertNotEquals(n, c);
		assertEquals(4.5, n.edges.get(0).builtDistance);
		assertEquals(2.0, n.edges.get(0).stampedTo.get(0));
	}

	@Test
	void replaceNodeKeepsOrder() {
		RailNetwork n = sample();
		n.replaceNode(n.node(1).orElseThrow().withoutStation());
		assertEquals(1, n.nodes.get(0).id());
		assertEquals(RailNode.NO_STATION, n.nodes.get(0).stationBuildingId());
		assertEquals(2, n.nodes.get(1).id());
	}

	@Test
	void edgeLengthComesFromSegments() {
		assertEquals(10.0, sampleEdgeWithLine10(1).length(), 1e-6);
	}

	@Test
	void lookupFindsEdgesById() {
		RailNetwork n = sample();
		assertEquals(3, n.edge(3).orElseThrow().id);
		assertEquals(true, n.edge(42).isEmpty());
	}
}
