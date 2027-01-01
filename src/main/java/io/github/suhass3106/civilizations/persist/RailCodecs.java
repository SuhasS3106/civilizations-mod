package io.github.suhass3106.civilizations.persist;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.BridgeStyle;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.FlatCrossing;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.Section;
import io.github.suhass3106.civilizations.sim.rail.Siding;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.Passenger;
import io.github.suhass3106.civilizations.sim.rail.train.RailTraffic;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.sim.rail.train.Visitor;
import io.github.suhass3106.civilizations.sim.rail.train.TrainPhase;
import io.github.suhass3106.civilizations.sim.rail.train.TrainState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

public final class RailCodecs {
	private static final Comparator<Pos> POS_ORDER =
		Comparator.comparingInt(Pos::x).thenComparingInt(Pos::y).thenComparingInt(Pos::z);

	public static final Codec<Vec3d> VEC3D = Codec.DOUBLE.listOf().comapFlatMap(list -> list.size() == 3
		? DataResult.success(new Vec3d(list.get(0), list.get(1), list.get(2)))
		: DataResult.error(() -> "Vector needs 3 numbers"), v -> List.of(v.x(), v.y(), v.z()));

	public static final Codec<CubicBezier3D> CUBIC = VEC3D.listOf().comapFlatMap(list -> list.size() == 4
		? DataResult.success(new CubicBezier3D(list.get(0), list.get(1), list.get(2), list.get(3)))
		: DataResult.error(() -> "Curve needs 4 points"), c -> List.of(c.p0(), c.p1(), c.p2(), c.p3()));

	public static final Codec<ChunkSpan> CHUNK_SPAN = RecordCodecBuilder.create(i -> i.group(
		Codec.LONG.xmap(ChunkKey::unpack, ChunkKey::packed).fieldOf("chunk").forGetter(ChunkSpan::chunk),
		Codec.DOUBLE.fieldOf("sMin").forGetter(ChunkSpan::sMin),
		Codec.DOUBLE.fieldOf("sMax").forGetter(ChunkSpan::sMax)
	).apply(i, ChunkSpan::new));

