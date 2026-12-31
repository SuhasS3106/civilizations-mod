package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class TrainMarch {
	public static final double SPEED_MULTIPLIER = 3.0;
	public static final String RAIL_DEPOT = "civilizations:rail_depot";
	public static final String TRAIN_STATION = "civilizations:train_station";

	private TrainMarch() {
	}

	public static boolean hasStation(Village village) {
		return village.buildings.stream()
			.anyMatch(b -> b.definitionId().equals(TRAIN_STATION) || b.definitionId().equals(RAIL_DEPOT));
	}

	public static Optional<March> planTroopTrain(CivWorldState state, Army army, int fromVillageId, int toVillageId,
			double footSpeed) {
		Optional<List<Integer>> route = RailPaths.find(state.rail, fromVillageId, toVillageId)
			.map(path -> path.villages(state.rail));
		if (route.isEmpty() || route.get().size() < 2) {
			return Optional.empty();
		}
		List<Vec3d> points = new ArrayList<>(route.get().size());
		for (int id : route.get()) {
			Optional<Village> village = Villages.byId(state, id);
			if (village.isEmpty()) {
				return Optional.empty();
			}
			points.add(new Vec3d(village.get().centre.x(), village.get().centre.y(), village.get().centre.z()));
		}
		List<March.Leg> legs = new ArrayList<>(points.size() - 1);
		double speed = footSpeed * SPEED_MULTIPLIER;
		for (int i = 1; i < points.size(); i++) {
			legs.add(new March.Leg(points.get(i), speed));
		}
		return Optional.of(new March(points.getFirst(), legs, 0));
	}
}
