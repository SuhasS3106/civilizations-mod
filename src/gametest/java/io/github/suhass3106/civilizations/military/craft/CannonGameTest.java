package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.citizen.TestVillages;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.SoldierId;
import io.github.suhass3106.civilizations.sim.military.Wars;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class CannonGameTest {
	private static final String CANNON = "civilizations:cannon";
	private static final String MORTAR = "civilizations:mortar";
	private static final int FAR = 5000;
	private static final int WALL = 8;
	private static final int ENEMY = 13;

	private static final class Site {
		final GameTestHelper h;
		final CivServer civ;
		final Craft craft;
		final Craft enemy;

		Site(GameTestHelper h, int villageId, String unit) {
			this.h = h;
			civ = CivServer.get(h.getLevel().getServer());
			CivWorldState state = civ.state();
			BlockPos base = h.absolutePos(new BlockPos(4, 1, 1));
			Village home = new Village(villageId, "Gunners " + villageId, Positions.toPos(base.offset(0, 0, FAR)), 1L);
			Village other = new Village(villageId + 1, "Targets " + villageId, Positions.toPos(base.offset(0, 0, 2 * FAR)), 1L);
			Kingdom own = TestKingdoms.npc(state, home);
			Kingdom foe = TestKingdoms.npc(state, other);
			craft = craft(state, unit, own, 0);
			enemy = craft(state, "civilizations:supply_wagon", foe, ENEMY);
			Wars.declare(state, own, foe, "test", 0);
			TestCleanup.onFinish(h, () -> {
				state.military.crafts.remove(craft);
				state.military.crafts.remove(enemy);
				civ.craftBodies().update(civ, h.getLevel());
				Wars.between(state, own.id, foe.id).ifPresent(war -> Wars.end(state, war.id));
				TestKingdoms.remove(state, home);
				TestKingdoms.remove(state, other);
			});
		}

		static GameTestSequence ready(GameTestHelper h) {
			TestVillages.floor(h);
			return h.startSequence().thenWaitUntil(() -> TestVillages.assertEntityTicking(h));
		}

		private Craft craft(CivWorldState state, String unit, Kingdom owner, int distance) {
			Vec3 at = h.absoluteVec(new Vec3(4.5, 1, 1.5 + distance));
			Craft made = new Craft(state.military.newId(), unit, unit, owner.id, CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
			man(made, owner.capitalId);
			made.heavyAmmunition = 40;
			state.military.crafts.add(made);
			return made;
		}

		static void man(Craft craft, int villageId) {
			craft.crew.put("driver", new SoldierId(villageId, 1));
			craft.crew.put("gunner", new SoldierId(villageId, 2));
		}

		CraftBody body(Craft of) {
			civ.craftBodies().update(civ, h.getLevel());
			return civ.craftBodies().body(of.id).orElseThrow();
		}

		void wall() {
			for (int x = 0; x <= 8; x++) {
				for (int y = 1; y <= 4; y++) {
					h.setBlock(new BlockPos(x, y, WALL), Blocks.STONE_BRICKS);
				}
			}
		}

		boolean wouldFire() {
			CraftBody body = body(craft);
			WeaponType weapon = CivilizationsMod.MILITARY.catalog().weapon(craft.typeId).orElseThrow();
			Vec3 target = body(enemy).position().add(0, 1, 0);
			Vec3 muzzle = body.position().add(0, 1.4, body.length() / 2 + 0.5);
			return new GunTargets(h.getLevel(), craft, body).isSafe(muzzle, target, weapon);
		}
	}

	@GameTest(maxTicks = 200)
	public void cannonNeedsAFreeLine(GameTestHelper h) {
		Site.ready(h).thenExecute(() -> {
			Site site = new Site(h, 9971, CANNON);
			h.assertTrue(site.wouldFire(), "a free line is refused");
			site.wall();
			h.assertFalse(site.wouldFire(), "the cannon fires into a wall");
		}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void mortarFiresOverAWall(GameTestHelper h) {
		Site.ready(h).thenExecute(() -> {
			Site site = new Site(h, 9973, MORTAR);
			site.wall();
			h.assertTrue(site.wouldFire(), "the mortar needs a free line");
		}).thenSucceed();
	}

	@GameTest(maxTicks = 200)
	public void ballGoesThroughTwoBodies(GameTestHelper h) {
		Mob[] row = new Mob[2];
		float[] whole = new float[1];
		Site.ready(h).thenExecute(() -> {
			Site site = new Site(h, 9975, CANNON);
			for (int i = 0; i < row.length; i++) {
				Mob husk = EntityTypes.HUSK.create(h.getLevel(), EntitySpawnReason.TRIGGERED);
				husk.setPos(h.absoluteVec(new Vec3(4.5, 1, 5.5 + 1.5 * i)));
				husk.setNoAi(true);
				h.getLevel().addFreshEntity(husk);
				TestCleanup.onFinish(h, husk::discard);
				row[i] = husk;
			}
			whole[0] = row[0].getHealth();
			WeaponType weapon = CivilizationsMod.MILITARY.catalog().weapon(CANNON).orElseThrow();
			BallProjectile.launch(h.getLevel(), h.absoluteVec(new Vec3(4.5, 2, 4)), h.absoluteVec(new Vec3(4.5, 2, 16)),
				weapon, site.body(site.craft));
		}).thenWaitUntil(() -> {
			h.assertTrue(row[0].getHealth() < whole[0], "the first body has no wound");
			h.assertTrue(row[1].getHealth() < whole[0], "the second body has no wound");
		}).thenSucceed();
	}

	@GameTest(maxTicks = 400)
	public void theGunnerFiresForAPlayerWhoOnlyDrives(GameTestHelper h) {
		AtomicReference<Site> site = new AtomicReference<>();
		Site.ready(h).thenExecute(() -> {
			site.set(new Site(h, 9979, "civilizations:battle_tank"));
			Craft craft = site.get().craft;
			CraftBody body = site.get().body(craft);
			craft.crew.remove("driver");
			ServerPlayer player = MockPlayers.make(h);
			TestCleanup.onFinish(h, player::stopRiding);
			player.setPos(body.position());
			h.assertTrue(body.seats().enter(player), "the player has no seat");
			h.assertTrue(body.isDriver(player), "the player does not drive");
		}).thenWaitUntil(() -> {
			Craft craft = site.get().craft;
			craft.crew.put("gunner", new SoldierId(9979, 2));
			h.assertTrue(craft.steered, "the player does not steer");
			h.assertTrue(craft.heavyAmmunition < 40, "the gunner does not fire");
		}).thenSucceed();
	}

	@GameTest(maxTicks = 400)
	public void cannonTurnsAndHitsTheEnemyCraft(GameTestHelper h) {
		AtomicReference<Site> site = new AtomicReference<>();
		Site.ready(h).thenExecute(() -> {
			site.set(new Site(h, 9977, CANNON));
			site.get().craft.motion = CraftMotion.at(site.get().craft.motion.position(), 90);
		}).thenWaitUntil(() -> {
			Craft craft = site.get().craft;
			Site.man(craft, 9977);
			h.assertTrue(craft.heavyAmmunition < 40, "no shot");
			h.assertTrue(Math.abs(craft.motion.yaw()) < 10, "the cannon did not turn: " + craft.motion.yaw());
		}).thenSucceed();
	}
}
