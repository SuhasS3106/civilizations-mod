package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import java.util.List;
import java.util.Optional;

public sealed interface FitOutcome permits FitOutcome.Fitted, FitOutcome.Unfit {
	record Fitted(FitResult fit) implements FitOutcome {
	}

	record Unfit(FailureKind kind, String reason, List<CubicBezier3D> tried) implements FitOutcome {
	}

	default Optional<FitResult> fitIfAny() {
		return this instanceof Fitted fitted ? Optional.of(fitted.fit()) : Optional.empty();
	}
}
