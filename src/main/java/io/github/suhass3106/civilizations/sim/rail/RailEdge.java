package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public final class RailEdge {
	public static final int NONE = -1;
	public static final int FIRST_TRACK = 0;
	public static final double TRACK_GAP = 4;
	public static final double HALF_BED = 2.5;

	public final int id;
	public final EdgeKind kind;
	public final int fromNode;
	public final int toNode;
	public int ownerVillageId = NONE;
	public List<CubicBezier3D> segments;
	public EdgeStatus status = EdgeStatus.PLANNING;
	public double builtDistance;
	public final List<ChunkSpan> chunkIndex = new ArrayList<>();
	public final Map<Integer, Double> stampedTo = new TreeMap<>();
	public Pos blockedAt;
	public int stationVillageId = NONE;
	public int stationBuildingId = NONE;
	public int stationLevel = NONE;
	public int platformTrack = NONE;
	public boolean passing;
	public long cost;
	public List<BridgeSpan> bridges = List.of();
	public LineQuote quote;
	public int tracks = 1;
	public int side = 1;
	public int fromPlace = Gate.MIDDLE;
	public int toPlace = Gate.MIDDLE;
	private RailSpline spline;
	private final Map<Integer, RailSpline> lanes = new TreeMap<>();

	public RailEdge(int id, EdgeKind kind, int fromNode, int toNode, List<CubicBezier3D> segments) {
		this.id = id;
		this.kind = kind;
		this.fromNode = fromNode;
		this.toNode = toNode;
		this.segments = List.copyOf(segments);
	}

	public void setSegments(List<CubicBezier3D> newSegments) {
		segments = List.copyOf(newSegments);
		spline = null;
		lanes.clear();
	}

	public RailSpline spline(int lane) {
		if (lane == FIRST_TRACK) {
			return spline();
		}
		return kind == EdgeKind.THROAT ? lanes.computeIfAbsent(lane, this::throatFrom)
			: lanes.computeIfAbsent(lane * side, across -> spline().beside(across * TRACK_GAP));
	}

	private RailSpline throatFrom(int place) {
		Vec3d across = spline().right(0).scale(-place * TRACK_GAP);
		CubicBezier3D way = segments.getFirst();
		List<CubicBezier3D> moved = new ArrayList<>(segments);
		moved.set(0, new CubicBezier3D(way.p0().add(across), way.p1().add(across), way.p2(), way.p3()));
		return new RailSpline(moved);
	}

	public Bed bed() {
		double others = (tracks - 1) * TRACK_GAP;
		return side > 0 ? new Bed(-HALF_BED, HALF_BED + others) : new Bed(-HALF_BED - others, HALF_BED);
	}

	public record Bed(double left, double right) {
	}

	public RailSpline spline() {
		if (spline == null) {
			spline = new RailSpline(segments);
		}
		return spline;
	}

	public double length() {
		return spline().length();
	}

	public RailEdge copy() {
		RailEdge e = new RailEdge(id, kind, fromNode, toNode, segments);
		e.ownerVillageId = ownerVillageId;
		e.status = status;
		e.builtDistance = builtDistance;
		e.chunkIndex.addAll(chunkIndex);
		e.stampedTo.putAll(stampedTo);
		e.blockedAt = blockedAt;
		e.stationVillageId = stationVillageId;
		e.stationBuildingId = stationBuildingId;
		e.stationLevel = stationLevel;
		e.platformTrack = platformTrack;
		e.passing = passing;
		e.cost = cost;
		e.bridges = bridges;
		e.quote = quote;
		e.tracks = tracks;
		e.side = side;
		e.fromPlace = fromPlace;
		e.toPlace = toPlace;
		e.spline = spline;
		return e;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof RailEdge e
			&& id == e.id
			&& kind == e.kind
			&& fromNode == e.fromNode
			&& toNode == e.toNode
			&& ownerVillageId == e.ownerVillageId
			&& segments.equals(e.segments)
			&& status == e.status
			&& Double.compare(builtDistance, e.builtDistance) == 0
			&& chunkIndex.equals(e.chunkIndex)
			&& stampedTo.equals(e.stampedTo)
			&& Objects.equals(blockedAt, e.blockedAt)
			&& stationVillageId == e.stationVillageId
			&& stationBuildingId == e.stationBuildingId
			&& stationLevel == e.stationLevel
			&& platformTrack == e.platformTrack
			&& passing == e.passing
			&& cost == e.cost
			&& tracks == e.tracks
			&& side == e.side
			&& fromPlace == e.fromPlace
			&& toPlace == e.toPlace
			&& bridges.equals(e.bridges)
			&& Objects.equals(quote, e.quote);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, kind, fromNode, toNode, ownerVillageId, segments, status, builtDistance, chunkIndex,
			stampedTo, blockedAt, stationVillageId, stationBuildingId, stationLevel, platformTrack, passing, cost, bridges,
			quote, tracks, side, fromPlace, toPlace);
	}
}
