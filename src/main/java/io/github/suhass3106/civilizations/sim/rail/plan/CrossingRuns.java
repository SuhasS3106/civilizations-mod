package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.rail.plan.BridgeRuns.LockedRun;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings.Meeting;
import io.github.suhass3106.civilizations.sim.rail.plan.LineCrossings.Way;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

final class CrossingRuns {
	private static final double LEVEL_BEFORE_A_CROSSING = 4;
	private static final int CHOICES_FOR_EACH = 3;

	private CrossingRuns() {
	}

	private enum Kind {
		FLAT,
		ABOVE,
		BELOW
	}

	static List<List<LockedRun>> choices(TrackPlan plan, LineBrief brief) {
		List<Meeting> meetings = brief.lines().meetings(Way.of(plan), brief.tracksToTheRight(), brief.probe());
		if (meetings.size() > CHOICES_FOR_EACH) {
			return Stream.of(Kind.values()).map(kind -> all(meetings, kind, plan, brief)).flatMap(Optional::stream).toList();
		}
		List<List<LockedRun>> choices = List.of(List.of());
		for (Meeting meeting : meetings) {
			List<LockedRun> ways = Stream.of(Kind.values()).map(kind -> run(meeting, kind, plan, brief))
				.flatMap(Optional::stream).toList();
			choices = choices.stream().flatMap(before -> ways.stream().map(way -> with(before, way))).toList();
		}
		return choices;
	}

	private static List<LockedRun> with(List<LockedRun> before, LockedRun next) {
		List<LockedRun> all = new ArrayList<>(before);
		all.add(next);
		return all;
	}

	private static Optional<List<LockedRun>> all(List<Meeting> meetings, Kind kind, TrackPlan plan, LineBrief brief) {
		List<LockedRun> runs = meetings.stream().map(meeting -> run(meeting, kind, plan, brief)).flatMap(Optional::stream)
			.toList();
		return Optional.of(runs).filter(all -> all.size() == meetings.size());
	}

	private static Optional<LockedRun> run(Meeting meeting, Kind kind, TrackPlan plan, LineBrief brief) {
		return switch (kind) {
			case FLAT -> meeting.mayBeFlat() && meeting.isLevel()
				? level(meeting, plan, meeting.lowestY(), meeting.lowestY(), meeting.lowestY()) : Optional.empty();
			case ABOVE -> BridgeRuns.over(plan, meeting.startS(), meeting.endS(), brief,
				Math.ceil(meeting.highestY()) + LineCrossings.HEIGHT_BETWEEN);
			case BELOW -> {
				double highest = Math.floor(meeting.lowestY()) - LineCrossings.HEIGHT_BETWEEN;
				yield level(meeting, plan, Math.min(highest, ground(meeting, plan, brief)), Double.NEGATIVE_INFINITY, highest);
			}
		};
	}

	private static double ground(Meeting meeting, TrackPlan plan, LineBrief brief) {
		double middle = (meeting.startS() + meeting.endS()) / 2;
		Vec3d at = plan.pieceAt(middle).at(middle);
		return brief.probe().groundY((int) Math.floor(at.x()), (int) Math.floor(at.z()));
	}

	private static Optional<LockedRun> level(Meeting meeting, TrackPlan plan, double y, double lowest, double highest) {
		double startS = meeting.startS() - LEVEL_BEFORE_A_CROSSING;
		double endS = meeting.endS() + LEVEL_BEFORE_A_CROSSING;
		if (startS < RailSplineFitter.LEAD_OUT || endS > plan.length() - RailSplineFitter.LEAD_OUT) {
			return Optional.empty();
		}
		Vec3d up = Vec3d.UP.scale(y);
		return Optional.of(new LockedRun(null, 0, plan.pieceAt(startS).at(startS).add(up),
			plan.pieceAt(endS).at(endS).add(up), startS, endS, lowest, highest));
	}
}
