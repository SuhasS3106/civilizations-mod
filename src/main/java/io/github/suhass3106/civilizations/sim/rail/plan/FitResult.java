package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import java.util.List;
import java.util.Optional;

public record FitResult(List<CubicBezier3D> segments, List<TrackWork> work, List<BridgeSpan> bridges, Joined toPass,
	Optional<Branch> branch) {
	public FitResult(List<CubicBezier3D> segments, List<TrackWork> work, List<BridgeSpan> bridges) {
		this(segments, work, bridges, Joined.NONE, Optional.empty());
	}

	public double length() {
		return new RailSpline(segments).length();
	}

	public TrackWork total() {
		return TrackWork.sum(work);
	}

	public FitResult withWork(List<TrackWork> newWork) {
		return new FitResult(segments, newWork, bridges, toPass, branch);
	}

	public FitResult withPlacesToPass(Joined places) {
		return new FitResult(segments, work, bridges, places, branch);
	}
}
