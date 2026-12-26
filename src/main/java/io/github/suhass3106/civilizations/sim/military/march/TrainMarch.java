package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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

	public static Optional<List<Integer>> railPath(CivWorldState state, int fromVillageId, int toVillageId) {
		if (fromVillageId == toVillageId) {
			return Optional.of(List.of(fromVillageId));
		}
		Map<Integer, Integer> parent = new HashMap<>();
		Deque<Integer> open = new ArrayDeque<>();
		open.add(fromVillageId);
		parent.put(fromVillageId, -1);
		while (!open.isEmpty()) {
			int current = open.poll();
			for (Link link : state.links) {
				if (link.state != LinkState.WORKING || link.kind != LinkKind.RAIL) {
					continue;
				}
				int next = link.fromVillageId == current ? link.toVillageId
					: (link.toVillageId == current ? link.fromVillageId : -1);
				if (next < 0 || parent.containsKey(next)) {
					continue;
				}
				parent.put(next, current);
				if (next == toVillageId) {
					return Optional.of(reconstruct(parent, toVillageId));
				}
				open.add(next);
			}
		}
		return Optional.empty();
	}

	public static Optional<March> planTroopTrain(CivWorldState state, Army army, int fromVillageId, int toVillageId,
			double footSpeed) {
		Optional<List<Integer>> route = railPath(state, fromVillageId, toVillageId);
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

	private static List<Integer> reconstruct(Map<Integer, Integer> parent, int end) {
		List<Integer> path = new ArrayList<>();
		for (int at = end; at != -1; at = parent.get(at)) {
			path.add(at);
		}
		return path.reversed();
	}
}
