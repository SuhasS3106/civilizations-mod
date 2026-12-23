package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class WorkChooser {
	private static final double WALK_COST = 10;
	private static final double IN_REACH_WEIGHT = 0.2;
	private static final double LAST_WORK_WEIGHT = 0.5;
	private static final double STAGE_COST = 3;
	private static final double OWN_CELL_COST = 6;
	private static final double FAILURE_COST = 4;
	private static final double CROWD_RADIUS = 4;
	private static final double CROWD_COST = 30;

	public record Builder(int id, double x, double eyeY, double z, Pos feet, double reach) {
		private double distance(Pos pos) {
			return length(pos.x() + 0.5 - x, pos.y() + 0.5 - eyeY, pos.z() + 0.5 - z);
		}

		private boolean standsIn(Pos pos) {
			return pos.x() == feet.x() && pos.z() == feet.z() && (pos.y() == feet.y() || pos.y() == feet.y() + 1);
		}
	}

	private WorkChooser() {
	}

	public static Optional<WorkItem> choose(Builder builder, List<OpenWork.Item> open, SiteClaims claims, long tick) {
		List<Pos> others = claims.claims().entrySet().stream()
			.filter(claim -> claim.getKey() != builder.id())
			.map(claim -> claim.getValue().pos())
			.toList();
		Optional<Pos> last = claims.lastWork(builder.id());
		return open.stream()
			.filter(item -> claims.available(item.work(), builder.id(), tick))
			.min(Comparator.comparingDouble(item -> cost(builder, item, others, last, claims)))
			.map(OpenWork.Item::work);
	}

	private static double cost(Builder builder, OpenWork.Item item, List<Pos> others, Optional<Pos> last,
			SiteClaims claims) {
		Pos pos = item.work().pos();
		double distance = builder.distance(pos);
		double cost = distance <= builder.reach() ? distance * IN_REACH_WEIGHT : WALK_COST + distance;
		cost += last.map(p -> between(p, pos) * LAST_WORK_WEIGHT).orElse(0.0);
		cost += item.stage() * STAGE_COST;
		cost += claims.failures(item.work()) * FAILURE_COST;
		if (builder.standsIn(pos)) {
			cost += OWN_CELL_COST;
		}
		for (Pos other : others) {
			cost += CROWD_COST * Math.max(0, 1 - between(other, pos) / CROWD_RADIUS);
		}
		return cost;
	}

	private static double between(Pos a, Pos b) {
		return length(a.x() - b.x(), a.y() - b.y(), a.z() - b.z());
	}

	private static double length(double x, double y, double z) {
		return Math.sqrt(x * x + y * y + z * z);
	}
}
