package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.BridgeSpan;
import io.github.suhass3106.civilizations.sim.rail.CubicBezier3D;
import io.github.suhass3106.civilizations.sim.rail.RailSpline;
import java.util.List;

public record FitResult(List<CubicBezier3D> segments, double earthwork, double bridgeLength, double cantileverLength,
	List<BridgeSpan> bridges) {
	public FitResult(List<CubicBezier3D> segments, double earthwork, double bridgeLength) {
		this(segments, earthwork, bridgeLength, 0, List.of());
	}

	public double length() {
		return new RailSpline(segments).length();
	}
}
