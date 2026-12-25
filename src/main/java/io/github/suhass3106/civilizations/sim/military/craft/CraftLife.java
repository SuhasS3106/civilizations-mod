package io.github.suhass3106.civilizations.sim.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.battle.Battles;
import io.github.suhass3106.civilizations.sim.military.mind.Formations;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Optional;

public final class CraftLife {
	private static final double SMALLEST_MOVE = 0.01;

	private CraftLife() {
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long ticks) {
		for (Craft craft : List.copyOf(state.military.crafts)) {
			catalog.unit(craft.typeId).ifPresent(type -> step(state, catalog, craft, type, ticks));
		}
	}

	public static void daily(CivWorldState state, MilitaryCatalog catalog) {
		for (Craft craft : List.copyOf(state.military.crafts)) {
			catalog.unit(craft.typeId).ifPresent(type -> {
				CraftUpkeep.daily(state, type, craft);
				Repair.daily(state, type, craft);
				CraftReserve.daily(state, craft);
			});
		}
	}

	private static void step(CivWorldState state, MilitaryCatalog catalog, Craft craft, UnitType type, long ticks) {
		craft.care = craft.care.after(ticks);
		CraftParts.rest(craft, (int) ticks);
		craft.crew.values().removeIf(id -> Armies.soldier(state, id).isEmpty());
		Crew.moveUp(craft, type);
		Optional<Army> army = Crew.driver(craft, type).flatMap(id -> Armies.squadOf(state, id))
			.flatMap(squad -> Armies.ofSquad(state, squad.id));
		if (!CraftParts.canMove(craft) && army.filter(a -> a.march != null).isPresent()) {
			Crew.leaveAll(craft);
		}
		followTheDriver(state, craft, type, ticks);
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
		double way = driver.get().subtract(before).horizontalLength();
		double yaw = way > SMALLEST_MOVE ? Formations.yaw(before, driver.get()) : craft.motion.yaw();
		craft.motion = new CraftMotion(driver.get(), yaw, 0, 0, way / ticks);
	}
}
