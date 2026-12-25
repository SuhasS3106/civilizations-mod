package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import java.util.List;
import java.util.stream.Stream;

public record KnownBattlefield(double own, double enemy, double shooters, boolean enemyAdvances) {
	public static KnownBattlefield of(CivWorldState state, Battle battle, Army army, MilitaryCatalog catalog) {
		List<Squad> friends = battle.sides.stream().filter(side -> side.armyIds().contains(army.id))
			.flatMap(side -> squads(state, side)).toList();
		List<Squad> visible = battle.sides.stream().filter(side -> !side.armyIds().contains(army.id))
			.flatMap(side -> squads(state, side).filter(squad -> !side.reserveSquadIds().contains(squad.id)))
			.toList();
		double own = strength(friends);
		double shooting = strength(friends.stream().filter(squad -> Groups.shoots(catalog, squad)).toList());
		return new KnownBattlefield(own, strength(visible), own <= 0 ? 0 : shooting / own,
			visible.stream().anyMatch(KnownBattlefield::advances));
	}

	public double chance() {
		return VictoryChance.of(own, enemy);
	}

	private static Stream<Squad> squads(CivWorldState state, BattleSide side) {
		return state.military.armies.stream().filter(army -> side.armyIds().contains(army.id))
			.flatMap(army -> army.squads.stream());
	}

	private static double strength(List<Squad> squads) {
		return squads.stream().mapToDouble(VictoryChance::strength).sum();
	}

	private static boolean advances(Squad squad) {
		return !squad.broken() && squad.order.type().equals(Order.ATTACK);
	}
}
