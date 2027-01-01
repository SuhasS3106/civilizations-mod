package io.github.suhass3106.civilizations.sim.rail.train;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.DirectedEdge;
import io.github.suhass3106.civilizations.sim.rail.EdgeKind;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.RailNetwork;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import io.github.suhass3106.civilizations.sim.rail.Section;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.build.RailColumns;
import java.util.List;
import java.util.stream.Stream;

public final class Signals {
	private static final double BESIDE = 3.3;
	private static final double AFTER_THE_CUT = 2;
	private static final double BEFORE_A_CROSSING = 4;
	private static final int LAMP_HEIGHT = 2;

	public record Signal(Section section, DirectedEdge way, double distance, Pos lamp, CardinalDir facing) {
	}

	private Signals() {
	}

	public static List<Signal> of(RailNetwork network, RailEdge line) {
		if (line.kind != EdgeKind.MAIN || line.segments.isEmpty()) {
			return List.of();
		}
		return Stream.of(false, true).flatMap(reversed -> signals(network, line, reversed)).toList();
	}

	private static Stream<Signal> signals(RailNetwork network, RailEdge line, boolean reversed) {
		List<Integer> lanes = line.lanesToKeepRight(reversed);
		return lanes.stream().flatMap(lane -> {
			DirectedEdge way = new DirectedEdge(line.id, reversed, lane);
			double beside = BESIDE + lanes.indexOf(lane) * (RailEdge.TRACK_GAP + 1);
			return Stream.concat(
				Section.of(line, lane).stream().map(section -> signal(line, section, way, beside))
					.filter(signal -> line.jointsOn(lane).stream().noneMatch(joint -> joint.contains(signal.distance))),
				network.sharedOn(line, lane).stream().map(shared -> signal(line, shared, way, beside)));
		});
	}

	private static Signal signal(RailEdge line, Section section, DirectedEdge way, double beside) {
		return signal(line, section, way,
			way.reversed() ? section.end(line) - AFTER_THE_CUT : section.start(line) + AFTER_THE_CUT, beside);
	}

	private static Signal signal(RailEdge line, RailNetwork.Shared shared, DirectedEdge way, double beside) {
		double before = way.reversed() ? shared.range().end() + BEFORE_A_CROSSING
			: shared.range().start() - BEFORE_A_CROSSING;
		return signal(line, shared.section(), way,
			Math.clamp(before, AFTER_THE_CUT, line.spline(way.lane()).length() - AFTER_THE_CUT), beside);
	}

	private static Signal signal(RailEdge line, Section section, DirectedEdge way, double distance, double beside) {
		RailSpline curve = line.spline(way.lane());
		Vec3d track = curve.sampleAt(distance);
		Vec3d ahead = curve.tangentAt(distance).scale(way.reversed() ? -1 : 1);
		Vec3d foot = track.add(curve.right(distance).scale(way.reversed() ? -beside : beside));
		int lampY = (int) Math.ceil(RailColumns.bedTop(track.y())) + LAMP_HEIGHT;
		return new Signal(section, way, distance, Pos.containing(new Vec3d(foot.x(), lampY, foot.z())),
			CardinalDir.nearest(ahead).opposite());
	}

	public static boolean isRed(RailNetwork network, Signal signal) {
		boolean open = network.edge(signal.way.edgeId())
			.filter(line -> line.status == EdgeStatus.ACTIVE && line.gaps.isEmpty()).isPresent();
		Integer holder = network.sectionHolder.get(signal.section);
		return !open || holder != null
			&& network.train(holder).filter(train -> comesTo(network, train, signal)).isEmpty();
	}

	private static boolean comesTo(RailNetwork network, TrainState train, Signal signal) {
		int part = train.route.indexOf(signal.way);
		return part >= 0 && TrainDispatch.chain(network, train.route)
			.filter(chain -> train.distance < chain.startOf(part) + alongTheWay(network, signal)).isPresent();
	}

	private static double alongTheWay(RailNetwork network, Signal signal) {
		double length = network.edge(signal.way.edgeId()).orElseThrow().spline(signal.way.lane()).length();
		return signal.way.reversed() ? length - signal.distance : signal.distance;
	}
}
