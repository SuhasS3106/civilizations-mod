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
	private static final int LAMP_HEIGHT = 2;

	public record Signal(Section section, boolean reversed, double distance, Pos lamp, CardinalDir facing) {
	}

	private Signals() {
	}

	public static List<Signal> of(RailEdge line) {
		if (line.kind != EdgeKind.MAIN || line.segments.isEmpty()) {
			return List.of();
		}
		return Stream.of(false, true).flatMap(reversed -> signals(line, reversed)).toList();
	}

	private static Stream<Signal> signals(RailEdge line, boolean reversed) {
		List<Integer> lanes = line.lanesToKeepRight(reversed);
		return lanes.stream().flatMap(lane -> Section.of(line, lane).stream()
			.map(section -> signal(line, section, reversed, BESIDE + lanes.indexOf(lane) * (RailEdge.TRACK_GAP + 1))));
	}

	private static Signal signal(RailEdge line, Section section, boolean reversed, double beside) {
		RailSpline way = line.spline(section.lane());
		double distance = reversed ? section.end(line) - AFTER_THE_CUT : section.start(line) + AFTER_THE_CUT;
		Vec3d track = way.sampleAt(distance);
		Vec3d ahead = way.tangentAt(distance).scale(reversed ? -1 : 1);
		Vec3d foot = track.add(way.right(distance).scale(reversed ? -beside : beside));
		int lampY = (int) Math.ceil(RailColumns.bedTop(track.y())) + LAMP_HEIGHT;
		return new Signal(section, reversed, distance, Pos.containing(new Vec3d(foot.x(), lampY, foot.z())),
			CardinalDir.nearest(ahead).opposite());
	}

	public static boolean isRed(RailNetwork network, Signal signal) {
		boolean open = network.edge(signal.section.edgeId()).filter(line -> line.status == EdgeStatus.ACTIVE).isPresent();
		Integer holder = network.sectionHolder.get(signal.section);
		return !open || holder != null
			&& network.train(holder).filter(train -> comesTo(network, train, signal)).isEmpty();
	}

	private static boolean comesTo(RailNetwork network, TrainState train, Signal signal) {
		int part = train.route.indexOf(
			new DirectedEdge(signal.section.edgeId(), signal.reversed, signal.section.lane()));
		return part >= 0 && TrainDispatch.chain(network, train.route)
			.filter(chain -> train.distance < chain.startOf(part) + alongTheWay(network, signal)).isPresent();
	}

	private static double alongTheWay(RailNetwork network, Signal signal) {
		double length = network.edge(signal.section.edgeId()).orElseThrow().spline(signal.section.lane()).length();
		return signal.reversed ? length - signal.distance : signal.distance;
	}
}
