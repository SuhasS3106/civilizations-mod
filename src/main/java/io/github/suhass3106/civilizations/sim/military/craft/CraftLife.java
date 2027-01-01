package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.march.March;
import io.github.suhass3106.civilizations.sim.military.march.Marches;
import io.github.suhass3106.civilizations.sim.military.type.Kinds;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class CraftLife {
	private static final double SMALLEST_MOVE = 0.01;
	private static final double ROPE = 1;

	private CraftLife() {
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long ticks) {
		for (Craft craft : List.copyOf(state.military.crafts)) {
			catalog.unit(craft.typeId).ifPresent(type -> step(state, catalog, craft, type, ticks));
		}
		Wrecks.cleanup(state, state.lastTick);
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog) {
		for (Craft craft : List.copyOf(state.military.crafts)) {
			catalog.unit(craft.typeId).ifPresent(type -> {
				CraftUpkeep.daily(state, type, craft);
				Repair.daily(state, type, craft);
				CraftReserve.daily(state, craft);
				CraftStones.refill(catalog, craft, type);
			});
		}
		Wrecks.cleanup(state, state.lastTick);
	}

	private static void step(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type, long ticks) {
		craft.care = craft.care.after(ticks);
		CraftParts.rest(craft, (int) ticks);
		CraftFuel.burn(type, craft, ticks);
		DebugCraft.supplyWhenParked(type, craft);
		if (craft.isAPost() || craft.mission != null || craft.stowed && state.rail.trains.stream()
				.anyMatch(train -> train.troops.filter(load -> load.vehicles().contains(craft.id)).isPresent())) {
			return;
		}
		craft.crew.values().removeIf(id -> Armies.soldier(state, id).isEmpty());
		Crew.moveUp(craft, type);
		Optional<Squad> squad = Crew.driver(craft, type).flatMap(id -> Armies.squadOf(state, id));
		Optional<Army> army = squad.flatMap(found -> Armies.ofSquad(state, found.id));
		if (!CraftParts.canMove(craft) && army.filter(a -> a.march != null).isPresent()) {
			Crew.leaveAll(craft);
		}
		boolean isShip = Voyages.isShip(type);
		March.Way way = army.filter(a -> a.march != null).map(a -> a.march.way()).orElse(March.Way.LAND);
		if (craft.homeShipId == null) {
			craft.stowed = !isShip && (way != March.Way.LAND || army.filter(Marches::inTheNether).isPresent()
				|| squad.filter(found -> found.aboard).isPresent());
		}
		boolean manoeuvres = isShip && craft.bodied && way == March.Way.SHIP && SeaBattles.isArmed(state, catalog, craft)
			&& SeaBattles.enemyOf(state, catalog, craft).isPresent();
		if (!craft.steered && !manoeuvres && (!isShip || way == March.Way.SHIP)) {
			followTheDriver(state, craft, type, ticks);
		}
		if (army.filter(a -> Battles.battleOf(state, a.id).isPresent()).isEmpty()) {
			Repair.field(state, type, craft, ticks);
		}
		Crew.fill(state, catalog, craft, type);
		Captures.step(state, catalog, craft, ticks);
	}

	private static void followTheDriver(CivWorldState state, Craft craft, UnitType type, long ticks) {
		Optional<Vec3d> driver = Crew.driver(craft, type).flatMap(id -> Armies.soldier(state, id))
			.map(soldier -> soldier.position);
		if (driver.isEmpty() || !CraftParts.canMove(craft)) {
			CraftParts.stop(craft);
			return;
		}
		Vec3d before = craft.motion.position();
		double way = driver.get().horizontalDistance(before);
		double yaw = way > SMALLEST_MOVE ? before.yawTo(driver.get()) : craft.motion.yaw();
		double behind = type.movement().kind().equals(Kinds.TOWED) && !craft.stowed ? type.body().length() / 2 + ROPE : 0;
		if (behind == 0) {
			craft.motion = new CraftMotion(driver.get(), yaw, 0, 0, way / ticks);
		} else if (way > behind) {
			Vec3d place = before.lerp(driver.get(), (way - behind) / way);
			craft.motion = new CraftMotion(place, yaw, 0, 0, (way - behind) / ticks);
		} else {
			CraftParts.stop(craft);
		}
	}
}
