package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.air.Hangar;
import io.github.suhass3106.civilizations.sim.military.air.Manoeuvre;
import io.github.suhass3106.civilizations.sim.military.air.Mission.Kind;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

public final class CarrierMissionGameTest {
	@GameTest(maxTicks = 80)
	public void aMissionLaunchesFromACarrier(GameTestHelper helper) {
		CivServer civ = CivServer.get(helper.getLevel().getServer());
		CivWorldState state = civ.state();
		Vec3 at = helper.absoluteVec(new Vec3(4.5, 4, 4.5));

		Kingdom own = new Kingdom(9001);
		Kingdom enemy = new Kingdom(9002);
		state.kingdoms.add(own);
		state.kingdoms.add(enemy);
		Village enemyTown = new Village(9003, "EnemyTown",
			new Pos((int) at.x + 80, (int) at.y, (int) at.z + 80), 64);
		enemy.villageIds.add(enemyTown.id);
		enemy.capitalId = enemyTown.id;
		state.villages.add(enemyTown);
		Wars.declare(state, own, enemy, "test", 0);

		Craft ship = new Craft(state.military.newId(), "Carrier", "civilizations:aircraft_carrier", own.id,
			CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
		ship.crew.put("driver", new SoldierId(1, 1));
		ship.fuel = 500;
		ship.lightAmmunition = 200;
		ship.heavyAmmunition = 100;
		state.military.crafts.add(ship);

		Craft fighter = new Craft(state.military.newId(), "Fighter", "civilizations:fighter", own.id,
			CraftMotion.at(new Vec3d(at.x, at.y + 5.5, at.z), 0));
		state.military.crafts.add(fighter);
		Hangar.of(state, CivilizationsMod.MILITARY.catalog(), ship).store(fighter);

		Missions.Result result = Missions.give(state, CivilizationsMod.MILITARY.catalog(), fighter, Kind.PATROL,
			enemyTown, helper.getLevel().getGameTime());
		helper.assertTrue(result == Missions.Result.GIVEN,
			Component.literal("Expected GIVEN, got " + result));
		helper.assertTrue(fighter.mission != null && fighter.mission.shipId().equals(Optional.of(ship.id)),
			Component.literal("Expected mission bound to carrier"));

		Missions.step(state, CivilizationsMod.MILITARY.catalog(), 20);
		helper.assertTrue(fighter.mission.manoeuvre() == Manoeuvre.TAKE_OFF,
			Component.literal("Expected TAKE_OFF, got " + fighter.mission.manoeuvre()));

		state.military.crafts.remove(fighter);
		state.military.crafts.remove(ship);
		state.villages.remove(enemyTown);
		state.kingdoms.remove(own);
		state.kingdoms.remove(enemy);
		helper.succeed();
	}
}
