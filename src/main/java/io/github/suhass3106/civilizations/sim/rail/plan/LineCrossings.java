package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.ChunkSpan;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.FlatCrossing;
import io.github.suhass3106.civilizations.sim.rail.FlatCrossing.Arm;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Range;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import io.github.suhass3106.civilizations.sim.rail.build.RailVoxelizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.DoubleFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class LineCrossings {
	public static final LineCrossings NONE = new LineCrossings();
	public static final int HEIGHT_BETWEEN = RailVoxelizer.CLEARANCE + 3;
	static final double TOUCH = 3.9;
	private static final double LEAST_ANGLE = Math.sin(Math.PI / 4);
	private static final double SAMPLE_STEP = 4;
	private static final double SAME_HEIGHT = 0.25;
	private static final double HEIGHT_SLACK = 0.5;
	private static final double JOIN_GAP = 2;
	private static final double SAME_CROSSING = 64;
	private static final double ROOM_AT_A_CROSSING = 2;

	private final Map<Long, List<Sample>> samples = new HashMap<>();

	private record Sample(int edgeId, int lane, double s, Vec3d at, Vec3d way, boolean isOnABridge) {
	}

	record Contact(int edgeId, int lane, double s, Vec3d at, Vec3d way, boolean isOnABridge) {
	}

	record Way(double length, DoubleFunction<Vec3d> at, DoubleFunction<Vec3d> right) {
		static Way of(TrackPlan plan) {
			return new Way(plan.length(), s -> plan.pieceAt(s).at(s),
				s -> TrackPlan.direction(plan.pieceAt(s).headingAt(s)).cross(Vec3d.UP));
		}

		static Way of(RailSpline spline) {
			return new Way(spline.length(), spline::sampleAt, spline::right);
		}

		private Vec3d beside(double s, double across) {
			return at.apply(s).add(right.apply(s).scale(across));
		}
	}

	record Meeting(int edgeId, double startS, double endS, double lowestY, double highestY, boolean mayBeFlat) {
		private Meeting with(double s, Contact contact, boolean isGood) {
			return new Meeting(edgeId, startS, s, Math.min(lowestY, contact.at.y()), Math.max(highestY, contact.at.y()),
				mayBeFlat && isGood);
		}

		boolean isLevel() {
			return highestY - lowestY <= SAME_HEIGHT;
		}
	}

	private LineCrossings() {
	}

	public static LineCrossings of(RailNetwork network, int without) {
		return without(network, Set.of(without));
	}

	static LineCrossings without(RailNetwork network, Set<Integer> lines) {
		return of(network.edges.stream().filter(edge -> !lines.contains(edge.id) && isInTheWay(edge)));
	}

	static LineCrossings only(RailEdge line) {
		return of(Stream.of(line));
	}

	private static LineCrossings of(Stream<RailEdge> edges) {
		LineCrossings lines = new LineCrossings();
		edges.forEach(edge -> {
			edge.lanes().forEach(lane -> lines.add(edge, lane, edge.spline(lane), 0, edge.length()));
			tracksOnOffer(edge).forEach(lane -> lines.add(edge, lane,
				edge.spline().beside(lane * edge.side * RailEdge.TRACK_GAP), 0, edge.length()));
		});
		return lines;
	}

	private static boolean isInTheWay(RailEdge edge) {
		return edge.kind == EdgeKind.MAIN && !edge.segments.isEmpty() && edge.status != EdgeStatus.FAILED;
	}

	public static LineCrossings toKeep(RailNetwork network, RailEdge underWork, ChunkKey chunk) {
		List<FlatCrossing> crossings = network.crossingsOn(underWork.id);
		LineCrossings lines = new LineCrossings();
		network.edges.stream().filter(edge -> edge.id != underWork.id && isInTheWay(edge)
			&& edge.status != EdgeStatus.QUOTED && (edge.id < underWork.id || edge.status == EdgeStatus.ACTIVE
				|| crossings.stream().noneMatch(crossing -> crossing.isOn(edge.id)))).forEach(edge -> {
			for (ChunkSpan span : edge.chunkIndex) {
				if (Math.abs(span.chunk().x() - chunk.x()) <= 1 && Math.abs(span.chunk().z() - chunk.z()) <= 1) {
					edge.lanes().forEach(lane -> lines.add(edge, lane, edge.spline(lane),
						span.sMin() - SAMPLE_STEP, Math.min(span.sMax() + SAMPLE_STEP, edge.lengthToBuild())));
				}
			}
		});
		return lines;
	}

	private static List<Integer> tracksOnOffer(RailEdge edge) {
		int offered = Stream.concat(edge.quotes.stream(), edge.ordered.stream())
			.mapToInt(quote -> quote.joints().lanes(quote.tracks())).max().orElse(0);
		return IntStream.range(edge.tracks, offered).boxed().toList();
	}

	private void add(RailEdge edge, int lane, RailSpline spline, double from, double to) {
		double share = spline.length() / edge.length();
		for (double s = Math.max(0, from); s < Math.min(edge.length(), to) + SAMPLE_STEP; s += SAMPLE_STEP) {
			double along = Math.min(s * share, spline.length());
			Vec3d at = spline.sampleAt(along);
			double onTheLine = s;
			boolean isOnABridge = edge.bridges.stream().anyMatch(span -> span.contains(onTheLine));
			samples.computeIfAbsent(chunkOf(at.x(), at.z()), key -> new ArrayList<>())
				.add(new Sample(edge.id, lane, along, at, spline.tangentAt(along), isOnABridge));
		}
	}

	private static long chunkOf(double x, double z) {
		return ChunkKey.ofBlock((int) Math.floor(x), (int) Math.floor(z)).packed();
	}

	boolean areIn(ChunkKey chunk) {
		return samples.containsKey(chunk.packed());
	}

	boolean areNear(Vec3d place) {
		return !contacts(place, 2 * TOUCH).isEmpty();
	}

	private List<Contact> contacts(Vec3d place, double reach) {
		if (samples.isEmpty()) {
			return List.of();
		}
		double around = reach + SAMPLE_STEP;
		Set<Long> chunks = new HashSet<>();
		for (double dx : new double[] {-around, around}) {
			for (double dz : new double[] {-around, around}) {
				chunks.add(chunkOf(place.x() + dx, place.z() + dz));
			}
		}
		List<Contact> contacts = new ArrayList<>();
		for (long chunk : chunks) {
			for (Sample sample : samples.getOrDefault(chunk, List.of())) {
				Vec3d apart = place.subtract(sample.at).flat();
				double along = apart.dot(sample.way) / sample.way.horizontalLength();
				double across = Math.abs(apart.dot(sample.way.flat().normalize().cross(Vec3d.UP)));
				if (Math.abs(along) <= SAMPLE_STEP / 2 && across < reach) {
					contacts.add(new Contact(sample.edgeId, sample.lane, sample.s + along,
						sample.at.add(sample.way.scale(along)), sample.way.flat().normalize(), sample.isOnABridge));
				}
			}
		}
		return contacts;
	}

	List<Meeting> meetings(Way way, List<Double> tracks, TerrainProbe probe) {
		List<Meeting> done = new ArrayList<>();
		Map<Integer, Meeting> open = new TreeMap<>();
		for (double s = 0; s <= way.length && !samples.isEmpty(); s++) {
			for (double across : tracks) {
				Vec3d right = way.right.apply(s);
				for (Contact contact : contacts(way.beside(s, across), TOUCH)) {
					Meeting before = open.get(contact.edgeId);
					if (before != null && s - before.endS > JOIN_GAP) {
						done.add(open.remove(contact.edgeId));
						before = null;
					}
					Meeting now = before != null ? before
						: new Meeting(contact.edgeId, s, s, contact.at.y(), contact.at.y(), true);
					open.put(contact.edgeId, now.with(s, contact, isSteepEnough(contact, right) && isOnTheGround(contact, probe)));
				}
			}
		}
		done.addAll(open.values());
		return done.stream().sorted((one, other) -> Double.compare(one.startS, other.startS)).toList();
	}

	private static boolean isSteepEnough(Contact contact, Vec3d right) {
		return Math.abs(contact.way.dot(right)) >= LEAST_ANGLE;
	}

	private static boolean isOnTheGround(Contact contact, TerrainProbe probe) {
		int ground = probe.groundY((int) Math.floor(contact.at.x()), (int) Math.floor(contact.at.z()));
		return !contact.isOnABridge && ground - contact.at.y() <= RailColumns.TUNNEL_GAP;
	}

	public boolean areCrossedSafely(RailSpline line, List<Double> tracks) {
		Way way = Way.of(line);
		for (double s = 0; s <= way.length && !samples.isEmpty(); s++) {
			for (double across : tracks) {
				Vec3d place = way.beside(s, across);
				Vec3d right = way.right.apply(s);
				if (contacts(place, TOUCH).stream().anyMatch(contact -> !isSafe(place, right, contact))) {
					return false;
				}
			}
		}
		return true;
	}

	private static boolean isSafe(Vec3d place, Vec3d right, Contact contact) {
		double apart = Math.abs(place.y() - contact.at.y());
		return apart >= HEIGHT_BETWEEN - HEIGHT_SLACK || apart <= SAME_HEIGHT && isSteepEnough(contact, right);
	}

	public boolean keep(Pos pos) {
		return contacts(pos.middle(), RailColumns.HALF_WIDTH).stream().anyMatch(contact -> {
			double bed = RailColumns.bedTop(contact.at.y());
			return pos.y() >= Math.floor(bed) - 1 && pos.y() < Math.ceil(bed) + RailVoxelizer.CLEARANCE;
		});
	}

	private static final class Zone {
		private final int edgeId;
		private final Map<Integer, Range> ownLanes = new TreeMap<>();
		private final Map<Integer, Range> oldLanes = new TreeMap<>();

		private Zone(int edgeId) {
			this.edgeId = edgeId;
		}

		private boolean isNear(double s) {
			return ownLanes.values().stream().anyMatch(range -> range.grown(SAME_CROSSING).contains(s));
		}

		private void add(int lane, double s, Contact contact) {
			extend(ownLanes, lane, s);
			extend(oldLanes, contact.lane, contact.s);
		}

		private static void extend(Map<Integer, Range> lanes, int lane, double s) {
			lanes.merge(lane, new Range(s, s), (known, added) -> known.with(s));
		}

		private static Arm arm(int edgeId, Map<Integer, Range> lanes) {
			Map<Integer, Range> grown = new TreeMap<>();
			lanes.forEach((lane, range) -> grown.put(lane, range.grown(ROOM_AT_A_CROSSING)));
			return new Arm(edgeId, grown);
		}
	}

	public List<FlatCrossing> flat(RailEdge line) {
		List<Zone> zones = new ArrayList<>();
		for (int lane : line.lanes()) {
			RailSpline spline = line.spline(lane);
			for (double s = 0; s <= spline.length() && !samples.isEmpty(); s++) {
				Vec3d place = spline.sampleAt(s);
				for (Contact contact : contacts(place, TOUCH)) {
					if (Math.abs(contact.at.y() - place.y()) <= SAME_HEIGHT) {
						zone(zones, contact.edgeId, s).add(lane, s, contact);
					}
				}
			}
		}
		return zones.stream().map(zone -> new FlatCrossing(RailEdge.NONE, Zone.arm(line.id, zone.ownLanes),
			Zone.arm(zone.edgeId, zone.oldLanes))).toList();
	}

	private static Zone zone(List<Zone> zones, int edgeId, double s) {
		return zones.stream().filter(zone -> zone.edgeId == edgeId && zone.isNear(s))
			.findFirst().orElseGet(() -> {
				Zone zone = new Zone(edgeId);
				zones.add(zone);
				return zone;
			});
	}
}
