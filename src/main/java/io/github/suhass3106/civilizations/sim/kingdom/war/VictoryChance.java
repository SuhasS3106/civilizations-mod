package io.github.suhass3106.civilizations.sim.kingdom.war;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public final class VictoryChance {
	private VictoryChance() {
	}

	public static double of(double own, double enemy) {
		return own <= 0 ? 0 : own * own / (own * own + enemy * enemy);
	}

	public static double strength(CivWorldState state, MilitaryCatalog catalog, Army army) {
		return strength(state, catalog, army.squads, craft -> true);
	}

	public static double strength(CivWorldState state, MilitaryCatalog catalog, Collection<Squad> squads,
			Predicate<Craft> known) {
		List<Squad> able = squads.stream().filter(VictoryChance::canFight).toList();
		Set<Integer> craftIds = able.stream().flatMap(squad -> squad.crafts.stream()).collect(Collectors.toSet());
		double crafts = craftIds.isEmpty() ? 0 : state.military.crafts.stream()
			.filter(craft -> craftIds.contains(craft.id) && known.test(craft))
			.mapToDouble(craft -> value(catalog, craft)).sum();
		return crafts + able.stream().flatMap(squad -> squad.members.stream())
			.mapToDouble(soldier -> value(catalog, soldier)).sum();
	}

	public static boolean canFight(Squad squad) {
		return !squad.inactive && !squad.broken()
			&& squad.members.stream().anyMatch(soldier -> soldier.state == SoldierState.READY);
	}

	public static double value(MilitaryCatalog catalog, Soldier soldier) {
		if (soldier.state != SoldierState.READY) {
			return 0;
		}
		return soldier.healthPart * catalog.unit(soldier.unitId).filter(type -> !type.isCraft())
			.map(UnitType::countsAs).orElse(1.0);
	}

	public static double value(MilitaryCatalog catalog, Craft craft) {
		return catalog.unit(craft.typeId)
			.filter(type -> !craft.crew.isEmpty() && craft.crew.size() >= type.crew().minimum())
			.map(type -> type.countsAs() * CraftParts.health(craft, CraftParts.body(type))).orElse(0.0);
	}

	public static double fieldStrength(CivWorldState state, MilitaryCatalog catalog, int kingdomId) {
		return state.military.armies.stream()
			.filter(army -> !army.garrison && army.kingdomId == kingdomId)
			.mapToDouble(army -> strength(state, catalog, army))
			.sum();
	}

	public static long readySoldiers(CivWorldState state, int kingdomId) {
		return state.military.armies.stream()
			.filter(army -> !army.garrison && army.kingdomId == kingdomId)
			.flatMap(army -> army.squads.stream()).filter(VictoryChance::canFight)
			.flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.state == SoldierState.READY).count();
	}

	public static double alliedStrength(CivWorldState state, MilitaryCatalog catalog, int kingdomId) {
		return state.kingdoms.stream()
			.filter(k -> k.id == kingdomId || Sides.relation(state, kingdomId, k.id) == Relation.ALLY)
			.mapToDouble(k -> fieldStrength(state, catalog, k.id))
			.sum();
	}

	public static double defence(CivWorldState state, MilitaryCatalog catalog, Village target) {
		long guards = target.citizens.stream().filter(c -> c.job == Job.GUARD && c.livingAdult()).count();
		return guards + Kingdoms.of(state, target.id).map(owner -> alliedStrength(state, catalog, owner.id)).orElse(0.0);
	}
}
