package io.github.suhass3106.civilizations.sim.rail;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.IntStream;

public final class RailEdge {
	public static final int NONE = -1;
	public static final int FIRST_TRACK = 0;
	public static final int NARROWEST_BRIDGE = 1;
	public static final double TRACK_GAP = 4;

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
	public final List<Double> gaps = new ArrayList<>();
	public final List<Double> changedBeds = new ArrayList<>();
	public boolean divided;
	public boolean closed;
	public final List<Integer> landOwners = new ArrayList<>();
	public int stationVillageId = NONE;
	public int stationBuildingId = NONE;
	public int stationLevel = NONE;
	public int platformTrack = NONE;
	public boolean passing;
	public long cost;
	public List<BridgeSpan> bridges = List.of();
	public List<LineQuote> quotes = List.of();
	public int tracks = 1;
	public int laying;
	public int bridgeTracks = NARROWEST_BRIDGE;
	public int side = 1;
	public int fromPlace = Gate.MIDDLE;
	public int toPlace = Gate.MIDDLE;
	public List<Integer> places = List.of(Gate.MIDDLE);
	public Joints jointsBefore = Joints.NONE;
	public Optional<LineQuote> ordered = Optional.empty();
	public double sharedFrom;
	private Joints joints = Joints.NONE;
	private final Map<Integer, RailSpline> splines = new TreeMap<>();
	private final Map<Integer, List<Range>> jointsOnLanes = new TreeMap<>();

	public RailEdge(int id, EdgeKind kind, int fromNode, int toNode, List<CubicBezier3D> segments) {
		this.id = id;
		this.kind = kind;
		this.fromNode = fromNode;
		this.toNode = toNode;
		this.segments = List.copyOf(segments);
	}

	public void setSegments(List<CubicBezier3D> newSegments) {
		segments = List.copyOf(newSegments);
		splines.clear();
		jointsOnLanes.clear();
	}

	public Joints joints() {
		return joints;
	}

	public void setJoints(Joints newJoints) {
		joints = newJoints;
		splines.clear();
		jointsOnLanes.clear();
	}

	public List<Range> jointsOn(int lane) {
		return joints.isEmpty() ? List.of() : jointsOnLanes.computeIfAbsent(lane, key -> joints.ranges().stream()
			.map(joint -> new Range(distanceOn(lane, joint.start()), distanceOn(lane, joint.end()))).toList());
	}

	public double distanceOn(int lane, double s) {
		if (lane == FIRST_TRACK) {
			return s;
		}
		return spline(lane).distanceNear(spline().sampleAt(s).add(spline().right(s).scale(across(lane, s))));
	}

	public double across(int lane, double s) {
		return lane * side * TRACK_GAP * (joints.isEmpty() ? 1 : joints.apart(s, length(), lanes().size()));
	}

	public RailSpline spline() {
		return splines.computeIfAbsent(FIRST_TRACK, centre -> new RailSpline(segments));
	}

	public RailSpline spline(int lane) {
		RailSpline centre = spline();
		return kind == EdgeKind.THROAT ? splines.computeIfAbsent(lane, place -> throatFrom(centre, place))
			: splines.computeIfAbsent(lane * side, across -> joints.track(centre, across * TRACK_GAP, lanes().size()));
	}

	public List<Integer> lanes() {
		return kind == EdgeKind.THROAT ? places : IntStream.range(FIRST_TRACK, joints.lanes(tracks)).boxed().toList();
	}

	public List<Integer> openLanes() {
		return lanes().stream().filter(lane -> !isBeingLaid(lane)).toList();
	}

	public boolean isBeingLaid(int lane) {
		return laying > 0 && lane >= tracks - laying;
	}

	public double builtShare(int lane) {
		return laying > 0 && !isBeingLaid(lane) ? 1 : Math.min(1, builtDistance / length());
	}

	public boolean open() {
		return isSound() && !closed;
	}

	public boolean isSound() {
		return status == EdgeStatus.ACTIVE && !divided && gaps.isEmpty();
	}

	public boolean isUnderWork() {
		return status == EdgeStatus.BUILDING || status == EdgeStatus.ACTIVE && laying > 0 && blockedAt == null;
	}

	public boolean waitsForAClearPlace() {
		return status == EdgeStatus.BLOCKED || status == EdgeStatus.ACTIVE && blockedAt != null;
	}

