package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

record TrackPlan(List<Piece> pieces) {
	private static final double SAME_DIRECTION = 1 - 1e-9;

	record Piece(double startS, Vec3d from, double heading, double length, double turn) {
		boolean isStraight() {
			return turn == 0;
		}

		double endS() {
			return startS + length;
		}

		double headingAt(double s) {
			return isStraight() ? heading : heading + turn * (s - startS) / length;
		}

		Vec3d at(double s) {
			if (isStraight()) {
				return from.add(direction(heading).scale(s - startS));
			}
			double radius = length / turn;
			double now = headingAt(s);
			return from.add(new Vec3d(Math.sin(now) - Math.sin(heading), 0, Math.cos(heading) - Math.cos(now))
				.scale(radius));
		}

		Optional<CardinalDir> axis() {
			CardinalDir nearest = CardinalDir.nearest(direction(heading));
			return isStraight() && nearest.vector().dot(direction(heading)) > SAME_DIRECTION ? Optional.of(nearest)
				: Optional.empty();
		}
	}

	static Vec3d direction(double heading) {
		return new Vec3d(Math.cos(heading), 0, Math.sin(heading));
	}

	static double heading(Vec3d direction) {
		return Math.atan2(direction.z(), direction.x());
	}

	static TrackPlan of(Vec3d start, double heading, List<double[]> lengthsAndTurns) {
		List<Piece> pieces = new ArrayList<>();
		double s = 0;
		Vec3d from = start;
		double now = heading;
		for (double[] part : lengthsAndTurns) {
			if (part[0] <= 0) {
				continue;
			}
			Piece piece = new Piece(s, from, now, part[0], part[1]);
			pieces.add(piece);
			s = piece.endS();
			from = piece.at(s);
			now += part[1];
		}
		return new TrackPlan(List.copyOf(pieces));
	}

	double length() {
		return pieces.getLast().endS();
	}

	Piece pieceAt(double s) {
		return pieces.stream().filter(piece -> s <= piece.endS()).findFirst().orElse(pieces.getLast());
	}
}
