package io.github.suhass3106.civilizations.sim.military.news;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Morale;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

public final class SquadSight {
	public static final int ROUNDED_TO = 5;
	public static final double SCOUT_DISTANCE = 96;
	private static final double SCOUT_FACTOR = 2;

	public record Statistics(String unitId, int size, boolean exact, Morale.State state, Relation relation) {
	}

	private SquadSight() {
	}

	public static Optional<Statistics> of(CivWorldState state, MilitaryCatalog catalog, OptionalInt viewer,
			SoldierId seen) {
		return Armies.squadOf(state, seen).flatMap(squad -> Armies.ofSquad(state, squad.id)
			.map(army -> statistics(state, catalog, viewer, army, squad)));
	}

	private static Statistics statistics(CivWorldState state, MilitaryCatalog catalog, OptionalInt viewer, Army army,
			Squad squad) {
		Relation relation = viewer.isEmpty() ? Relation.NEUTRAL
			: Sides.relation(state, viewer.getAsInt(), army.kingdomId);
		boolean exact = relation == Relation.SELF
			|| viewer.isPresent() && scoutIsNear(state, catalog, viewer.getAsInt(), squad);
		int size = (int) squad.members.stream().filter(SquadSight::stands).count();
		Morale.State morale = squad.broken() ? Morale.State.BROKEN : Morale.state(squad.morale);
		return new Statistics(squad.unitId, exact ? size : rounded(size), exact, morale, relation);
	}

	private static int rounded(int size) {
		return Math.max(1, (int) Math.round((double) size / ROUNDED_TO)) * ROUNDED_TO;
	}

	private static boolean stands(Soldier soldier) {
		return soldier.state != SoldierState.DEAD && soldier.state != SoldierState.MISSING;
	}

	private static boolean scoutIsNear(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Squad seen) {
		Optional<Vec3d> place = Battles.middle(seen.members);
		return place.isPresent() && (soldierIsNear(state, catalog, kingdomId, place.get())
			|| state.military.crafts.stream().anyMatch(craft -> craft.kingdomId == kingdomId
				&& Missions.isFlying(craft) && sees(catalog, craft, place.get())));
	}

	private static boolean sees(MilitaryCatalog catalog, Craft craft, Vec3d place) {
		double factor = catalog.unit(craft.typeId).map(UnitType::sightFactor).orElse(1.0);
		return factor > 1 && craft.motion.position().subtract(place).horizontalLength()
			<= SCOUT_DISTANCE * Math.max(1, factor / SCOUT_FACTOR);
	}

	public static List<Vec3d> spotters(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Vec3d place) {
		return state.military.crafts.stream()
			.filter(craft -> craft.kingdomId == kingdomId && Missions.isFlying(craft) && sees(catalog, craft, place))
			.filter(craft -> catalog.unit(craft.typeId).filter(UnitType::spotsForGuns).isPresent())
			.map(craft -> craft.motion.position()).toList();
	}

	private static boolean soldierIsNear(CivWorldState state, MilitaryCatalog catalog, int kingdomId, Vec3d place) {
		return state.military.armies.stream()
			.filter(army -> army.kingdomId == kingdomId)
			.flatMap(army -> army.squads.stream())
			.filter(squad -> catalog.unit(squad.unitId).map(UnitType::sightFactor).orElse(1.0) > 1)
			.flatMap(squad -> squad.members.stream())
			.filter(SquadSight::stands)
			.anyMatch(scout -> scout.position.subtract(place).horizontalLength() <= SCOUT_DISTANCE);
	}
}
