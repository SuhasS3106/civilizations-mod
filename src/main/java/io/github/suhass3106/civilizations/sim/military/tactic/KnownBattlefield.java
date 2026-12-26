package io.github.suhass3106.civilizations.sim.military.tactic;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.VictoryChance;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Battle;
import io.github.suhass3106.civilizations.sim.military.BattleSide;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.craft.SeaSight;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

public record KnownBattlefield(double own, double enemy, double shooters, boolean enemyAdvances) {
	public static KnownBattlefield of(CivWorldState state, Battle battle, Army army, MilitaryCatalog catalog) {
		List<Squad> friends = battle.sides.stream().filter(side -> side.armyIds().contains(army.id))
			.flatMap(side -> squads(state, side)).toList();
		List<Squad> visible = battle.sides.stream().filter(side -> !side.armyIds().contains(army.id))
			.flatMap(side -> squads(state, side).filter(squad -> !side.reserveSquadIds().contains(squad.id)))
			.toList();
		return of(state, catalog, army.kingdomId, friends, visible);
	}

	public static KnownBattlefield near(CivWorldState state, Army army, MilitaryCatalog catalog) {
		Optional<Vec3d> eye = place(army);
		List<Squad> visible = state.military.armies.stream()
			.filter(other -> Wars.atWar(state, army.kingdomId, other.kingdomId))
			.filter(other -> eye.isPresent() && place(other)
				.filter(place -> place.subtract(eye.get()).horizontalLength() <= ShoreThreats.SIGHT).isPresent())
			.flatMap(other -> other.squads.stream()).toList();
		return of(state, catalog, army.kingdomId, army.squads, visible);
	}

	private static Optional<Vec3d> place(Army army) {
		return Battles.middle(army.squads.stream().flatMap(squad -> squad.members.stream()).toList());
	}

	private static KnownBattlefield of(CivWorldState state, MilitaryCatalog catalog, int kingdomId, List<Squad> friends,
			List<Squad> visible) {
		Predicate<Craft> known = craft -> SeaSight.sees(state, catalog, kingdomId, craft);
		double own = VictoryChance.strength(state, catalog, friends, known);
		double shooting = VictoryChance.strength(state, catalog,
			friends.stream().filter(squad -> Groups.shoots(catalog, squad)).toList(), known);
		return new KnownBattlefield(own, VictoryChance.strength(state, catalog, visible, known), own <= 0 ? 0 : shooting / own,
			visible.stream().anyMatch(KnownBattlefield::advances));
	}

	public double chance() {
		return VictoryChance.of(own, enemy);
	}

	private static Stream<Squad> squads(CivWorldState state, BattleSide side) {
		return state.military.armies.stream().filter(army -> side.armyIds().contains(army.id))
			.flatMap(army -> army.squads.stream());
	}

	static boolean advances(Squad squad) {
		return !squad.broken() && squad.order.type().equals(Order.ATTACK);
	}
}
