package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.function.Consumer;

public interface RoutePlanner {
	RoutePlanner STRAIGHT = (state, from, to, then) -> then.accept(March.straight(from, to, MarchCosts.OPEN));

	void plan(CivWorldState state, Vec3d from, Vec3d to, Consumer<March> then);
}
