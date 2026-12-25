package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.UnitType.Mount;
import java.util.Optional;

public final class Horses {
	private static final double CARE_IN_A_DAY = 0.5;

	private Horses() {
	}

	public static Optional<Mount> of(Soldier soldier, UnitType unit) {
		return unit.movement().mount().filter(mount -> soldier.horseHealthPart > 0);
	}

	public static double speed(Soldier soldier, UnitType unit) {
		return unit.movement().mount().isPresent() && soldier.horseHealthPart <= 0
			? unit.movement().mount().get().footSpeed() : unit.movement().speed();
	}

	public static void hurt(Soldier soldier, Mount mount, double health) {
		soldier.horseHealthPart = Math.max(0, soldier.horseHealthPart - health / mount.health());
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog) {
		for (Army army : state.military.armies) {
			for (Squad squad : army.squads) {
				for (Soldier soldier : squad.members) {
					catalog.unit(soldier.unitId)
						.filter(unit -> unit.movement().mount().isPresent() && isAtAStable(state, army, soldier, unit))
						.ifPresent(unit ->
							soldier.horseHealthPart = Math.min(1, soldier.horseHealthPart + CARE_IN_A_DAY));
				}
			}
		}
	}

	private static boolean isAtAStable(CivWorldState state, Army army, Soldier soldier, UnitType unit) {
		return Kingdoms.byId(state, army.kingdomId).stream()
			.flatMap(kingdom -> state.villages.stream().filter(village -> kingdom.villageIds.contains(village.id)))
			.anyMatch(village -> Healing.isInside(village, soldier.position)
				&& Recruitment.places(village, unit.cost().madeIn()) > 0);
	}
}
