package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.Trigger;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class SteeredMissileGameTest {
	private static final String LAUNCHER = "civilizations:guided_missile";
	private static final String JET = "civilizations:jet_fighter";
	private static final Vec3 PLACE = new Vec3(4.5, 2, 4.5);

	private record Setup(CivServer civ, Craft craft, CraftBody body) {
	}

	private static Setup spawnCraft(GameTestHelper h, String unitId, Vec3 at) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		CivWorldState state = civ.state();
		CraftMotion start = new CraftMotion(new Vec3d(at.x, at.y, at.z), 0, 0, 0, 0);
		Craft craft = new Craft(state.military.newId(), "TestLauncher", unitId, Craft.NO_KINGDOM, start);
		CivilizationsMod.MILITARY.catalog().unit(unitId).ifPresent(t -> {
			t.parts().forEach((k, v) -> craft.partHealth.put(k, v.health()));
			craft.fuel = t.supply().tank();
			craft.heavyAmmunition = 20;
			craft.lightAmmunition = 60;
		});
		state.military.crafts.add(craft);
		civ.craftBodies().update(civ, h.getLevel());
		CraftBody body = civ.craftBodies().body(craft.id).orElseThrow();
		body.moveTo(start);
		TestCleanup.onFinish(h, () -> {
			state.military.crafts.remove(craft);
			civ.craftBodies().update(civ, h.getLevel());
		});
		return new Setup(civ, craft, body);
	}

	private static ServerPlayer board(GameTestHelper h, Setup setup) {
		ServerPlayer player = MockPlayers.make(h);
		player.setPos(setup.body().position());
		player.setYRot(0);
		player.setXRot(0);
		player.startRiding(setup.body(), true, true);
		TestCleanup.onFinish(h, () -> {
			MissileControl.missileOf(player).ifPresent(MissileProjectile::discard);
			RemoteView.end(player, RemoteView.End.LEFT);
		});
		return player;
	}

	@GameTest
	public void theLeftButtonStartsTheView(GameTestHelper h) {
		Setup setup = spawnCraft(h, LAUNCHER, h.absoluteVec(PLACE));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "left button fired missile");
		h.assertTrue(RemoteView.isOn(player), "remote view started");
		h.assertTrue(MissileControl.isSteering(player), "player steers missile");
		h.succeed();
	}

	@GameTest
	public void theRightButtonFollowsATarget(GameTestHelper h) {
		Setup setup = spawnCraft(h, LAUNCHER, h.absoluteVec(PLACE));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.SECOND), "right button fired missile");
		h.assertFalse(RemoteView.isOn(player), "right button does not start remote view");
		h.assertFalse(MissileControl.isSteering(player), "right button missile is not player-steered");
		h.succeed();
	}

	@GameTest
	public void itHitsWhereThePlayerSteers(GameTestHelper h) {
		Setup setup = spawnCraft(h, LAUNCHER, h.absoluteVec(PLACE).add(0, 12, 0));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "missile fired");
		MissileProjectile missile = MissileControl.missileOf(player).orElseThrow();
		double xBefore = missile.getX();
		MissileControl.steer(player, -90.0F, 0.0F, (byte) 0);
		for (int i = 0; i < 6 && !missile.isRemoved(); i++) {
			missile.tick();
		}
		h.assertTrue(missile.getX() > xBefore + 0.5, "missile turned toward steered direction");
		h.succeed();
	}

	@GameTest
	public void theViewLooksAlongTheNoseInEachTick(GameTestHelper h) {
		Setup setup = spawnCraft(h, LAUNCHER, h.absoluteVec(PLACE).add(0, 12, 0));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "missile fired");
		MissileProjectile missile = MissileControl.missileOf(player).orElseThrow();
		MissileControl.steer(player, -60.0F, -20.0F, (byte) 0);
		for (int i = 0; i < 5; i++) {
			missile.tick();
		}
		Vec3d nose = missile.steeredFlight().nose();
		Vec3 place = missile.position();
		for (int i = 0; i < 20; i++) {
			missile.followTheServer();
			Vec3 view = Vec3.directionFromRotation(missile.getXRot(), missile.getYRot());
			double away = view.distanceTo(new Vec3(nose.x(), nose.y(), nose.z()));
			h.assertTrue(away < 0.01, "the view is " + away + " away from the nose in tick " + i);
		}
		h.assertTrue(missile.position().equals(place), "the client moved the missile without the server");
		h.succeed();
	}

	@GameTest
	public void aDirectionThatIsNotANumberIsRefused(GameTestHelper h) {
		Setup setup = spawnCraft(h, LAUNCHER, h.absoluteVec(PLACE).add(0, 12, 0));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "missile fired");
		h.assertFalse(MissileControl.steer(player, Float.NaN, 0.0F, (byte) 0), "a yaw that is not a number");
		h.assertFalse(MissileControl.steer(player, 0.0F, Float.POSITIVE_INFINITY, (byte) 0), "a pitch without an end");
		h.succeed();
	}

	@GameTest
	public void theRightButtonOfAShipFiresOnlyItsMissile(GameTestHelper h) {
		Setup setup = spawnCraft(h, "civilizations:missile_destroyer", h.absoluteVec(PLACE).add(0, 12, 0));
		ServerPlayer player = board(h, setup);
		setup.body().seats().enter(player);
		int before = setup.craft().heavyAmmunition;
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.SECOND), "right button fired");
		WeaponType missile = CivilizationsMod.MILITARY.catalog().unit(setup.craft().typeId).orElseThrow().weapons().stream()
			.flatMap(id -> CivilizationsMod.MILITARY.catalog().weapon(id).stream())
			.filter(WeaponType::guided).findFirst().orElseThrow();
		h.assertValueEqual(before - setup.craft().heavyAmmunition, missile.ammunitionPerShot(), "ammunition of one missile");
		h.assertFalse(CraftGuns.fire(player, setup.body().getId(), Trigger.SECOND), "right button fired an other weapon");
		h.assertFalse(MissileControl.isSteering(player), "right button missile is not player-steered");
		h.succeed();
	}

	@GameTest
	public void itDoesNotTunnelThroughAWall(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE).add(0, 12, 0);
		Setup setup = spawnCraft(h, LAUNCHER, at);
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "missile fired");
		MissileProjectile missile = MissileControl.missileOf(player).orElseThrow();
		Vec3d nose = missile.steeredFlight().nose();
		Vec3 aim = missile.position().add(nose.x() * 14.0, nose.y() * 14.0, nose.z() * 14.0);
		int wallZ = (int) Math.floor(aim.z);
		int baseX = (int) Math.floor(aim.x);
		int baseY = (int) Math.floor(aim.y);
		for (int dx = -3; dx <= 3; dx++) {
			for (int dy = -3; dy <= 3; dy++) {
				h.getLevel().setBlockAndUpdate(new BlockPos(baseX + dx, baseY + dy, wallZ), Blocks.STONE.defaultBlockState());
			}
		}
		for (int i = 0; i < 10 && !missile.isRemoved(); i++) {
			missile.tick();
		}
		h.assertTrue(missile.isRemoved(), "missile hit thin wall without tunnelling");
		h.assertTrue(missile.getZ() <= wallZ + 1.5, "missile stopped at wall");
		h.succeed();
	}

	@GameTest
	public void theExplosionBreaksMoreThanFortyBlocks(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE).add(0, 12, 0);
		Setup setup = spawnCraft(h, LAUNCHER, at);
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "missile fired");
		MissileProjectile missile = MissileControl.missileOf(player).orElseThrow();
		Vec3d nose = missile.steeredFlight().nose();
		Vec3 aim = missile.position().add(nose.x() * 14.0, nose.y() * 14.0, nose.z() * 14.0);
		int cx = (int) Math.floor(aim.x);
		int cy = (int) Math.floor(aim.y);
		int cz = (int) Math.floor(aim.z);
		int placed = 0;
		for (int dx = -4; dx <= 4; dx++) {
			for (int dy = -4; dy <= 4; dy++) {
				for (int dz = 0; dz <= 6; dz++) {
					h.getLevel().setBlockAndUpdate(new BlockPos(cx + dx, cy + dy, cz + dz),
						Blocks.DIRT.defaultBlockState());
					placed++;
				}
			}
		}
		for (int i = 0; i < 10 && !missile.isRemoved(); i++) {
			missile.tick();
		}
		h.assertTrue(missile.isRemoved(), "missile hit dirt block");
		io.github.suhass3106.civilizations.military.siege.Blasts.flushForTest();
		int remaining = 0;
		for (int dx = -4; dx <= 4; dx++) {
			for (int dy = -4; dy <= 4; dy++) {
				for (int dz = 0; dz <= 6; dz++) {
					if (!h.getLevel().getBlockState(new BlockPos(cx + dx, cy + dy, cz + dz)).isAir()) {
						remaining++;
					}
				}
			}
		}
		int broken = placed - remaining;
		h.assertTrue(broken > 40 && broken <= 80, "broken=" + broken);
		h.succeed();
	}

	@GameTest
	public void itFallsWithoutFuel(GameTestHelper h) {
		Setup setup = spawnCraft(h, LAUNCHER, h.absoluteVec(PLACE).add(0, 20, 0));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "missile fired");
		MissileProjectile missile = MissileControl.missileOf(player).orElseThrow();
		missile.drainFuelForTest();
		double vyBefore = missile.steeredFlight().speed().y();
		missile.tick();
		h.assertTrue(missile.steeredFlight().speed().y() < vyBefore, "missile falls without fuel");
		h.succeed();
	}

	@GameTest
	public void damageToTheBodyEndsTheViewAndTheMissileFliesOn(GameTestHelper h) {
		Setup setup = spawnCraft(h, LAUNCHER, h.absoluteVec(PLACE).add(0, 12, 0));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "missile fired");
		MissileProjectile missile = MissileControl.missileOf(player).orElseThrow();
		RemoteView.end(player, RemoteView.End.DAMAGE);
		h.assertFalse(RemoteView.isOn(player), "view ended on damage");
		Vec3 before = missile.position();
		missile.tick();
		h.assertFalse(missile.isRemoved(), "missile still flies after view ends");
		h.assertTrue(missile.position().distanceTo(before) > 1.0, "missile moved forward");
		h.succeed();
	}

	@GameTest
	public void aSecondMissileIsRefusedDuringTheView(GameTestHelper h) {
		Setup setup = spawnCraft(h, LAUNCHER, h.absoluteVec(PLACE).add(0, 12, 0));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "first missile fired");
		h.assertFalse(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "second missile refused");
		h.succeed();
	}

	@GameTest
	public void aMissileOfAJetHasNoView(GameTestHelper h) {
		Setup setup = spawnCraft(h, JET, h.absoluteVec(PLACE).add(0, 15, 0));
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.SECOND), "jet fired missile");
		h.assertFalse(RemoteView.isOn(player), "jet missile has no remote view");
		h.succeed();
	}

	@GameTest
	public void itEndsAtOneThousandBlocks(GameTestHelper h) {
		Vec3 at = h.absoluteVec(PLACE).add(0, 20, 0);
		Setup setup = spawnCraft(h, LAUNCHER, at);
		ServerPlayer player = board(h, setup);
		h.assertTrue(CraftGuns.fire(player, setup.body().getId(), Trigger.CLICK), "missile fired");
		MissileProjectile missile = MissileControl.missileOf(player).orElseThrow();
		missile.setPos(at.x, at.y, at.z + 1005.0);
		missile.tick();
		h.assertTrue(missile.isRemoved(), "missile ended past 1000 blocks");
		h.assertFalse(RemoteView.isOn(player), "remote view ended past 1000 blocks");
		h.succeed();
	}
}
