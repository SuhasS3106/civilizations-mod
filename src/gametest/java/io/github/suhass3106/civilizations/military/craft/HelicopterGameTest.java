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
import io.github.suhass3106.civilizations.sim.military.news.Radio;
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

public final class HelicopterGameTest {
	private static final int HOME = 14101;
	private static final int PAD = 7;
	private static final int MAST = 8;
	private static final int FAR = 300;
	private static final double FLIES = 8;
	private static final double ON_THE_PAD = 0.1;
	private static final RunwayPlan PLAN = new RunwayPlan(new Vec3d(3, 0, 3), new Vec3d(3, 0, 3),
		List.of(new Vec3d(3, 0, 3)));

	private static final class Scene {
		private final CivServer civ;
		private final Village home;
		private final Village second;
		private final Craft drone;
		private double highest;

		private Scene(GameTestHelper h) {
			civ = CivServer.get(h.getLevel().getServer());
			CivWorldState state = civ.state();
			BlockPos base = h.absolutePos(new BlockPos(1, 1, 1));
			home = new Village(HOME, "Rotors", Positions.toPos(base), 1L);
			second = new Village(HOME + 1, "Seen", Positions.toPos(base.offset(0, 0, FAR)), 1L);
			Kingdom own = TestKingdoms.npc(state, home);
			state.villages.add(second);
			Kingdoms.addVillage(state, own, second);
			Pos origin = Positions.toPos(base);
			home.buildings.add(new Building(PAD, "civilizations:helicopter_pad", 1, origin, 0, Set.of(origin), 0, 0));
			home.buildingEffects.put(PAD, Effects.NONE.with(Works.airfield(PLAN)));
			home.buildings.add(new Building(MAST, Radio.MAST, 1, origin, 0, Set.of(origin), 0, 0));
			Citizen pilot = new Citizen(home.newId(), "Pilot", false, false);
			pilot.job = Job.STAFF;
			pilot.workplaceId = PAD;
			home.citizens.add(pilot);
			home.stockpile.add(Goods.FUEL, 200);
			String type = "civilizations:drone";
			drone = new Craft(state.military.newId(), type, type, own.id,
				CraftMotion.at(new Vec3d(base.getX() + 3.5, base.getY(), base.getZ() + 3.5), 0));
			drone.homeVillageId = HOME;
			state.military.crafts.add(drone);
			TestCleanup.onFinish(h, () -> {
				state.military.crafts.remove(drone);
				civ.craftBodies().update(civ, h.getLevel());
				TestKingdoms.remove(state, second);
				TestKingdoms.remove(state, home);
			});
		}

		private Missions.Result send(GameTestHelper h) {
			return Missions.give(civ.state(), CivilizationsMod.MILITARY.catalog(), drone, Mission.Kind.LOOK, second,
				h.getLevel().getGameTime());
		}

		private void watch() {
			civ.craftBodies().body(drone.id).ifPresent(body -> highest = Math.max(highest, body.getY()));
		}
	}

	@GameTest(environment = "civilizations:flight", maxTicks = 4000)
	public void droneTakesOffAndComesHomeWithoutARadio(GameTestHelper h) {
		Scene[] scene = new Scene[1];
		TestVillages.floor(h);
		h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h))
			.thenExecute(() -> scene[0] = new Scene(h))
			.thenWaitUntil(() -> h.assertTrue(scene[0].drone.bodied, "the drone has a body"))
			.thenExecute(() -> {
				Missions.Result result = scene[0].send(h);
				h.assertTrue(result == Missions.Result.GIVEN, "the mission is " + result);
			})
			.thenWaitUntil(() -> {
				scene[0].watch();
				h.assertTrue(scene[0].highest > scene[0].home.centre.y() + FLIES,
					"the body takes off, highest " + scene[0].highest + " " + scene[0].drone.motion);
			})
			.thenExecute(() -> scene[0].home.buildings.removeIf(building -> building.id() == MAST))
			.thenWaitUntil(() -> h.assertTrue(scene[0].drone.mission == null,
				"the drone lands, " + scene[0].drone.mission + " " + scene[0].drone.motion))
			.thenExecute(() -> {
				h.assertTrue(scene[0].civ.state().military.crafts.contains(scene[0].drone), "the drone is not lost");
				h.assertTrue(scene[0].drone.motion.position().y() - scene[0].home.centre.y() < ON_THE_PAD,
					"the drone stands on its pad " + scene[0].drone.motion);
			})
			.thenSucceed();
	}
}
