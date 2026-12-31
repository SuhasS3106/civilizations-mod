package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import java.util.List;

public record FitResult(List<CubicBezier3D> segments, List<TrackWork> work, List<BridgeSpan> bridges) {
	public double length() {
		return new RailSpline(segments).length();
	}

	public TrackWork total() {
		return TrackWork.sum(work);
	}

	public FitResult withWork(List<TrackWork> newWork) {
		return new FitResult(segments, newWork, bridges);
	}
}
