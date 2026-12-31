package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.Joints;
import java.util.List;

public record Joined(Joints joints, List<TrackWork> work) {
	public static final Joined NONE = new Joined(Joints.NONE, List.of());
}
