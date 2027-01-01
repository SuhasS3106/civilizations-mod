package io.github.suhass3106.civilizations.persist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNetworkTest;
import io.github.suhass3106.civilizations.sim.rail.RailScene;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.Siding;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.List;
import java.util.Optional;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

class RailCodecsTest {
	private static <O> RailNetwork roundTrip(DynamicOps<O> ops, RailNetwork network) {
		O encoded = RailCodecs.NETWORK.encodeStart(ops, network).getOrThrow();
		return RailCodecs.NETWORK.parse(ops, encoded).getOrThrow();
	}

	private static CivWorldState parseEmpty() {
		return StateCodecs.STATE.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"schemaVersion\":2}")).getOrThrow();
	}

	@Test
	void networkRoundTripsInJson() {
		RailNetwork n = RailNetworkTest.sample();
		assertEquals(n, roundTrip(JsonOps.INSTANCE, n));
	}

	@Test
	void networkRoundTripsInNbt() {
		RailNetwork n = RailNetworkTest.sample();
		assertEquals(n, roundTrip(NbtOps.INSTANCE, n));
	}

	@Test
	void sidingsRoundTripAndAnOldSaveHasNone() {
		RailNetwork n = RailNetworkTest.sample();
		n.sidings.add(new Siding(3, 12, new Pos(1, 2, 3), 2, 14));
		assertEquals(n, roundTrip(JsonOps.INSTANCE, n));
		var json = RailCodecs.NETWORK.encodeStart(JsonOps.INSTANCE, n).getOrThrow().getAsJsonObject();
		json.remove("sidings");
		assertEquals(List.of(), RailCodecs.NETWORK.parse(JsonOps.INSTANCE, json).getOrThrow().sidings);
	}

	@Test
	void aTrainOnItsWayToASidingKeepsItInTheSave() {
		RailScene scene = new RailScene();
		int home = scene.station(0, 0, 1);
		RailEdge line = scene.line(home, scene.station(1000, 0, 1));
		scene.train(home, line).siding = 7;
		assertEquals(7, roundTrip(JsonOps.INSTANCE, scene.network).trains.getFirst().siding);
	}

	@Test
	void aTrainKeepsItsTroopsAndPreviousService() {
		RailScene scene = new RailScene();
		int home = scene.station(0, 0, 1);
		int other = scene.station(1000, 0, 1);
		var train = scene.train(home, scene.line(home, other));
		train.troops = Optional.of(new TrainState.Troops(4, 0, List.of(11), Optional.of(train.service)));
		assertEquals(train.troops, roundTrip(JsonOps.INSTANCE, scene.network).trains.getFirst().troops);
		assertEquals(train.troops, roundTrip(NbtOps.INSTANCE, scene.network).trains.getFirst().troops);
	}

	@Test
	void aTrainOfAnOldSaveGoesBetweenTheEndsOfItsLine() {
		RailScene scene = new RailScene();
		int home = scene.station(0, 0, 1);
		int other = scene.station(1000, 0, 1);
		RailEdge line = scene.line(home, other);
		TrainState train = scene.train(home, line);
		var json = RailCodecs.NETWORK.encodeStart(JsonOps.INSTANCE, scene.network).getOrThrow().getAsJsonObject();
		var saved = json.getAsJsonArray("trains").get(0).getAsJsonObject();
		saved.remove("service");
		saved.addProperty("mainEdge", line.id);
		assertEquals(new Service(List.of(home, other), 1), readService(json));
		saved.addProperty("atNode", line.toNode);
		assertEquals(new Service(List.of(home, other), 0), readService(json));
		assertEquals(home, train.villageId);
	}

	private static Service readService(com.google.gson.JsonObject json) {
		return RailCodecs.NETWORK.parse(JsonOps.INSTANCE, json).getOrThrow().trains.getFirst().service;
	}

	@Test
	void anOldHolderHoldsAllSectionsOfItsLine() {
		RailNetwork n = new RailNetwork();
		RailEdge edge = new RailEdge(n.newId(), EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(600, 64, 0))));
		n.edges.add(edge);
		var json = RailCodecs.NETWORK.encodeStart(JsonOps.INSTANCE, n).getOrThrow().getAsJsonObject();
		json.add("holders", JsonParser.parseString("[{\"edge\":" + edge.id + ",\"train\":9},{\"edge\":77,\"train\":9}]"));
		n.hold(edge, 9);
		assertEquals(3, n.sectionHolder.size());
		assertEquals(n, RailCodecs.NETWORK.parse(JsonOps.INSTANCE, json).getOrThrow());
	}

	@Test
	void abandonedStatusRoundTrips() {
		RailNetwork n = new RailNetwork();
		RailEdge edge = new RailEdge(n.newId(), EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(20, 64, 0))));
		edge.status = EdgeStatus.ABANDONED;
		edge.builtDistance = 20;
		n.edges.add(edge);
		assertEquals(EdgeStatus.ABANDONED, roundTrip(JsonOps.INSTANCE, n).edges.get(0).status);
		assertEquals(EdgeStatus.ABANDONED, roundTrip(NbtOps.INSTANCE, n).edges.get(0).status);
	}

	@Test
	void oldSaveWithoutRailLoadsEmptyNetwork() {
		CivWorldState s = parseEmpty();
		assertTrue(s.rail.nodes.isEmpty());
		assertTrue(s.rail.edges.isEmpty());
		assertEquals(1, s.rail.nextId);
	}

	@Test
	void edgeCostRoundTripsAndDefaultsToZero() {
		RailNetwork n = new RailNetwork();
		RailEdge edge = new RailEdge(n.newId(), EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(20, 64, 0))));
		edge.cost = 720;
		n.edges.add(edge);
		assertEquals(720, roundTrip(JsonOps.INSTANCE, n).edges.get(0).cost);
		assertEquals(720, roundTrip(NbtOps.INSTANCE, n).edges.get(0).cost);
		RailEdge missing = RailCodecs.EDGE.parse(JsonOps.INSTANCE,
			JsonParser.parseString("{\"id\":1,\"kind\":\"main\",\"fromNode\":1,\"toNode\":2}")).getOrThrow();
		assertEquals(0, missing.cost);
		assertEquals(1, missing.tracks);
		assertEquals(1, missing.side);
	}

	@Test
	void theTracksOfALineRoundTrip() {
		RailNetwork n = new RailNetwork();
		RailEdge edge = new RailEdge(n.newId(), EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(20, 64, 0))));
		edge.tracks = 3;
		edge.side = -1;
		edge.fromPlace = 2;
		edge.toPlace = -2;
		edge.places = List.of(-1, 0, 2);
		edge.gaps.addAll(List.of(4.0, 13.0));
		edge.divided = true;
		edge.landOwners.add(2);
		edge.changedBeds.add(4.0);
		n.edges.add(edge);
		RailEdge read = roundTrip(NbtOps.INSTANCE, n).edges.getFirst();
		assertEquals(List.of(-1, 0, 2), read.places);
		assertEquals(edge.gaps, read.gaps);
		assertEquals(edge.divided, read.divided);
		assertEquals(edge.landOwners, read.landOwners);
		assertEquals(edge.changedBeds, read.changedBeds);
		assertEquals(2, read.fromPlace);
		assertEquals(-2, read.toPlace);
		assertEquals(3, read.tracks);
		assertEquals(-1, read.side);
	}

	@Test
	void edgeBridgesRoundTrip() {
		RailNetwork n = new RailNetwork();
		RailEdge edge = new RailEdge(n.newId(), EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(200, 64, 0))));
		edge.bridges = List.of(new BridgeSpan(10, 40, CardinalDir.EAST, 8, BridgeStyle.SIMPLE),
			new BridgeSpan(120, 160, CardinalDir.NORTH, -3, BridgeStyle.CANTILEVER));
		n.edges.add(edge);
		assertEquals(n, roundTrip(JsonOps.INSTANCE, n));
		assertEquals(n, roundTrip(NbtOps.INSTANCE, n));
		assertEquals(edge.bridges, roundTrip(NbtOps.INSTANCE, n).edges.get(0).bridges);
	}

	@Test
	void edgeWithoutBridgesLoads() {
		RailEdge loaded = RailCodecs.EDGE.parse(JsonOps.INSTANCE,
			JsonParser.parseString("{\"id\":1,\"kind\":\"main\",\"fromNode\":1,\"toNode\":2}")).getOrThrow();
		assertTrue(loaded.bridges.isEmpty());
		assertTrue(loaded.quotes.isEmpty());
	}

	@Test
	void theOneQuoteOfAnOldWorldIsForOneTrack() {
		RailEdge loaded = RailCodecs.EDGE.parse(JsonOps.INSTANCE, JsonParser.parseString(
			"{\"id\":1,\"kind\":\"main\",\"fromNode\":1,\"toNode\":2,\"quote\":{\"track\":200,\"earthwork\":30,"
				+ "\"bridges\":40,\"cantilevers\":5,\"quotedAt\":5000}}")).getOrThrow();
		assertEquals(List.of(new LineQuote(1, 200, 30, 40, 5, 5000, Joints.NONE)), loaded.quotes);
	}

	@Test
	void quotedEdgeRoundTrips() {
		RailNetwork n = new RailNetwork();
		RailEdge edge = new RailEdge(n.newId(), EdgeKind.MAIN, 1, 2,
			List.of(CubicBezier3D.line(new Vec3d(0, 64, 0), new Vec3d(200, 64, 0))));
		edge.status = EdgeStatus.QUOTED;
		Joints joints = new Joints(List.of(new Range(40, 160.5)));
		edge.quotes = List.of(new LineQuote(1, 200, 30, 40, 5, 5000, Joints.NONE),
			new LineQuote(1, 400, 60, 63, 9, 5000, joints, 2));
		edge.bridgeTracks = 2;
		edge.ordered = Optional.of(edge.quotes.getLast());
		edge.jointsBefore = new Joints(List.of(new Range(0, 20)));
		edge.setJoints(joints);
		edge.tracks = 3;
		edge.laying = 2;
		edge.sharedFrom = 120.5;
		n.edges.add(edge);
		assertEquals(n, roundTrip(JsonOps.INSTANCE, n));
		assertEquals(n, roundTrip(NbtOps.INSTANCE, n));
	}

	@Test
	void twoDefaultStatesDoNotShareANetwork() {
		CivWorldState a = parseEmpty();
		CivWorldState b = parseEmpty();
		a.rail.newId();
		assertEquals(1, b.rail.nextId);
	}
}
