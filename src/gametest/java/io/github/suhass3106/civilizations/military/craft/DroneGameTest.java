package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DroneLink;
import io.github.suhass3106.civilizations.sim.military.craft.Trigger;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class DroneGameTest {
	private static final String DRONE = "civilizations:drone";
	private static final Vec3 PLACE = new Vec3(4.5, 1, 4.5);

	private record Setup(CivServer civ, Craft craft, CraftBody body) {
	}

	private static Setup spawnDrone(GameTestHelper h, Vec3 at, int kingdomId) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		CivWorldState state = civ.state();
		CraftMotion start = new CraftMotion(new Vec3d(at.x, at.y, at.z), 0, 0, 0, 0);
		Craft craft = new Craft(state.military.newId(), "TestDrone", DRONE, kingdomId, start);
		CivilizationsMod.MILITARY.catalog().unit(DRONE).ifPresent(t -> {
			t.parts().forEach((k, v) -> craft.partHealth.put(k, v.health()));
			craft.fuel = t.supply().tank();
			craft.lightAmmunition = 60;
		});
		craft.charge = DroneLink.FULL;
		craft.startPlace = start.position();
		state.military.crafts.add(craft);
		civ.craftBodies().update(civ, h.getLevel());
		CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
		body.moveTo(start);
		TestCleanup.onFinish(h, () -> {
			DroneControl.operator(body).ifPresent(op -> RemoteView.end(op, RemoteView.End.LEFT));
			state.military.crafts.remove(craft);
			civ.craftBodies().update(civ, h.getLevel());
		});
		return new Setup(civ, craft, body);
	}

	@GameTest
	public void aRightClickStartsTheView(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		setup.body().interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		h.assertTrue(RemoteView.isOn(player), "right click started remote view");
		h.assertTrue(DroneControl.operator(setup.body()).filter(p -> p == player).isPresent(), "player is operator");
		h.succeed();
	}

	@GameTest
	public void nobodySitsOnADrone(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		setup.body().interact(player, InteractionHand.MAIN_HAND, Vec3.ZERO);
		h.assertTrue(setup.body().getPassengers().isEmpty(), "no passenger sits on drone");
		h.assertTrue(player.getVehicle() == null, "player is not riding drone");
		h.succeed();
	}

	@GameTest
	public void oneDroneForEachPlayer(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup first = spawnDrone(h, at, Craft.NO_KINGDOM);
		Setup second = spawnDrone(h, at.add(2, 0, 0), Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		h.assertTrue(DroneControl.start(player, first.body()), "first drone started");
		h.assertFalse(DroneControl.start(player, second.body()), "second drone refused");
		h.succeed();
	}

	@GameTest
	public void aPlayerOfADifferentKingdomIsRefused(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, 999);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		h.assertFalse(DroneControl.start(player, setup.body()), "different kingdom player refused");
		h.assertFalse(RemoteView.isOn(player), "remote view not started");
		h.succeed();
	}

	@GameTest
	public void theGunHitsAndUsesACartridge(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		player.setYRot(0);
		player.setXRot(0);
		h.assertTrue(DroneControl.start(player, setup.body()), "drone started");
		ArmorStand target = new ArmorStand(h.getLevel(), at.x, at.y, at.z + 8.0);
		h.getLevel().addFreshEntity(target);
		TestCleanup.onFinish(h, target::discard);
		int ammoBefore = setup.craft().lightAmmunition;
		boolean fired = CraftGuns.fire(player, setup.body().getId(), Trigger.HOLD);
		h.assertTrue(fired, "drone gun fired");
		h.assertTrue(setup.craft().lightAmmunition == ammoBefore - 1, "one cartridge used");
		h.succeed();
	}

	@GameTest
	public void theExplosionHasPowerTwoAndDestroysTheDrone(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		h.assertTrue(DroneControl.start(player, setup.body()), "drone started");
		h.assertTrue(DroneControl.DRONE_BLAST.power() == 2.0, "explosion power is two");
		h.assertTrue(DroneControl.explode(player), "drone exploded");
		h.assertTrue(setup.body().isRemoved(), "drone body removed");
		h.assertFalse(setup.civ().state().military.crafts.contains(setup.craft()), "drone craft removed");
		h.assertFalse(RemoteView.isOn(player), "remote view ended");
		h.succeed();
	}

	@GameTest
	public void withoutSignalItFallsAndExplodes(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		h.assertTrue(DroneControl.start(player, setup.body()), "drone started");
		setup.body().moveTo(new CraftMotion(new Vec3d(at.x, at.y + 12.0, at.z), 0, 0, 0, 0));
		player.setPos(at.x + 310.0, at.y, at.z);
		for (int i = 0; i < 40 && !setup.body().isRemoved(); i++) {
			DroneControl.tick(h.getLevel(), setup.civ(), setup.craft(), setup.body());
		}
		h.assertFalse(RemoteView.isOn(player), "signal lost ended view");
		h.assertTrue(setup.body().isRemoved(), "drone fell and exploded");
		h.succeed();
	}

	@GameTest
	public void withoutChargeItFalls(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		h.assertTrue(DroneControl.start(player, setup.body()), "drone started");
		setup.body().moveTo(new CraftMotion(new Vec3d(at.x, at.y + 12.0, at.z), 0, 0, 0, 0));
		setup.craft().charge = 1;
		DroneControl.tick(h.getLevel(), setup.civ(), setup.craft(), setup.body());
		h.assertFalse(RemoteView.isOn(player), "zero charge ended view");
		double yAfterLoss = setup.body().getY();
		for (int i = 0; i < 10; i++) {
			DroneControl.tick(h.getLevel(), setup.civ(), setup.craft(), setup.body());
		}
		h.assertTrue(setup.body().getY() < yAfterLoss, "drone falls without charge");
		h.succeed();
	}

	@GameTest
	public void anEmptyDroneChargesWhereItStands(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		setup.craft().charge = 0;
		setup.craft().startPlace = new Vec3d(at.x + 100, at.y, at.z);
		for (int i = 0; i < 200; i++) {
			DroneControl.tick(h.getLevel(), setup.civ(), setup.craft(), setup.body());
		}
		h.assertTrue(setup.craft().charge > 0, "the drone does not charge");
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		h.assertTrue(DroneControl.start(player, setup.body()), "the drone does not start again");
		h.succeed();
	}

	@GameTest(skyAccess = true)
	public void shiftBringsItBack(GameTestHelper h) {
		BlockPos.betweenClosed(0, 0, 0, 8, 0, 8).forEach(pos -> h.setBlock(pos, Blocks.STONE));
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		h.assertTrue(DroneControl.start(player, setup.body()), "drone started");
		setup.body().moveTo(new CraftMotion(new Vec3d(at.x - 3.0, at.y + 12.0, at.z), 0, 0, 0, 0));
		h.assertTrue(DroneControl.toggleReturn(player), "return toggled on");
		h.assertTrue(DroneControl.isReturning(player), "returning active");
		double before = setup.body().motion().position().subtract(setup.craft().startPlace).length();
		for (int i = 0; i < 15; i++) {
			DroneControl.tick(h.getLevel(), setup.civ(), setup.craft(), setup.body());
		}
		double after = setup.body().motion().position().subtract(setup.craft().startPlace).length();
		h.assertTrue(after < before - 1.0, "the drone was " + before + " from the start and is now " + after + " at "
			+ setup.body().motion().position() + " with start " + setup.craft().startPlace);
		h.succeed();
	}

	@GameTest
	public void shiftAgainCancels(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(at);
		h.assertTrue(DroneControl.start(player, setup.body()), "drone started");
		h.assertTrue(DroneControl.toggleReturn(player), "return toggled on");
		h.assertTrue(DroneControl.isReturning(player), "returning is on");
		h.assertTrue(DroneControl.toggleReturn(player), "return toggled off");
		h.assertFalse(DroneControl.isReturning(player), "returning cancelled");
		h.succeed();
	}

	@GameTest
	public void aDroneFromTheSkyCannotBeSteeredByAnOtherPlayer(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE).add(0, 12, 0);
		Setup setup = spawnDrone(h, at, Craft.NO_KINGDOM);
		ServerPlayer other = MockPlayers.make(h);
		other.setPos(at);
		h.assertFalse(DroneControl.start(other, setup.body()), "airborne drone refused");
		h.succeed();
	}
}
