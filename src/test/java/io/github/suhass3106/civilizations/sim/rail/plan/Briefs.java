package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.CardinalDir;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Set;

final class Briefs {
	private static final int CANTILEVER_MIN_LENGTH = 16;

	private Briefs() {
	}

	static LineBrief single(Vec3d start, CardinalDir startOut, Vec3d end, CardinalDir endOut, TerrainProbe probe,
		Set<Long> closed) {
		return new LineBrief(new JunctionSpec(start, startOut), new JunctionSpec(end, endOut), probe, closed,
			CANTILEVER_MIN_LENGTH, 1, 1, LineCrossings.NONE);
	}

	static LineBrief eastward(Vec3d start, Vec3d end, TerrainProbe probe) {
		return single(start, CardinalDir.EAST, end, CardinalDir.WEST, probe, Set.of());
	}

	static double work(FitResult fit) {
		TrackWork work = fit.total();
		return work.length() + work.earthwork() + work.bridgeLength() + work.cantileverLength();
	}
}