	public Optional<LineQuote> quote(int wantedTracks, BridgeOffer bridge, long now) {
		return quotes.stream().filter(offer -> offer.tracks() == wantedTracks && offer.bridge() == bridge
			&& !isOver(offer, now)).findFirst();
	}

	public boolean hasExpiredQuotes(long now) {
		return quotes.stream().anyMatch(offer -> isOver(offer, now));
	}

	private boolean isOver(LineQuote offer, long now) {
		return !isASiding() && now >= offer.expiresAt();
	}

	public boolean isASiding() {
		return toPlace == Gate.NO_GATE;
	}

	public List<Integer> lanesToKeepRight(boolean reversed) {
		Comparator<Integer> fromTheRight = Comparator.comparingInt(lane -> (reversed ? 1 : -1) * side * lane);
		List<Integer> open = openLanes();
		return open.stream().sorted(fromTheRight).limit((open.size() + 1) / 2).toList();
	}

	public List<RailSpline> curves() {
		return lanes().stream().map(this::spline).toList();
	}

	public double reach() {
		double ofTheTracks = lanes().stream().mapToDouble(lane -> Math.abs(lane) * TRACK_GAP).max().orElse(0);
		return Math.max(ofTheTracks, (bridgeTracks - 1) * TRACK_GAP);
	}

	public List<Double> bridgeAcross(double s) {
		return bridges.stream().noneMatch(span -> span.contains(s)) ? List.of()
			: IntStream.range(FIRST_TRACK, bridgeTracks).mapToObj(track -> track * side * TRACK_GAP).toList();
	}

	private RailSpline throatFrom(RailSpline centre, int place) {
		Vec3d across = centre.right(0).scale(-place * TRACK_GAP);
		CubicBezier3D way = segments.getFirst();
		List<CubicBezier3D> moved = new ArrayList<>(segments);
		moved.set(0, new CubicBezier3D(way.p0().add(across), way.p1().add(across), way.p2(), way.p3()));
		return new RailSpline(moved);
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
		e.gaps.addAll(gaps);
		e.divided = divided;
		e.closed = closed;
		e.landOwners.addAll(landOwners);
		e.changedBeds.addAll(changedBeds);
		e.stationVillageId = stationVillageId;
		e.stationBuildingId = stationBuildingId;
		e.stationLevel = stationLevel;
		e.platformTrack = platformTrack;
		e.passing = passing;
		e.cost = cost;
		e.bridges = bridges;
		e.quotes = quotes;
		e.tracks = tracks;
		e.laying = laying;
		e.bridgeTracks = bridgeTracks;
		e.side = side;
		e.fromPlace = fromPlace;
		e.toPlace = toPlace;
		e.places = places;
		e.joints = joints;
		e.jointsBefore = jointsBefore;
		e.ordered = ordered;
		e.sharedFrom = sharedFrom;
		e.splines.putAll(splines);
		e.jointsOnLanes.putAll(jointsOnLanes);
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
			&& gaps.equals(e.gaps)
			&& divided == e.divided
			&& closed == e.closed
			&& landOwners.equals(e.landOwners)
			&& changedBeds.equals(e.changedBeds)
			&& stationVillageId == e.stationVillageId
			&& stationBuildingId == e.stationBuildingId
			&& stationLevel == e.stationLevel
			&& platformTrack == e.platformTrack
			&& passing == e.passing
			&& cost == e.cost
			&& tracks == e.tracks
			&& laying == e.laying
			&& bridgeTracks == e.bridgeTracks
			&& side == e.side
			&& fromPlace == e.fromPlace
			&& toPlace == e.toPlace
			&& places.equals(e.places)
			&& joints.equals(e.joints)
			&& jointsBefore.equals(e.jointsBefore)
			&& ordered.equals(e.ordered)
			&& Double.compare(sharedFrom, e.sharedFrom) == 0
			&& bridges.equals(e.bridges)
			&& quotes.equals(e.quotes);
	}

	@Override
	public int hashCode() {
		return Objects.hash(id, kind, fromNode, toNode, ownerVillageId, segments, status, builtDistance, chunkIndex,
			stampedTo, blockedAt, gaps, stationVillageId, stationBuildingId, stationLevel, platformTrack, passing, cost, bridges,
			quotes, tracks, laying, bridgeTracks, side, fromPlace, toPlace, places, joints, jointsBefore, divided,
			ordered, sharedFrom, landOwners, changedBeds, closed);
	}

	public boolean isABranch() {
		return sharedFrom > 0;
	}

	public double lengthToBuild() {
		return isABranch() ? sharedFrom : length();
	}
}
