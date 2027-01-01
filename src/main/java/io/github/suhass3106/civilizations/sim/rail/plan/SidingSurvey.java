package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.Template;
import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.Gate;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNode;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import io.github.suhass3106.civilizations.sim.world.Area;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.ToDoubleFunction;
import java.util.stream.Collectors;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.Stream;

public final class SidingSurvey {
	private static final double RADIUS = LineBrief.MIN_RADIUS + 1;
	private static final int BETWEEN_CAMP_AND_PLATFORM = 3;
	private static final double FROM_PLATFORM_TO_TRACK = RailColumns.HALF_WIDTH;
	private static final double JUST_INSIDE_THE_TRACK = RailColumns.HALF_WIDTH - 0.1;
	private static final int COLUMNS_EACH_SIDE = 2;
	private static final int PAST_THE_GATE = 4;
	private static final int MOST_SLOPE = 3;
	private static final int WAYS_TO_COMPARE = 4;
	private static final List<Integer> ROOM_FOR_THE_LOCOMOTIVE = List.of(16, 0);
	private static final List<Integer> SLIDES = List.of(0, -10, 10);

	private SidingSurvey() {
	}

	public record Start(RailNode node, int place) {
		private JunctionSpec gate() {
			return Gate.place(node, place);
		}
	}

	public record Land(TerrainProbe probe, TracksBeside.Buildings buildings, LineCrossings lines) {
		private boolean isFree(Pos column) {
			return buildings.at(column.x(), column.z()).isEmpty();
		}

		private boolean isDry(Pos column) {
			return !probe.ocean(column.x(), column.z()) && !probe.river(column.x(), column.z());
		}

		private int ground(Pos column) {
			return probe.groundY(column.x(), column.z());
		}
	}

	private record Site(Pos origin, int rotation, Set<Pos> columns, Area area, Vec3d trackMiddle) {
		private double halfLength(CardinalDir along) {
			return (along.dx() != 0 ? area.maxX() - area.minX() + 1 : area.maxZ() - area.minZ() + 1) / 2.0;
		}
	}

	private record Way(Start start, Site site, JunctionSpec mouth, double onward, TrackPlan plan) {
		private double length() {
			return plan.length() + onward;
		}

		private Vec3d end() {
			return mouth.position().subtract(mouth.outward().vector().scale(onward));
		}

		private Stream<Pos> columns() {
			Stream<Pos> curved = DoubleStream.iterate(PAST_THE_GATE, s -> s <= plan.length(), s -> s + 1).boxed()
				.flatMap(s -> across(plan.pieceAt(s).at(s), TrackPlan.direction(plan.pieceAt(s).headingAt(s))));
			Vec3d ahead = mouth.outward().opposite().vector();
			Stream<Pos> straight = DoubleStream.iterate(0, s -> s <= onward, s -> s + 1).boxed()
				.flatMap(s -> across(mouth.position().add(ahead.scale(s)), ahead));
			return Stream.concat(curved, straight);
		}

		private static Stream<Pos> across(Vec3d at, Vec3d ahead) {
			Vec3d right = ahead.cross(Vec3d.UP);
			return IntStream.rangeClosed(-COLUMNS_EACH_SIDE, COLUMNS_EACH_SIDE)
				.mapToObj(side -> at.add(right.scale(side * JUST_INSIDE_THE_TRACK / COLUMNS_EACH_SIDE)))
				.map(beside -> new Pos((int) Math.floor(beside.x()), 0, (int) Math.floor(beside.z())));
		}
	}

	public static Optional<SidingPlan> cheapest(List<Start> starts, Set<Pos> camp, List<Template> platforms, Land land,
			RailSettings settings, ToDoubleFunction<FitResult> cost) {
		return sites(camp, platforms, land).flatMap(site -> ways(starts, site))
			.filter(way -> way.length() <= settings.maxSidingLength())
			.sorted(Comparator.comparingDouble(Way::length))
			.filter(way -> way.columns().allMatch(column -> land.isFree(column)
				&& !way.site.area.contains(column.x(), column.z())))
			.flatMap(way -> fit(way, land, settings, cost).stream())
			.limit(WAYS_TO_COMPARE)
			.min(Comparator.comparingDouble(plan -> cost.applyAsDouble(plan.fit())));
	}

	public static boolean isStillFree(SidingPlan plan, Land land) {
		return plan.land().stream().allMatch(land::isFree) && isSafe(plan.fit(), land);
	}

	private static boolean isSafe(FitResult fit, Land land) {
		return land.lines.areCrossedSafely(new RailSpline(fit.segments()), List.of(0.0));
	}

	private static Stream<Site> sites(Set<Pos> camp, List<Template> platforms, Land land) {
		Area around = Area.covering(camp);
		return Stream.of(CardinalDir.values()).flatMap(out -> SLIDES.stream()
			.flatMap(slide -> site(around, out, slide, platforms.get(out.ordinal()), land).stream()));
	}

