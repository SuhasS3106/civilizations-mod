package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.JunctionSpec;
import java.util.Set;

public record SidingPlan(int gateNode, int gatePlace, FitResult fit, JunctionSpec end, Pos platform, int rotation,
	Set<Pos> land) {
}
