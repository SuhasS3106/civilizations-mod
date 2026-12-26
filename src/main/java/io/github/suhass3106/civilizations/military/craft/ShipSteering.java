package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.battle.SeaBattles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftView;
import io.github.suhass3106.civilizations.sim.military.craft.GunSide;
import io.github.suhass3106.civilizations.sim.military.craft.SeaFight;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.Optional;
import java.util.function.Function;

final class ShipSteering {
	private static final String BEST_RANGE = "best_range";

	private ShipSteering() {
	}

	static boolean steer(CivWorldState state, Craft ship, CraftBody body, CraftGuns guns,
			Function<Craft, Vec3d> shownPlace, long now) {
		Optional<UnitType> type = CivilizationsMod.MILITARY.catalog().unit(ship.typeId);
		double bestRange = type.map(unit -> unit.ai().parameters().getOrDefault(BEST_RANGE, 0.0)).orElse(0.0);
		if (bestRange <= 0 || state.military.wars.isEmpty()
				|| !SeaBattles.isArmed(state, CivilizationsMod.MILITARY.catalog(), ship)) {
			return false;
		}
		double reach = SeaBattles.reach(CivilizationsMod.MILITARY.catalog(), ship);
		Optional<Vec3d> enemy = SeaBattles.enemyOf(state, CivilizationsMod.MILITARY.catalog(), ship).map(shownPlace)
			.filter(place -> place.subtract(body.motion().position()).horizontalLength() <= reach);
		enemy.ifPresent(place -> {
			CraftView own = new CraftView(body.motion().position(), body.motion().yaw(),
				guns.isSideLoaded(ship, GunSide.LEFT, now), guns.isSideLoaded(ship, GunSide.RIGHT, now));
			SeaFight.Course course = SeaFight.course(own, CraftView.target(place), bestRange);
			body.moveTo(body.movement().step(body.motion(), SeaFight.steer(body.motion(), course), body.profile(),
				body.ground()));
			ship.motion = body.motion();
			ship.crew.values().forEach(id -> Armies.soldier(state, id)
				.ifPresent(soldier -> soldier.position = ship.motion.position()));
		});
		return enemy.isPresent();
	}
}
