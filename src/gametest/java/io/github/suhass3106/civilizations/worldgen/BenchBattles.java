package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.command.ArmyCommands;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;

final class BenchBattles {
	private static final int KINGDOMS_FOR_EACH_BATTLE = 4;
	private static final int SOLDIERS = 60;
	private static final String UNIT = "civilizations:swordsman";

	private int started;

	int started() {
		return started;
	}

	void keepRunning(CivWorldState state) {
		List<Kingdom> kingdoms = List.copyOf(state.kingdoms);
		int wanted = kingdoms.size() / KINGDOMS_FOR_EACH_BATTLE;
		while (state.military.battles.size() < wanted) {
			int first = started++ * 2 % (kingdoms.size() - 1);
			start(state, kingdoms.get(first), kingdoms.get(first + 1));
		}
	}

	private static void start(CivWorldState state, Kingdom attacker, Kingdom defender) {
		UnitType unit = CivilizationsMod.MILITARY.catalog().unit(UNIT).orElseThrow();
		List.copyOf(state.military.armies).stream()
			.filter(army -> army.kingdomId == attacker.id || army.kingdomId == defender.id)
			.forEach(army -> Armies.disband(state, army.id));
		Pos centre = Villages.byId(state, defender.capitalId).orElseThrow().centre;
		Vec3d place = new Vec3d(centre.x(), centre.y(), centre.z());
		Army first = ArmyCommands.spawn(state, attacker, unit, SOLDIERS, place);
		Army second = ArmyCommands.spawn(state, defender, unit, SOLDIERS, place);
		ArmyCommands.startBattle(state, first, second, place);
	}
}
