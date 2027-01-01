package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public final class Healing {
	private static final double HEALTHY = 0.5;
	private static final double PERCENT = 100;

	private Healing() {
	}

	public static void daily(CivWorldState state) {
		for (Army army : state.military.armies) {
			for (Squad squad : army.squads) {
				squad.members.forEach(soldier -> heal(soldier, healing(state, army.kingdomId, soldier.position)));
			}
		}
	}

	private static void heal(Soldier soldier, double part) {
		soldier.healthPart = Math.min(1, soldier.healthPart + part);
		if (part > 0 && soldier.state == SoldierState.WOUNDED && soldier.healthPart >= HEALTHY) {
			soldier.state = SoldierState.READY;
		}
	}

	private static double healing(CivWorldState state, int kingdomId, Vec3d place) {
		return Kingdoms.byId(state, kingdomId).stream()
			.flatMap(kingdom -> state.villages.stream().filter(village -> kingdom.villageIds.contains(village.id)))
			.filter(village -> isInside(village, place))
			.mapToDouble(village -> village.buildingEffects.values().stream()
				.mapToInt(Effects::healsPerDay).max().orElse(0) * MilitaryDistrict.healingBonus(village) / PERCENT)
			.max().orElse(0);
	}

	public static boolean isInside(Village village, Vec3d place) {
		return Villages.isInside(village, place.x(), place.z(), 0);
	}
}