	private static Optional<Site> site(Area camp, CardinalDir out, int slide, Template platform, Land land) {
		Area size = Area.covering(platform.footprint());
		int width = size.maxX() - size.minX() + 1;
		int depth = size.maxZ() - size.minZ() + 1;
		int x = cornerAlong(out.dx(), camp.minX(), camp.maxX(), width, slide);
		int z = cornerAlong(out.dz(), camp.minZ(), camp.maxZ(), depth, slide);
		Area area = Area.between(x, z, x + width - 1, z + depth - 1);
		List<Pos> corners = List.of(new Pos(area.minX(), 0, area.minZ()), new Pos(area.maxX(), 0, area.minZ()),
			new Pos(area.minX(), 0, area.maxZ()), new Pos(area.maxX(), 0, area.maxZ()),
			new Pos(x + width / 2, 0, z + depth / 2));
		List<Integer> heights = corners.stream().map(land::ground).sorted().toList();
		Set<Pos> columns = columns(area.grown(1));
		if (heights.getLast() - heights.getFirst() > MOST_SLOPE || !columns.stream().allMatch(land::isFree)
				|| !corners.stream().allMatch(land::isDry)) {
			return Optional.empty();
		}
		int ground = heights.get(heights.size() / 2);
		Vec3d middle = new Vec3d(x + width / 2.0, ground, z + depth / 2.0);
		double toTheTrack = (out.dx() != 0 ? width : depth) / 2.0 + FROM_PLATFORM_TO_TRACK;
		return Optional.of(new Site(new Pos(x - size.minX(), ground - 1, z - size.minZ()), out.ordinal(), columns, area,
			middle.add(out.vector().scale(toTheTrack))));
	}

	private static int cornerAlong(int out, int campMin, int campMax, int size, int slide) {
		return switch (out) {
			case 1 -> campMax + 1 + BETWEEN_CAMP_AND_PLATFORM;
			case -1 -> campMin - BETWEEN_CAMP_AND_PLATFORM - size;
			default -> Math.floorDiv(campMin + campMax + 1 - size, 2) + slide;
		};
	}

	private static Set<Pos> columns(Area area) {
		return IntStream.rangeClosed(area.minX(), area.maxX()).boxed()
			.flatMap(x -> IntStream.rangeClosed(area.minZ(), area.maxZ()).mapToObj(z -> new Pos(x, 0, z)))
			.collect(Collectors.toSet());
	}

	private static Stream<Way> ways(List<Start> starts, Site site) {
		CardinalDir out = CardinalDir.values()[site.rotation];
		return Stream.of(out.rotate(1), out.rotate(-1)).flatMap(ahead -> {
			double half = site.halfLength(ahead);
			JunctionSpec mouth = new JunctionSpec(
				site.trackMiddle.add(ahead.vector().scale(RailSplineFitter.LEAD_OUT - half)), ahead.opposite());
			return ROOM_FOR_THE_LOCOMOTIVE.stream().flatMap(room -> starts.stream()
				.flatMap(start -> TrackArcs.between(start.gate(), mouth, RADIUS).stream()
					.map(plan -> new Way(start, site, mouth, 2 * half - RailSplineFitter.LEAD_OUT + room, plan))));
		});
	}

	private static Optional<SidingPlan> fit(Way way, Land land, RailSettings settings, ToDoubleFunction<FitResult> cost) {
		LineBrief brief = new LineBrief(way.start.gate(), way.mouth, land.probe, Set.of(), settings.cantileverMinLength(),
			1, 1, land.lines);
		return RailSplineFitter.along(brief, way.plan, cost).map(fit -> withThePlatform(way, fit, land))
			.filter(fit -> isSafe(fit, land))
			.map(fit -> new SidingPlan(way.start.node.id(), way.start.place,
				fit, new JunctionSpec(way.end(), way.mouth.outward()), way.site.origin, way.site.rotation, landOf(way)));
	}

	private static FitResult withThePlatform(Way way, FitResult fit, Land land) {
		List<CubicBezier3D> segments = new ArrayList<>(fit.segments());
		segments.add(CubicBezier3D.line(way.mouth.position(), way.end()));
		List<BridgeSpan> bridges = fit.bridges();
		TrackWork work = TrackWork.of(new RailSpline(segments), RailEdge.FIRST_TRACK, 1, bridges, land.probe);
		return new FitResult(List.copyOf(segments), List.of(work), bridges);
	}

	private static Set<Pos> landOf(Way way) {
		Set<Pos> land = new HashSet<>(way.site.columns);
		way.columns().forEach(land::add);
		return Set.copyOf(land);
	}
}
