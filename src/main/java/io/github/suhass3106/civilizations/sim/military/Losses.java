package io.github.suhass3106.civilizations.sim.military;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Morale.MoraleInput;

public final class Losses {
	private Losses() {
	}

	public static void settle(Squad squad, boolean holds, double enemiesForEachFriend) {
		int lost = (int) squad.members.stream().filter(Losses::isGone).count();
		if (lost == 0) {
			return;
		}
		boolean leaderDied = squad.members.stream().anyMatch(m -> isGone(m) && m.id.equals(squad.leader));
		Morale.apply(squad, MoraleInput.losses(
			lostOneByOne(squad.members.size(), lost) * Experience.courage(squad), leaderDied, holds,
			enemiesForEachFriend));
		squad.members.removeIf(Losses::isGone);
		if (leaderDied) {
			squad.leader = squad.members.isEmpty() ? null : squad.members.getFirst().id;
		}
	}

	private static double lostOneByOne(int members, int lost) {
		double part = 0;
		for (int i = 0; i < lost; i++) {
			part += 1.0 / (members - i);
		}
		return part;
	}

	public static void die(CivWorldState state, Soldier soldier) {
		soldier.healthPart = 0;
		soldier.state = SoldierState.DEAD;
		Armies.citizen(state, soldier.id).ifPresent(citizen -> citizen.dead = true);
	}

	private static boolean isGone(Soldier soldier) {
		return soldier.state == SoldierState.DEAD || soldier.state == SoldierState.MISSING;
	}
}
