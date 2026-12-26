package io.github.suhass3106.civilizations.sim.military.air;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftControl;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.MotionGround;
import io.github.suhass3106.civilizations.sim.military.craft.TetherMovement;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import java.util.List;
import java.util.Objects;

public final class TetherFlight {
	private static final double STRAIGHT = 90;
	private static final double NEARLY = 0.95;

	private TetherFlight() {
	}

	static boolean isTethered(UnitType type) {
		return CraftKind.of(type.movement().kind()) == CraftKind.TETHER;
	}

	static Manoeuvre next(Manoeuvre now, CraftMotion motion, MotionGround ground) {
		return switch (now) {
			case TAKE_OFF -> Manoeuvre.CLIMB;
			case CLIMB -> height(motion, ground) >= TetherMovement.ROPE * NEARLY ? Manoeuvre.CRUISE : now;
			case ATTACK_RUN, TURN_AWAY -> Manoeuvre.CRUISE;
			case RETURN, APPROACH -> Manoeuvre.LAND;
			case WAIT, CRUISE, LAND -> now;
		};
	}

	static CraftControl steer(Manoeuvre now, CraftMotion motion) {
		double pitch = switch (now) {
			case WAIT -> 0;
			case RETURN, APPROACH, LAND -> STRAIGHT;
			case TAKE_OFF, CLIMB, CRUISE, ATTACK_RUN, TURN_AWAY -> -STRAIGHT;
		};
		return new CraftControl(0, 0, motion.yaw(), pitch, true);
	}

	public static void step(CivWorldState state, MilitaryCatalog catalog, long tick) {
		if (state.military.storm || state.military.wars.isEmpty()) {
			return;
		}
		for (Craft craft : List.copyOf(state.military.crafts)) {
			if (craft.mission == null && craft.homeVillageId != null
					&& catalog.unit(craft.typeId).filter(TetherFlight::isTethered).isPresent()
					&& isAtWar(state, craft) && !isAnotherUp(state, catalog, craft)) {
				Villages.byId(state, craft.homeVillageId).ifPresent(home ->
					Missions.give(state, catalog, craft, Mission.Kind.LOOK, home, tick));
			}
		}
	}

	static boolean comesDown(CivWorldState state, Craft craft) {
		return state.military.storm || !isAtWar(state, craft);
	}

	private static boolean isAtWar(CivWorldState state, Craft craft) {
		return state.military.wars.stream().anyMatch(war -> war.attackers.contains(craft.kingdomId)
			|| war.defenders.contains(craft.kingdomId));
	}

	private static boolean isAnotherUp(CivWorldState state, MilitaryCatalog catalog, Craft craft) {
		return state.military.crafts.stream().anyMatch(other -> other != craft && other.mission != null
			&& Objects.equals(other.homeVillageId, craft.homeVillageId)
			&& catalog.unit(other.typeId).filter(TetherFlight::isTethered).isPresent());
	}

	private static double height(CraftMotion motion, MotionGround ground) {
		return motion.position().y() - ground.height(motion.position().x(), motion.position().z());
	}
}
