package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Pay {
	public static final int SOLDIER = 1;
	public static final int CREW = 2;
	public static final int PATIENT_DAYS = 2;
	public static final int LEAVES_AFTER_DAYS = 5;
	public static final double ANGER = 10;

	private Pay() {
	}

	public static void daily(CivWorldState state) {
		Set<SoldierId> crews = new HashSet<>();
		state.military.crafts.forEach(craft -> crews.addAll(craft.crew.values()));
		for (Army army : List.copyOf(state.military.armies)) {
			if (!army.garrison) {
				army.squads.stream().sorted(Comparator.comparingInt(squad -> squad.id)).toList()
					.forEach(squad -> pay(state, army, squad, crews));
			}
		}
	}

	public static long wage(Squad squad, Set<SoldierId> crews) {
		return squad.members.stream().mapToLong(m -> crews.contains(m.id) ? CREW : SOLDIER).sum();
	}

	public static long dailyCost(CivWorldState state, int kingdomId) {
		Set<SoldierId> crews = new HashSet<>();
		state.military.crafts.forEach(craft -> crews.addAll(craft.crew.values()));
		return state.military.armies.stream()
			.filter(army -> army.kingdomId == kingdomId && !army.garrison)
			.flatMap(army -> army.squads.stream())
			.mapToLong(squad -> wage(squad, crews))
			.sum();
	}

	private static void pay(CivWorldState state, Army army, Squad squad, Set<SoldierId> crews) {
		if (WarChest.withdraw(state, army.kingdomId, wage(squad, crews))) {
			squad.unpaidDays = 0;
			return;
		}
		squad.unpaidDays++;
		if (squad.unpaidDays > PATIENT_DAYS) {
			squad.morale = Math.max(0, squad.morale - ANGER);
		}
		if (squad.unpaidDays > LEAVES_AFTER_DAYS && Battles.battleOf(state, army.id).isEmpty()) {
			army.squads.remove(squad);
			Armies.removeDeadLinks(state);
		}
	}
}
