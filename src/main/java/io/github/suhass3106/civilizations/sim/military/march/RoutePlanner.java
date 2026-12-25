package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.portal.Passage;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLinks;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.function.Consumer;

public interface RoutePlanner {
	RoutePlanner STRAIGHT = (state, army, from, to, then) ->
		Passage.fastest(passage(state, army, from, to), from, to,
			(start, end) -> Optional.of(March.straight(start, end, MarchCosts.OPEN))).ifPresent(then);

	void plan(CivWorldState state, Army army, Vec3d from, Vec3d to, Consumer<March> then);

	static Optional<Passage> passage(CivWorldState state, Army army, Vec3d from, Vec3d to) {
		boolean hasCraft = army.squads.stream().anyMatch(squad -> !squad.crafts.isEmpty());
		return hasCraft ? Optional.empty() : Passage.best(state, army.kingdomId, PortalLinks.ARMIES, from, to);
	}
}