	public static final Codec<RailNode> NODE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(RailNode::id),
		VEC3D.fieldOf("position").forGetter(RailNode::position),
		StateCodecs.enumCodec(CardinalDir.class).fieldOf("outward").forGetter(RailNode::outward),
		Codec.INT.optionalFieldOf("villageId", RailEdge.NONE).forGetter(RailNode::villageId),
		Codec.INT.optionalFieldOf("stationBuildingId", RailNode.NO_STATION).forGetter(RailNode::stationBuildingId)
	).apply(i, RailNode::new));

	private record Stamp(int entry, double s) {
	}

	private static final Codec<Map<Integer, Double>> STAMPS = RecordCodecBuilder.<Stamp>create(i -> i.group(
		Codec.INT.fieldOf("entry").forGetter(Stamp::entry),
		Codec.DOUBLE.fieldOf("s").forGetter(Stamp::s)
	).apply(i, Stamp::new)).listOf().xmap(
		list -> {
			Map<Integer, Double> map = new TreeMap<>();
			list.forEach(stamp -> map.put(stamp.entry(), stamp.s()));
			return map;
		},
		map -> map.entrySet().stream().map(e -> new Stamp(e.getKey(), e.getValue())).toList());

	public static final Codec<BridgeSpan> BRIDGE_SPAN = RecordCodecBuilder.create(i -> i.group(
		Codec.DOUBLE.fieldOf("from").forGetter(BridgeSpan::sStart),
		Codec.DOUBLE.fieldOf("to").forGetter(BridgeSpan::sEnd),
		StateCodecs.enumCodec(CardinalDir.class).fieldOf("axis").forGetter(BridgeSpan::axis),
		Codec.INT.fieldOf("cross").forGetter(BridgeSpan::crossCoord),
		StateCodecs.enumCodec(BridgeStyle.class).fieldOf("style").forGetter(BridgeSpan::style)
	).apply(i, BridgeSpan::new));

	private static final MapCodec<RailEdge> EDGE_CORE = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(e -> e.id),
		StateCodecs.enumCodec(EdgeKind.class).fieldOf("kind").forGetter(e -> e.kind),
		Codec.INT.fieldOf("fromNode").forGetter(e -> e.fromNode),
		Codec.INT.fieldOf("toNode").forGetter(e -> e.toNode),
		Codec.INT.optionalFieldOf("owner", RailEdge.NONE).forGetter(e -> e.ownerVillageId),
		CUBIC.listOf().optionalFieldOf("segments", List.of()).forGetter(e -> e.segments),
		StateCodecs.enumCodec(EdgeStatus.class).optionalFieldOf("status", EdgeStatus.PLANNING)
			.forGetter(e -> e.status),
		Codec.DOUBLE.optionalFieldOf("built", 0.0).forGetter(e -> e.builtDistance),
		CHUNK_SPAN.listOf().optionalFieldOf("chunks", List.of()).forGetter(e -> e.chunkIndex),
		STAMPS.optionalFieldOf("stamped", Map.of()).forGetter(e -> e.stampedTo),
		StateCodecs.POS.optionalFieldOf("blockedAt").forGetter(e -> Optional.ofNullable(e.blockedAt)),
		Codec.INT.optionalFieldOf("stationVillage", RailEdge.NONE).forGetter(e -> e.stationVillageId),
		Codec.INT.optionalFieldOf("stationBuilding", RailEdge.NONE).forGetter(e -> e.stationBuildingId),
		Codec.INT.optionalFieldOf("stationLevel", RailEdge.NONE).forGetter(e -> e.stationLevel),
		Codec.INT.optionalFieldOf("platformTrack", RailEdge.NONE).forGetter(e -> e.platformTrack),
		Codec.LONG.optionalFieldOf("cost", 0L).forGetter(e -> e.cost)
	).apply(i, (id, kind, from, to, owner, segments, status, built, chunks, stamped, blockedAt, stationVillage,
			stationBuilding, stationLevel, platformTrack, cost) -> {
		RailEdge e = new RailEdge(id, kind, from, to, segments);
		e.ownerVillageId = owner;
		e.status = status;
		e.builtDistance = built;
		e.chunkIndex.addAll(chunks);
		e.stampedTo.putAll(stamped);
		e.blockedAt = blockedAt.orElse(null);
		e.stationVillageId = stationVillage;
		e.stationBuildingId = stationBuilding;
		e.stationLevel = stationLevel;
		e.platformTrack = platformTrack;
		e.cost = cost;
		return e;
	}));

	private static final Codec<Joints> JOINTS = RecordCodecBuilder.<Range>create(i -> i.group(
		Codec.DOUBLE.fieldOf("start").forGetter(Range::start),
		Codec.DOUBLE.fieldOf("end").forGetter(Range::end)
	).apply(i, Range::new)).listOf().xmap(Joints::new, Joints::ranges);

	private static final Codec<LineQuote> QUOTE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.optionalFieldOf("tracks", 1).forGetter(LineQuote::tracks),
		Codec.LONG.fieldOf("track").forGetter(LineQuote::track),
		Codec.LONG.fieldOf("earthwork").forGetter(LineQuote::earthwork),
		Codec.LONG.fieldOf("bridges").forGetter(LineQuote::bridges),
		Codec.LONG.fieldOf("cantilevers").forGetter(LineQuote::cantilevers),
		Codec.LONG.fieldOf("quotedAt").forGetter(LineQuote::quotedAt),
		JOINTS.optionalFieldOf("joints", Joints.NONE).forGetter(LineQuote::joints),
		Codec.INT.optionalFieldOf("bridgeTracks", RailEdge.NARROWEST_BRIDGE).forGetter(LineQuote::bridgeTracks)
	).apply(i, LineQuote::new));

	private static final MapCodec<RailEdge> EDGE_WITH_DAMAGE = RecordCodecBuilder.mapCodec(i -> i.group(
		EDGE_CORE.forGetter(e -> e),
		Codec.DOUBLE.listOf().optionalFieldOf("gaps", List.of()).forGetter(e -> e.gaps),
		Codec.BOOL.optionalFieldOf("divided", false).forGetter(e -> e.divided),
		Codec.INT.listOf().optionalFieldOf("landOwners", List.of()).forGetter(e -> e.landOwners),
		Codec.DOUBLE.listOf().optionalFieldOf("changedBeds", List.of()).forGetter(e -> e.changedBeds),
		Codec.BOOL.optionalFieldOf("closed", false).forGetter(e -> e.closed)
	).apply(i, (edge, gaps, divided, owners, beds, closed) -> {
		edge.gaps.addAll(gaps);
		edge.closed = closed;
		edge.divided = divided;
		edge.landOwners.addAll(owners);
		edge.changedBeds.addAll(beds);
		return edge;
	}));

	public static final Codec<RailEdge> EDGE = RecordCodecBuilder.create(i -> i.group(
		EDGE_WITH_DAMAGE.forGetter(e -> e),
		BRIDGE_SPAN.listOf().optionalFieldOf("bridges", List.of()).forGetter(e -> e.bridges),
		QUOTE.optionalFieldOf("quote").forGetter(e -> Optional.empty()),
		QUOTE.listOf().optionalFieldOf("quotes", List.of()).forGetter(e -> e.quotes),
		Codec.BOOL.optionalFieldOf("passing", false).forGetter(e -> e.passing),
		Codec.INT.optionalFieldOf("tracks", 1).forGetter(e -> e.tracks),
		Codec.INT.optionalFieldOf("laying", 0).forGetter(e -> e.laying),
		Codec.INT.optionalFieldOf("side", 1).forGetter(e -> e.side),
		Codec.INT.optionalFieldOf("fromPlace", Gate.MIDDLE).forGetter(e -> e.fromPlace),
		Codec.INT.optionalFieldOf("toPlace", Gate.MIDDLE).forGetter(e -> e.toPlace),
		Codec.INT.listOf().optionalFieldOf("places", List.of(Gate.MIDDLE)).forGetter(e -> e.places),
		JOINTS.optionalFieldOf("joints", Joints.NONE).forGetter(RailEdge::joints),
		JOINTS.optionalFieldOf("jointsBefore", Joints.NONE).forGetter(e -> e.jointsBefore),
		QUOTE.optionalFieldOf("ordered").forGetter(e -> e.ordered),
		Codec.DOUBLE.optionalFieldOf("sharedFrom", 0.0).forGetter(e -> e.sharedFrom),
		Codec.INT.optionalFieldOf("bridgeTracks", RailEdge.NARROWEST_BRIDGE).forGetter(e -> e.bridgeTracks)
	).apply(i, (e, bridges, oldQuote, quotes, passing, tracks, laying, side, fromPlace, toPlace, places, joints,
			jointsBefore, ordered, sharedFrom, bridgeTracks) -> {
		e.bridgeTracks = bridgeTracks;
		e.sharedFrom = sharedFrom;
		e.setJoints(joints);
		e.jointsBefore = jointsBefore;
		e.ordered = ordered;
		e.places = List.copyOf(places);
		e.fromPlace = fromPlace;
		e.toPlace = toPlace;
		e.tracks = tracks;
		e.laying = laying;
		e.side = side;
		e.passing = passing;
		e.bridges = List.copyOf(bridges);
		e.quotes = Stream.concat(oldQuote.stream(), quotes.stream()).toList();
		return e;
	}));

	private record Reservation(int node, List<Pos> cells) {
	}

	private static final Codec<Map<Integer, Set<Pos>>> RESERVATIONS = RecordCodecBuilder.<Reservation>create(i -> i.group(
		Codec.INT.fieldOf("node").forGetter(Reservation::node),
		StateCodecs.POS.listOf().fieldOf("cells").forGetter(Reservation::cells)
	).apply(i, Reservation::new)).listOf().xmap(
		list -> {
			Map<Integer, Set<Pos>> map = new TreeMap<>();
			list.forEach(r -> map.put(r.node(), Set.copyOf(r.cells())));
			return map;
		},
		map -> map.entrySet().stream()
			.map(e -> new Reservation(e.getKey(), e.getValue().stream().sorted(POS_ORDER).toList()))
			.toList());

	public static final Codec<DirectedEdge> DIRECTED = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("edge").forGetter(DirectedEdge::edgeId),
		Codec.BOOL.optionalFieldOf("reversed", false).forGetter(DirectedEdge::reversed),
		Codec.INT.optionalFieldOf("lane", RailEdge.FIRST_TRACK).forGetter(DirectedEdge::lane)
	).apply(i, DirectedEdge::new));

	public static final Codec<Passenger> PASSENGER = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("origin").forGetter(Passenger::originVillageId),
		StateCodecs.CITIZEN.fieldOf("citizen").forGetter(Passenger::citizen),
		Codec.BOOL.optionalFieldOf("visitor", false).forGetter(Passenger::visitor)
	).apply(i, Passenger::new));

	private static final Codec<Visitor> VISITOR = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("host").forGetter(Visitor::hostVillageId),
		PASSENGER.fieldOf("passenger").forGetter(Visitor::passenger)
	).apply(i, Visitor::new));

	private static final Codec<Map<String, Long>> AMOUNTS = Codec.unboundedMap(Codec.STRING, Codec.LONG)
		.xmap(TreeMap::new, map -> map);

	private static final Codec<Service> SERVICE = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.listOf().fieldOf("stops").forGetter(Service::stops),
		Codec.INT.optionalFieldOf("next", 0).forGetter(Service::next)
	).apply(i, Service::new));

	private static final MapCodec<TrainState> TRAIN_CORE = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(t -> t.id),
		Codec.INT.fieldOf("village").forGetter(t -> t.villageId),
		SERVICE.optionalFieldOf("service", Service.NONE).forGetter(t -> t.service),
		Codec.INT.fieldOf("atNode").forGetter(t -> t.atNode),
		DIRECTED.listOf().optionalFieldOf("route", List.of()).forGetter(t -> t.route),
		Codec.DOUBLE.optionalFieldOf("distance", 0.0).forGetter(t -> t.distance),
		Codec.DOUBLE.optionalFieldOf("velocity", 0.0).forGetter(t -> t.velocity),
		StateCodecs.enumCodec(TrainPhase.class).optionalFieldOf("phase", TrainPhase.DOCKED).forGetter(t -> t.phase),
		Codec.INT.optionalFieldOf("phaseTicks", 0).forGetter(t -> t.phaseTicks),
		StateCodecs.enumCodec(CarKind.class).listOf().fieldOf("cars").forGetter(t -> t.cars),
		AMOUNTS.optionalFieldOf("cargo", Map.of()).forGetter(t -> t.cargo),
		Codec.LONG.optionalFieldOf("food", 0L).forGetter(t -> t.food),
		PASSENGER.listOf().optionalFieldOf("passengers", List.of()).forGetter(t -> t.passengers),
		AMOUNTS.optionalFieldOf("orders", Map.of()).forGetter(t -> t.orders),
		Codec.DOUBLE.optionalFieldOf("maxDistance").forGetter(t -> Double.isFinite(t.maxDistance)
			? Optional.of(t.maxDistance) : Optional.empty()),
		Codec.INT.optionalFieldOf("platform", TrainState.NONE).forGetter(t -> t.platformEdgeId)
	).apply(i, (id, village, service, atNode, route, distance, velocity, phase, phaseTicks, cars, cargo, food,
			passengers, orders, maxDistance, platform) -> {
		TrainState t = new TrainState(id, village, service, atNode, cars);
		t.route = new ArrayList<>(route);
		t.distance = distance;
		t.velocity = velocity;
		t.phase = phase;
		t.phaseTicks = phaseTicks;
		t.cargo.putAll(cargo);
		t.food = food;
		t.passengers.addAll(passengers);
		t.orders.putAll(orders);
		t.maxDistance = maxDistance.orElse(Double.POSITIVE_INFINITY);
		t.platformEdgeId = platform;
		return t;
	}));

	private static final Codec<TrainState.Troops> TROOPS = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("army").forGetter(TrainState.Troops::armyId),
		Codec.INT.fieldOf("soldiers").forGetter(TrainState.Troops::soldiers),
		Codec.INT.listOf().fieldOf("vehicles").forGetter(TrainState.Troops::vehicles),
		SERVICE.optionalFieldOf("previous").forGetter(TrainState.Troops::previous)
	).apply(i, TrainState.Troops::new));

	public static final Codec<TrainState> TRAIN = RecordCodecBuilder.create(i -> i.group(
		TRAIN_CORE.forGetter(t -> t),
		Codec.INT.optionalFieldOf("turn", 0).forGetter(t -> t.turn),
		Codec.INT.optionalFieldOf("exitPlace", Gate.MIDDLE).forGetter(t -> t.exitPlace),
		Codec.INT.optionalFieldOf("siding", TrainState.NONE).forGetter(t -> t.siding),
		Codec.LONG.optionalFieldOf("serviceTicks", 0L).forGetter(t -> t.serviceTicks),
		Codec.LONG.optionalFieldOf("waitingTicks", 0L).forGetter(t -> t.waitingTicks),
		Codec.INT.optionalFieldOf("goodsAt", TrainState.NONE).forGetter(t -> t.goodsAt),
		Codec.LONG.optionalFieldOf("goodsSince", 0L).forGetter(t -> t.goodsSince),
		TROOPS.optionalFieldOf("troops").forGetter(t -> t.troops),
		Codec.LONG.optionalFieldOf("homeBy", TrainState.NOT_EXPELLED).forGetter(t -> t.homeBy)
	).apply(i, (t, turn, exitPlace, siding, serviceTicks, waitingTicks, goodsAt, goodsSince, troops, homeBy) -> {
		t.serviceTicks = serviceTicks;
		t.waitingTicks = waitingTicks;
		t.goodsAt = goodsAt;
		t.goodsSince = goodsSince;
		t.homeBy = homeBy;
		t.siding = siding;
		t.troops = troops;
		t.exitPlace = exitPlace;
		t.turn = turn;
		return t;
	}));

	private record SavedTrain(TrainState train, Optional<Integer> oldLine) {
		private TrainState in(RailNetwork network) {
			oldLine.flatMap(network::edge).filter(line -> train.service.equals(Service.NONE)).ifPresent(line -> {
				Service service = RailTraffic.service(network, line);
				train.service = network.villageOf(train.atNode) == service.nextStop() ? service.advance() : service;
			});
			return train;
		}
	}

	private static final Codec<SavedTrain> SAVED_TRAIN =
		Codec.pair(TRAIN, Codec.INT.optionalFieldOf("mainEdge").codec())
			.xmap(saved -> new SavedTrain(saved.getFirst(), saved.getSecond()), saved -> Pair.of(saved.train, saved.oldLine));

	private record Hold(int edge, int lane, Optional<Integer> section, int train) {
		private static List<Hold> of(RailNetwork network) {
			return network.sectionHolder.entrySet().stream()
				.map(held -> new Hold(held.getKey().edgeId(), held.getKey().lane(), Optional.of(held.getKey().index()),
					held.getValue()))
				.toList();
		}

		private void addTo(RailNetwork network) {
			section.ifPresentOrElse(index -> network.sectionHolder.put(new Section(edge, lane, index), train),
				() -> network.edge(edge).ifPresent(line -> network.hold(line, train)));
		}
	}

	private static final Codec<List<Hold>> HOLDERS = RecordCodecBuilder.<Hold>create(i -> i.group(
		Codec.INT.fieldOf("edge").forGetter(Hold::edge),
		Codec.INT.optionalFieldOf("lane", RailEdge.FIRST_TRACK).forGetter(Hold::lane),
		Codec.INT.optionalFieldOf("section").forGetter(Hold::section),
		Codec.INT.fieldOf("train").forGetter(Hold::train)
	).apply(i, Hold::new)).listOf();

	private static final Codec<Map.Entry<Integer, Range>> LANE_AT_A_CROSSING = RecordCodecBuilder.create(i ->
		i.group(
			Codec.INT.fieldOf("lane").forGetter(Map.Entry::getKey),
			Codec.DOUBLE.fieldOf("start").forGetter(lane -> lane.getValue().start()),
			Codec.DOUBLE.fieldOf("end").forGetter(lane -> lane.getValue().end())
		).apply(i, (lane, start, end) -> Map.entry(lane, new Range(start, end))));

	private static final Codec<FlatCrossing.Arm> ARM = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("edge").forGetter(FlatCrossing.Arm::edgeId),
		LANE_AT_A_CROSSING.listOf().fieldOf("lanes").forGetter(arm -> List.copyOf(arm.lanes().entrySet()))
	).apply(i, (edge, lanes) -> new FlatCrossing.Arm(edge, new TreeMap<>(Map.ofEntries(lanes.toArray(Map.Entry[]::new))))));

	private static final Codec<FlatCrossing> CROSSING = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("id").forGetter(FlatCrossing::id),
		ARM.fieldOf("one").forGetter(FlatCrossing::one),
		ARM.fieldOf("other").forGetter(FlatCrossing::other)
	).apply(i, FlatCrossing::new));

	private static final Codec<Siding> SIDING = RecordCodecBuilder.create(i -> i.group(
		Codec.INT.fieldOf("edge").forGetter(Siding::edgeId),
		Codec.INT.fieldOf("camp").forGetter(Siding::campId),
		StateCodecs.POS.fieldOf("platformAt").forGetter(Siding::platform),
		Codec.INT.fieldOf("rotation").forGetter(Siding::rotation),
		Codec.INT.optionalFieldOf("platform", Siding.NO_PLATFORM).forGetter(Siding::platformId)
	).apply(i, Siding::new));

	public static final Codec<RailNetwork> NETWORK = RecordCodecBuilder.create(i -> i.group(
		NODE.listOf().optionalFieldOf("nodes", List.of()).forGetter(n -> n.nodes),
		EDGE.listOf().optionalFieldOf("edges", List.of()).forGetter(n -> n.edges),
		RESERVATIONS.optionalFieldOf("reserved", Map.of()).forGetter(n -> n.reservedByNode),
		EDGE.listOf().optionalFieldOf("retiredThroats", List.of()).forGetter(n -> n.retiredThroats),
		SAVED_TRAIN.listOf().optionalFieldOf("trains", List.of())
			.forGetter(n -> n.trains.stream().map(train -> new SavedTrain(train, Optional.empty())).toList()),
		HOLDERS.optionalFieldOf("holders", List.of()).forGetter(Hold::of),
		CROSSING.listOf().optionalFieldOf("crossings", List.of()).forGetter(n -> n.crossings),
		SIDING.listOf().optionalFieldOf("sidings", List.of()).forGetter(n -> n.sidings),
		Codec.INT.optionalFieldOf("nextId", 1).forGetter(n -> n.nextId),
		Codec.INT.listOf().optionalFieldOf("surveys", List.of()).forGetter(n -> n.surveys),
		RailDealCodecs.DEAL.listOf().optionalFieldOf("deals", List.of()).forGetter(n -> n.deals),
		VISITOR.listOf().optionalFieldOf("visitors", List.of()).forGetter(n -> n.visitors)
	).apply(i, (nodes, edges, reserved, retired, trains, holders, crossings, sidings, nextId, surveys, deals, visitors) -> {
		RailNetwork n = new RailNetwork();
		n.surveys.addAll(surveys);
		n.deals.addAll(deals);
		n.visitors.addAll(visitors);
		n.nodes.addAll(nodes);
		n.edges.addAll(edges);
		n.reservedByNode.putAll(reserved);
		n.retiredThroats.addAll(retired);
		trains.forEach(train -> n.trains.add(train.in(n)));
		holders.forEach(hold -> hold.addTo(n));
		n.crossings.addAll(crossings);
		n.sidings.addAll(sidings);
		n.nextId = nextId;
		return n;
	}));

	private RailCodecs() {
	}
}
