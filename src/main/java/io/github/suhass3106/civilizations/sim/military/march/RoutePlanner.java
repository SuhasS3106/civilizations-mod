package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.portal.Passage;
import io.github.suhass3106.civilizations.sim.military.portal.PortalLinks;
import io.github.suhass3106.civilizations.sim.military.tactic.Landing;
import io.github.suhass3106.civilizations.sim.rail.Stations;
import io.github.suhass3106.civilizations.sim.rail.Stop;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Predicate;

public interface RoutePlanner {
	RoutePlanner STRAIGHT = (state, army, from, to, then) -> {
		Optional<March> byTrain = troopTrain(state, army, from, to);
		if (byTrain.isPresent()) {
			then.accept(byTrain.get());
			return;
		}
		Passage.fastest(passage(state, army, craft -> false, from, to), from, to,
			(start, end) -> Optional.of(March.straight(start, end, MarchCosts.OPEN))).ifPresent(then);
	};

	void plan(CivWorldState state, Army army, Vec3d from, Vec3d to, Consumer<March> then);

	default void planAttack(CivWorldState state, Army army, Vec3d from, Vec3d to, Village town, Consumer<March> byLand,
			Consumer<Optional<Landing>> bySea) {
		plan(state, army, from, to, byLand);
	}

	default Optional<AirDrop.Ground> ground() {
		return Optional.empty();
	}

	static Optional<March> troopTrain(CivWorldState state, Army army, Vec3d from, Vec3d to) {
		Optional<Village> start = state.villages.stream()
			.filter(v -> Stations.has(v, Stop.ARMY)
				&& v.distanceTo(from) <= Math.max(64, v.buildRadius))
			.findFirst();
		Optional<Village> end = state.villages.stream()
			.filter(v -> Stations.has(v, Stop.ARMY)
				&& v.distanceTo(to) <= Math.max(64, v.buildRadius))
			.findFirst();
		if (start.isEmpty() || end.isEmpty() || start.get().id == end.get().id) {
			return Optional.empty();
		}
		return TrainMarch.planTroopTrain(state, army, start.get().id, end.get().id, Marches.WALKING_SPEED);
	}

	static Optional<Passage> passage(CivWorldState state, Army army, Predicate<Craft> fitsThrough, Vec3d from, Vec3d to) {
		boolean allFit = army.squads.stream().flatMap(squad -> squad.crafts.stream())
			.allMatch(id -> Crew.craft(state, id).filter(fitsThrough).isPresent());
		return allFit ? Passage.best(state, army.kingdomId, PortalLinks.ARMIES, from, to) : Optional.empty();
	}
}
