package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.GunCrew.Shell;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.craft.GunAim;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.TestCleanup;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class BarrelFireGameTest {
	private static final int LONG_TURN = 90;
	private static final double SAME_PLACE = 1.5;

	private static final class Crewed {
		final GameTestHelper h;
		final CivServer civ;
		final Craft craft;
		final ServerPlayer player;
		CraftBody body;

		Crewed(GameTestHelper h, String unit, Vec3 place) {
			this.h = h;
			civ = CivServer.get(h.getLevel().getServer());
			UnitType type = CivilizationsMod.MILITARY.catalog().unit("civilizations:" + unit).orElseThrow();
			Vec3 at = h.absoluteVec(place);
			craft = DebugCraft.give(civ.state(), type, Optional.empty(), CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
			player = MockPlayers.make(h);
			TestCleanup.onFinish(h, () -> {
				player.stopRiding();
				civ.state().military.crafts.remove(craft);
				civ.craftBodies().update(civ, h.getLevel());
				player.discard();
			});
			BlockPos centre = BlockPos.containing(at);
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					ForcedChunks.force(h.getLevel(), (centre.getX() >> 4) + x, (centre.getZ() >> 4) + z);
				}
			}
		}

		void board() {
			h.assertTrue(h.getLevel().isPositionEntityTicking(BlockPos.containing(at())), "the chunk is not active");
			civ.craftBodies().update(civ, h.getLevel());
			body = civ.craftBodies().body(craft.id).orElseThrow();
			player.startRiding(body, true, true);
			body.positionRider(player);
		}

		private Vec3 at() {
			return new Vec3(craft.motion.position().x(), craft.motion.position().y(), craft.motion.position().z());
		}

		void look(float yaw, float pitch) {
			player.setYRot(yaw);
			player.setXRot(pitch);
		}

		void lay(WeaponType weapon) {
			for (int tick = 0; tick < LONG_TURN; tick++) {
				body.gunCrew().order(weapon, GunSight.target(body, player, weapon));
				body.gunCrew().tick();
			}
		}

		Shell shell(WeaponType weapon) {
			return body.gunCrew().byHand(weapon, weapon, GunSight.target(body, player, weapon)).orElseThrow();
		}
	}

	private static WeaponType weapon(String id) {
		return CivilizationsMod.MILITARY.catalog().weapon("civilizations:" + id).orElseThrow();
	}

	private static double yaw(Shell shell) {
		return GunAim.along(shell.velocity()).yaw();
	}

	@GameTest(maxTicks = 100)
	public void shotGoesWhereTheBarrelPoints(GameTestHelper h) {
		Crewed tank = new Crewed(h, "battle_tank", new Vec3(4.5, 40, 4.5));
		h.startSequence().thenWaitUntil(tank::board).thenExecute(() -> {
			WeaponType gun = weapon("battle_tank_gun");
			tank.look(90, 0);
			h.assertTrue(Math.abs(yaw(tank.shell(gun))) < 5, "the shot leaves the barrel to the side");
			tank.lay(gun);
			h.assertTrue(Math.abs(yaw(tank.shell(gun)) - 90) < 2, "the barrel did not follow the look");
		}).thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void barrelsFireInTurn(GameTestHelper h) {
		Crewed fighter = new Crewed(h, "fighter", new Vec3(4.5, 40, 4.5));
		h.startSequence().thenWaitUntil(fighter::board).thenExecute(() -> {
			WeaponType gun = weapon("aircraft_gun");
			Vec3 first = fighter.shell(gun).from();
			fighter.body.gunCrew().fired();
			Vec3 second = fighter.shell(gun).from();
			h.assertTrue(first.distanceTo(second) > 3, "both shots leave the same wing");
			h.assertTrue(Math.abs(first.x - fighter.body.getX()) > 1.4, "the shot leaves the propeller");
		}).thenSucceed();
	}

	@GameTest(maxTicks = 100)
	public void lookingUpIsFarther(GameTestHelper h) {
		Crewed catapult = new Crewed(h, "catapult", new Vec3(4.5, 1, 4.5));
		h.startSequence().thenWaitUntil(catapult::board).thenExecute(() -> {
			WeaponType weapon = weapon("catapult");
			double before = 0;
			for (int pitch = 20; pitch >= -40; pitch -= 5) {
				catapult.look(0, pitch);
				double far = GunSight.distance(weapon.reach(), catapult.player.getXRot());
				h.assertTrue(far > before, "a higher look is not farther at " + pitch);
				before = far;
			}
			h.assertValueEqual(before, 120.0, "reach of the catapult");
		}).thenSucceed();
	}

	private static void hitsTheMarker(GameTestHelper h, String unit, String weaponId, float pitch) {
		Crewed crewed = new Crewed(h, unit, new Vec3(4.5, 14, 4.5));
		Vec3[] marked = new Vec3[1];
		StoneProjectile[] shot = new StoneProjectile[1];
		Vec3[] last = new Vec3[1];
		h.startSequence().thenWaitUntil(crewed::board).thenExecute(() -> {
			WeaponType weapon = weapon(weaponId);
			crewed.look(0, pitch);
			crewed.lay(weapon);
			Shell shell = crewed.shell(weapon);
			marked[0] = GunSight.impact(crewed.body, weapon, shell).orElseThrow();
			if (weapon.aim().flat()) {
				BallProjectile.launch(h.getLevel(), shell.from(), shell.velocity(), weapon, crewed.body);
			} else {
				StoneProjectile.lob(h.getLevel(), shell.from(), shell.velocity(), weapon, crewed.body);
			}
			shot[0] = h.getLevel().getEntitiesOfClass(StoneProjectile.class, AABB.ofSize(shell.from(), 1, 1, 1)).getFirst();
			last[0] = shot[0].position();
		}).thenWaitUntil(() -> {
			last[0] = shot[0].isRemoved() ? last[0] : shot[0].position().add(shot[0].getDeltaMovement());
			h.assertTrue(shot[0].isRemoved(), "the shot still flies");
		}).thenExecute(() -> {
			Vec3 way = marked[0].subtract(shot[0].position());
			double step = shot[0].getDeltaMovement().length();
			h.assertTrue(way.length() <= step + SAME_PLACE, "the shot ends %.1f blocks from the marker"
				.formatted(way.length()));
		}).thenSucceed();
	}

	@GameTest(maxTicks = 300)
	public void tankShellHitsTheMarker(GameTestHelper h) {
		hitsTheMarker(h, "tank", "tank_gun", 60);
	}

	@GameTest(maxTicks = 300)
	public void stoneHitsTheMarker(GameTestHelper h) {
		hitsTheMarker(h, "catapult", "catapult", 18);
	}
}
