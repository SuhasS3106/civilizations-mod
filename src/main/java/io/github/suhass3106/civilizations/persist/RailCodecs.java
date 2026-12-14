package io.github.suhass3106.civilizations.persist;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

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

	public static final Codec<RailEdge> EDGE = RecordCodecBuilder.create(i -> i.group(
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
		Codec.INT.optionalFieldOf("platformTrack", RailEdge.NONE).forGetter(e -> e.platformTrack)
	).apply(i, (id, kind, from, to, owner, segments, status, built, chunks, stamped, blockedAt, stationVillage,
			stationBuilding, stationLevel, platformTrack) -> {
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

	public static final Codec<RailNetwork> NETWORK = RecordCodecBuilder.create(i -> i.group(
		NODE.listOf().optionalFieldOf("nodes", List.of()).forGetter(n -> n.nodes),
		EDGE.listOf().optionalFieldOf("edges", List.of()).forGetter(n -> n.edges),
		RESERVATIONS.optionalFieldOf("reserved", Map.of()).forGetter(n -> n.reservedByNode),
		EDGE.listOf().optionalFieldOf("retiredThroats", List.of()).forGetter(n -> n.retiredThroats),
		Codec.INT.optionalFieldOf("nextId", 1).forGetter(n -> n.nextId)
	).apply(i, (nodes, edges, reserved, retired, nextId) -> {
		RailNetwork n = new RailNetwork();
		n.nodes.addAll(nodes);
		n.edges.addAll(edges);
		n.reservedByNode.putAll(reserved);
		n.retiredThroats.addAll(retired);
		n.nextId = nextId;
		return n;
	}));

	private RailCodecs() {
	}
}
