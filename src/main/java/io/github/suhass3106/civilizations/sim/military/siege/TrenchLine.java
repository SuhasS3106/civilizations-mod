package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Set;

public final class TrenchLine {
	public static final String TRENCH_BUILDING = "civilizations:trench";
	private static final Set<String> TRENCHES = Set.of(TRENCH_BUILDING, "civilizations:trench_corner");
	public static final double TRENCH_RADIUS = 18;
	public static final double TRENCH_DAMAGE_FACTOR = 0.55;
	public static final double WIRE_SPEED_FACTOR = 0.4;
	public static final double WIRE_DAMAGE = 1.0;

	private TrenchLine() {
	}

	public static boolean anyTrench(CivWorldState state) {
		for (Village village : state.villages) {
			for (Building building : village.buildings) {
				if (TRENCHES.contains(building.definitionId())) {
					return true;
				}
			}
		}
		return false;
	}

	public static boolean inTrench(CivWorldState state, int kingdomId, Vec3d place) {
		Kingdom kingdom = Kingdoms.byId(state, kingdomId).orElse(null);
		if (kingdom == null) {
			return false;
		}
		double radiusSq = TRENCH_RADIUS * TRENCH_RADIUS;
		for (Village village : state.villages) {
			if (!kingdom.villageIds.contains(village.id)) {
				continue;
			}
			for (Building building : village.buildings) {
				if (TRENCHES.contains(building.definitionId())) {
					double dx = building.origin().x() - place.x();
					double dz = building.origin().z() - place.z();
					if (dx * dx + dz * dz <= radiusSq) {
						return true;
					}
				}
			}
		}
		return false;
	}

	public static double damageFactor(CivWorldState state, int defenderKingdomId, Vec3d defenderPlace) {
		return inTrench(state, defenderKingdomId, defenderPlace) ? TRENCH_DAMAGE_FACTOR : 1.0;
	}

	public static double wireSpeedFactor(MilitaryCatalog catalog, Squad squad, boolean inBarbedWire) {
		if (!inBarbedWire) {
			return 1.0;
		}
		return isEngineer(catalog, squad) ? 0.85 : WIRE_SPEED_FACTOR;
	}

	public static boolean isEngineer(MilitaryCatalog catalog, Squad squad) {
		return catalog.unit(squad.unitId)
			.filter(type -> type.ai().parameters().getOrDefault("clears_mines", 0.0) > 0
				|| type.ai().answers().contains("mine")
				|| type.ai().answers().contains("obstacle"))
			.isPresent();
	}
}
