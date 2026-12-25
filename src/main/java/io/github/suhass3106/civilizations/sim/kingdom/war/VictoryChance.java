package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;

public final class VictoryChance {
	private VictoryChance() {
	}

	public static double of(double own, double enemy) {
		return own <= 0 ? 0 : own * own / (own * own + enemy * enemy);
	}

	public static double strength(Army army) {
		return army.squads.stream().mapToDouble(VictoryChance::strength).sum();
	}

	public static double strength(Squad squad) {
		if (squad.inactive || squad.broken()) {
			return 0;
		}
		return squad.members.stream()
			.filter(soldier -> soldier.state == SoldierState.READY)
			.mapToDouble(soldier -> soldier.healthPart)
			.sum();
	}

	public static double fieldStrength(CivWorldState state, int kingdomId) {
		return state.military.armies.stream()
			.filter(army -> !army.garrison && army.kingdomId == kingdomId)
			.mapToDouble(VictoryChance::strength)
			.sum();
	}

	public static double alliedStrength(CivWorldState state, int kingdomId) {
		return state.kingdoms.stream()
			.filter(k -> k.id == kingdomId || Sides.relation(state, kingdomId, k.id) == Relation.ALLY)
			.mapToDouble(k -> fieldStrength(state, k.id))
			.sum();
	}

	public static double defence(CivWorldState state, Village target) {
		long guards = target.citizens.stream().filter(c -> c.job == Job.GUARD && c.livingAdult()).count();
		return guards + Kingdoms.of(state, target.id).map(owner -> alliedStrength(state, owner.id)).orElse(0.0);
	}
}
