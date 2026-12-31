package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

public final class RailEdge {
	public static final int NONE = -1;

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
	private RailSpline spline;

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
			&& bridges.equals(e.bridges)
			&& Objects.equals(quote, e.quote);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, kind, fromNode, toNode, ownerVillageId, segments, status, builtDistance, chunkIndex,
			stampedTo, blockedAt, stationVillageId, stationBuildingId, stationLevel, platformTrack, passing, cost, bridges,
			quote);
	}
}
