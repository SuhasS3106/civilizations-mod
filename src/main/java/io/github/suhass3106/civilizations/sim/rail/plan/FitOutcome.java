package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public sealed interface FitOutcome permits FitOutcome.Fitted, FitOutcome.Unfit {
	record Fitted(FitResult fit) implements FitOutcome {
	}

	record Unfit(FailureKind kind, String reason, List<CubicBezier3D> tried, List<Vec3d> withoutABridge)
		implements FitOutcome {
		public Unfit(FailureKind kind, String reason, List<CubicBezier3D> tried) {
			this(kind, reason, tried, List.of());
		}

		public boolean isForcedByTheLand() {
			return reason.equals(RouteSearch.NO_ROUTE) || reason.equals(Cliffs.IN_FRONT_OF_A_STATION);
		}

		Unfit because(String newReason) {
			return new Unfit(kind, newReason, tried, withoutABridge);
		}

		Unfit failingAt(List<Vec3d> places) {
			return new Unfit(kind, reason, tried, places);
		}
	}

	default Optional<FitResult> fitIfAny() {
		return this instanceof Fitted fitted ? Optional.of(fitted.fit()) : Optional.empty();
	}
}
