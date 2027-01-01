package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Sides;
import io.github.suhass3106.civilizations.sim.military.Sides.Relation;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierState;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.stream.Stream;

public final class Captures {
	public static final long CAPTURE_TICKS = 200;
	public static final double CAPTURE_DISTANCE = 4;

	private Captures() {
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, Craft craft, long ticks) {
		OptionalInt enemy = craft.crew.isEmpty() ? enemyAlone(state, craft) : OptionalInt.empty();
		if (enemy.isEmpty()) {
			craft.capture = null;
			return;
		}
		int kingdomId = enemy.getAsInt();
		long before = craft.capture != null && craft.capture.kingdomId() == kingdomId ? craft.capture.ticks() : 0;
		craft.capture = new CraftCapture(kingdomId, before + ticks);
		if (craft.capture.ticks() >= CAPTURE_TICKS) {
			take(state, catalog, craft, kingdomId);
		}
	}

	public static void takeParked(CivWorldState state, Village village, int loserId, int winnerId) {
		state.military.crafts.stream()
			.filter(craft -> craft.kingdomId == loserId && Objects.equals(craft.homeVillageId, village.id))
			.filter(craft -> craft.crew.isEmpty()
				&& village.distanceTo(craft.motion.position()) <= village.buildRadius)
			.forEach(craft -> {
				Crew.unlink(state, craft);
				craft.kingdomId = winnerId;
				craft.capture = null;
			});
	}

	private static OptionalInt enemyAlone(CivWorldState state, Craft craft) {
		List<Army> near = state.military.armies.stream()
			.filter(army -> soldiersNear(army, craft).findAny().isPresent())
			.toList();
		boolean guarded = near.stream().map(army -> Sides.relation(state, craft.kingdomId, army.kingdomId))
			.anyMatch(relation -> relation == Relation.SELF || relation == Relation.ALLY);
		return guarded ? OptionalInt.empty() : near.stream().mapToInt(army -> army.kingdomId)
			.filter(id -> Sides.relation(state, craft.kingdomId, id) == Relation.ENEMY)
			.min();
	}

	private static Stream<Soldier> soldiersNear(Army army, Craft craft) {
		return army.squads.stream().flatMap(squad -> squad.members.stream())
			.filter(soldier -> soldier.state == SoldierState.READY || soldier.state == SoldierState.WOUNDED)
			.filter(soldier -> Crew.isNear(craft, soldier, CAPTURE_DISTANCE));
	}

	private static void take(CivWorldState state, MilitaryCatalog catalog, Craft craft, int kingdomId) {
		Crew.unlink(state, craft);
		craft.kingdomId = kingdomId;
		craft.homeVillageId = null;
		craft.capture = null;
		if (craft.care.inReserve()) {
			craft.care = craft.care.wake();
		}
		int needed = catalog.unit(craft.typeId).map(UnitType::crew).map(UnitType.Crew::minimum).orElse(0);
		state.military.armies.stream()
			.filter(army -> army.kingdomId == kingdomId && !army.garrison)
			.flatMap(army -> soldiersNear(army, craft))
			.sorted(Comparator.comparingDouble(soldier ->
				craft.motion.position().horizontalDistance(soldier.position)))
			.takeWhile(soldier -> craft.crew.size() < needed)
			.forEach(soldier -> Crew.board(state, catalog, craft.id, soldier.id));
	}
}
