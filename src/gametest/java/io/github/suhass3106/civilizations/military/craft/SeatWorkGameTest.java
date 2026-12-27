package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Order;
import io.github.suhass3106.civilizations.sim.military.OrderTarget;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Squad;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.sim.military.craft.SeatPlan;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

public final class SeatWorkGameTest {
	private static final String BATTLE_TANK = "civilizations:battle_tank";
	private static final String BOMBER = "civilizations:bomber";
	private static final Vec3 PLACE = new Vec3(4.5, 1, 4.5);
	private static final int STEPS = 30;

	private record Setup(CivServer civ, Craft craft, CraftBody body, Army army, SoldierId soldier) {
	}

	private static Setup spawnCrewCraft(GameTestHelper h, String typeId, Vec3 at, double speed, Order order) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		CivWorldState state = civ.state();
		int armyId = state.military.newId();
		int squadId = state.military.newId();
		Army army = new Army(armyId, Craft.NO_KINGDOM, "Test");
		Squad squad = new Squad(squadId, typeId, order);
		SoldierId soldierId = new SoldierId(squadId, 1);
		Soldier soldier = new Soldier(soldierId, typeId);
		soldier.position = new Vec3d(at.x, at.y, at.z);
		squad.members.add(soldier);
		army.squads.add(squad);
		state.military.armies.add(army);
		CraftMotion start = new CraftMotion(new Vec3d(at.x, at.y, at.z), 0, 0, 0, speed);
		Craft craft = new Craft(state.military.newId(), "TestCraft", typeId, Craft.NO_KINGDOM, start);
		CivilizationsMod.MILITARY.catalog().unit(typeId).ifPresent(t -> {
			t.parts().forEach((k, v) -> craft.partHealth.put(k, v.health()));
			craft.fuel = t.supply().tank();
		});
		craft.crew.put(Crew.GUNNER, soldierId);
		state.military.crafts.add(craft);
		civ.craftBodies().update(civ, h.getLevel());
		CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
		body.moveTo(start);
		TestCleanup.onFinish(h, () -> {
			state.military.crafts.remove(craft);
			state.military.armies.remove(army);
			civ.craftBodies().update(civ, h.getLevel());
		});
		return new Setup(civ, craft, body, army, soldierId);
	}

	private static ServerPlayer boardAndSwitchToGunner(GameTestHelper h, Setup setup) {
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(setup.body().position());
		TestCleanup.onFinish(h, player::stopRiding);
		setup.body().interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		SeatPlan.Change change = setup.body().seats().plan(setup.civ().state()).move(player.getUUID(), Crew.GUNNER);
		setup.body().seats().apply(setup.civ().state(), change);
		return player;
	}

	@GameTest
	public void theVehicleKeepsItsOrder(GameTestHelper h) {
		Vec3 at = h.absoluteVec(new Vec3(2.5, 1, 1.5));
		Vec3d goal = new Vec3d(at.x, at.y, at.z + 5);
		Order order = Order.of(Order.MOVE, new OrderTarget.Place(goal), null, 0);
		Setup setup = spawnCrewCraft(h, BATTLE_TANK, at, 0, order);
		boardAndSwitchToGunner(h, setup);
		double before = goal.subtract(setup.body().motion().position()).horizontalLength();
		for (int i = 0; i < STEPS; i++) {
			setup.civ().craftBodies().tick(h.getLevel().getServer(), setup.civ());
		}
		double after = goal.subtract(setup.body().motion().position()).horizontalLength();
		h.assertTrue(after < before - 0.5, "vehicle moved toward order target: before=" + before + " after=" + after + " speed=" + setup.body().motion().speed() + " crew=" + setup.craft().crew);
		h.succeed();
	}

	@GameTest
	public void withoutAnOrderItStops(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Order hold = Order.of(Order.HOLD, new OrderTarget.Place(new Vec3d(at.x, at.y, at.z)), null, 0);
		Setup setup = spawnCrewCraft(h, BATTLE_TANK, at, 0.3, hold);
		boardAndSwitchToGunner(h, setup);
		for (int i = 0; i < STEPS; i++) {
			setup.civ().craftBodies().tick(h.getLevel().getServer(), setup.civ());
		}
		h.assertTrue(Math.abs(setup.body().motion().speed()) < 0.05, "vehicle stopped without order");
		h.succeed();
	}

	@GameTest
	public void withoutAnOrderItCircles(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE).add(0, 60, 0);
		Order hold = Order.of(Order.HOLD, new OrderTarget.Place(new Vec3d(at.x, at.y, at.z)), null, 0);
		Setup setup = spawnCrewCraft(h, BOMBER, at, 1.2, hold);
		boardAndSwitchToGunner(h, setup);
		double startYaw = setup.body().motion().yaw();
		for (int i = 0; i < STEPS; i++) {
			setup.civ().craftBodies().tick(h.getLevel().getServer(), setup.civ());
		}
		h.assertFalse(setup.body().fliesEmpty(), "aircraft does not fall empty");
		h.assertTrue(setup.body().motion().position().y() > at.y - 10, "aircraft stays airborne");
		h.assertTrue(Math.abs(setup.body().motion().yaw() - startYaw) > 1, "aircraft turns in a circle");
		h.succeed();
	}
}
