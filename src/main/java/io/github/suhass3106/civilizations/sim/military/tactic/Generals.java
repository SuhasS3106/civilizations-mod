package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Experience;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import java.util.Comparator;
import java.util.Optional;
import java.util.stream.Stream;

public final class Generals {
	public static final double MORALE_OF_A_DEAD_GENERAL = 15;
	private static final long SLOWEST = 200;
	private static final long FASTEST = 40;

	private Generals() {
	}

	public static long reactionTicks(double experience) {
		return Math.round(SLOWEST - (SLOWEST - FASTEST) * Experience.part(experience));
	}

	public static double experience(Army army) {
		return general(army).map(soldier -> soldier.experience).orElse(0.0);
	}

	public static Optional<SoldierId> choose(Army army) {
		return living(army)
			.max(Comparator.comparingDouble((Soldier soldier) -> soldier.experience)
				.thenComparing(soldier -> soldier.id.villageId(), Comparator.reverseOrder())
				.thenComparing(soldier -> soldier.id.citizenId(), Comparator.reverseOrder()))
			.map(soldier -> soldier.id);
	}

	public static void step(CivWorldState state) {
		for (Army army : state.military.armies) {
			if (army.garrison || army.general != null && general(army).isPresent()) {
				continue;
			}
			if (army.general != null) {
				army.squads.forEach(squad -> squad.morale = Math.max(0, squad.morale - MORALE_OF_A_DEAD_GENERAL));
			}
			army.general = choose(army).orElse(null);
		}
	}

	private static Optional<Soldier> general(Army army) {
		return living(army).filter(soldier -> soldier.id.equals(army.general)).findFirst();
	}

	private static Stream<Soldier> living(Army army) {
		return army.squads.stream().flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.state != SoldierState.DEAD && soldier.state != SoldierState.MISSING);
	}
}
