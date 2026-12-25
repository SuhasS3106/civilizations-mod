package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.TestVillages;
import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.construction.RunwayPlan;
import io.github.suhass3106.civilizations.sim.construction.Works;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;

public final class FlightGameTest {
	private static final int HOME = 14001;
	private static final int AIRFIELD = 7;
	private static final int FAR = 700;
	private static final RunwayPlan RUNWAY = new RunwayPlan(new Vec3d(0, 0, 0), new Vec3d(0, 0, 80),
		List.of(new Vec3d(3, 0, 3)));

	private static final class Scene {
		private final CivServer civ;
		private final Village home;
		private final Village second;
		private final Craft plane;
		private double highest;

		private Scene(GameTestHelper h) {
			civ = CivServer.get(h.getLevel().getServer());
			CivWorldState state = civ.state();
			BlockPos base = h.absolutePos(new BlockPos(2, 1, 1));
			home = new Village(HOME, "Pilots", Positions.toPos(base), 1L);
			second = new Village(HOME + 1, "Hungry", Positions.toPos(base.offset(0, 0, FAR)), 1L);
			Kingdom own = TestKingdoms.npc(state, home);
			state.villages.add(second);
			Kingdoms.addVillage(state, own, second);
			Pos origin = Positions.toPos(base);
			home.buildings.add(new Building(AIRFIELD, "civilizations:airfield", 1, origin, 0, Set.of(origin), 0, 0));
			home.buildingEffects.put(AIRFIELD, Effects.NONE.with(Works.airfield(RUNWAY)));
			Citizen pilot = new Citizen(home.newId(), "Pilot", false, false);
			pilot.job = Job.STAFF;
			pilot.workplaceId = AIRFIELD;
			home.citizens.add(pilot);
			home.stockpile.add(Goods.FUEL, 200);
			home.food = 100;
			String type = "civilizations:transport_plane";
			plane = new Craft(state.military.newId(), type, type, own.id,
				CraftMotion.at(new Vec3d(base.getX() + 3.5, base.getY(), base.getZ() + 3.5), 0));
			plane.homeVillageId = HOME;
			state.military.crafts.add(plane);
			TestCleanup.onFinish(h, () -> {
				state.military.crafts.remove(plane);
				civ.craftBodies().update(civ, h.getLevel());
				TestKingdoms.remove(state, second);
				TestKingdoms.remove(state, home);
			});
		}

		private Missions.Result send(GameTestHelper h) {
			return Missions.give(civ.state(), CivilizationsMod.MILITARY.catalog(), plane, Mission.Kind.TRANSPORT, second,
				h.getLevel().getGameTime());
		}

		private void watch() {
			civ.craftBodies().body(plane.id).ifPresent(body -> highest = Math.max(highest, body.getY()));
		}
	}

	@GameTest(environment = "civilizations:flight", maxTicks = 6000)
	public void transportPlaneTakesOffDeliversAndLands(GameTestHelper h) {
		Scene[] scene = new Scene[1];
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h))
			.thenExecute(() -> scene[0] = new Scene(h))
			.thenWaitUntil(() -> h.assertTrue(scene[0].plane.bodied, "the aircraft has a body"))
			.thenExecute(() -> {
				Missions.Result result = scene[0].send(h);
				h.assertTrue(result == Missions.Result.GIVEN, "the mission is " + result);
			})
			.thenWaitUntil(() -> {
				scene[0].watch();
				h.assertTrue(scene[0].highest > scene[0].home.centre.y() + 5,
					"the body takes off, highest " + scene[0].highest + " " + scene[0].plane.motion);
			})
			.thenWaitUntil(() -> h.assertTrue(scene[0].second.food >= 100,
				"the food arrives, " + scene[0].plane.mission + " " + scene[0].plane.motion))
			.thenWaitUntil(() -> h.assertTrue(scene[0].plane.mission == null,
				"the aircraft lands, bodied " + scene[0].plane.bodied + " clock " + scene[0].civ.state().lastTick + " game "
					+ h.getLevel().getGameTime() + " fuel " + scene[0].plane.fuel + " " + scene[0].plane.mission
					+ " " + scene[0].plane.motion))
			.thenExecute(() -> h.assertTrue(scene[0].civ.state().military.crafts.contains(scene[0].plane),
				"the aircraft is not lost"))
			.thenSucceed();
	}
}
