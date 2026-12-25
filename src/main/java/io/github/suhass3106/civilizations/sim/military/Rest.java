package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;

public final class Rest {
	public static final double IN_THE_FIELD = 15;
	public static final double AT_HOME = 40;
	private static final double HEALTHY = 0.5;

	private Rest() {
	}

	public static void daily(CivWorldState state) {
		for (Army army : state.military.armies) {
			if (army.hungryTicks > 0 || Battles.battleOf(state, army.id).isPresent()) {
				continue;
			}
			army.squads.stream().filter(squad -> squad.unpaidDays <= Pay.PATIENT_DAYS)
				.forEach(squad -> rest(squad, isHome(state, army, squad) ? AT_HOME : IN_THE_FIELD));
		}
	}

	private static void rest(Squad squad, double calm) {
		squad.morale = Math.min(Squad.FULL_MORALE, squad.morale + calm);
		if (Morale.state(squad.morale) == Morale.State.STEADY) {
			squad.members.stream().filter(soldier -> soldier.state == SoldierState.BROKEN).forEach(soldier ->
				soldier.state = soldier.healthPart < HEALTHY ? SoldierState.WOUNDED : SoldierState.READY);
		}
	}

	private static boolean isHome(CivWorldState state, Army army, Squad squad) {
		return Battles.middle(squad.members).filter(place -> state.villages.stream()
			.filter(village -> Healing.isInside(village, place))
			.anyMatch(village -> Kingdoms.of(state, village.id).filter(k -> k.id == army.kingdomId).isPresent()))
			.isPresent();
	}
}
