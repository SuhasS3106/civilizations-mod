package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftParts;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.ForcedChunks;
import io.github.suhass3106.civilizations.world.MockPlayers;
import io.github.suhass3106.civilizations.world.Positions;
import io.github.suhass3106.civilizations.world.TestCleanup;
import io.github.suhass3106.civilizations.world.TestKingdoms;
import java.util.Optional;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

public final class BulletsOnCraftGameTest {
	private static final int FAR = 5000;
	private static final int DISTANCE = 12;
	private static final int FLIGHT_TICKS = 8;

	private static final class Range {
		final GameTestHelper h;
		final CivServer civ;
		final ServerPlayer shooter;
		final Craft craft;
		final Bullets bullets;
		final BlockPos place;

		Range(GameTestHelper h, String unit, Optional<Kingdom> owner) {
			this.h = h;
			civ = CivServer.get(h.getLevel().getServer());
			place = h.absolutePos(new BlockPos(4, 1, 4));
			Vec3 at = Vec3.atBottomCenterOf(place);
			UnitType type = CivilizationsMod.MILITARY.catalog().unit(unit).orElseThrow();
			craft = DebugCraft.give(civ.state(), type, owner, CraftMotion.at(new Vec3d(at.x, at.y, at.z), 0));
			shooter = MockPlayers.make(h);
			shooter.setPos(at.add(0, DISTANCE, 0));
			bullets = new Bullets(h.getLevel());
			ForcedChunks.force(h.getLevel(), place.getX() >> 4, place.getZ() >> 4);
			ForcedChunks.force(h.getLevel(), shooter.blockPosition().getX() >> 4, shooter.blockPosition().getZ() >> 4);
			TestCleanup.onFinish(h, () -> {
				civ.state().military.crafts.remove(craft);
				civ.craftBodies().update(civ, h.getLevel());
				shooter.discard();
			});
		}

		void whenReady(Runnable check) {
			h.startSequence()
				.thenWaitUntil(() -> h.assertTrue(h.getLevel().isPositionEntityTicking(place), "the craft is not active"))
				.thenExecute(check)
				.thenSucceed();
		}

		CraftBody body() {
			civ.craftBodies().update(civ, h.getLevel());
			return civ.craftBodies().body(craft.id).orElseThrow();
		}

		void shootAt(Vec3 target) {
			Vec3 eye = shooter.getEyePosition();
			bullets.fireFrom(shooter, rifle(), eye, target.subtract(eye).normalize());
			for (int tick = 0; tick < FLIGHT_TICKS; tick++) {
				bullets.tick();
			}
		}

		double health() {
			return CraftParts.health(craft, CraftParts.BODY);
		}
	}

	private static GunStats rifle() {
		GunStats gun = CivilizationsMod.MILITARY.gun("civilizations:rifle").orElseThrow();
		return new GunStats(gun.id(), gun.damage(), gun.pellets(), gun.shots(), gun.reloadTicks(),
			gun.fireIntervalTicks(), gun.goodRange(), gun.speed(), 0, 0, 0, gun.recoil(), gun.push(),
			gun.ammunition(), gun.slots(), gun.handling());
	}

	private static Vec3 middle(CraftBody body) {
		return body.position().add(0, body.shape().height() / 2, 0);
	}

	@GameTest(maxTicks = 300, skyAccess = true)
	public void riflesDamageATruck(GameTestHelper h) {
		Range range = new Range(h, "civilizations:truck", Optional.empty());
		range.whenReady(() -> {
			CraftBody body = range.body();
			range.shootAt(middle(body));
			h.assertTrue(Math.abs(range.health() - (1 - 8.0 / 70)) < 0.001, "health " + range.health());
			h.assertTrue(Math.abs(body.partHealth().body() - range.health()) < 0.001, "the client sees the health");
		});
	}

	@GameTest(maxTicks = 300, skyAccess = true)
	public void riflesDamageATankALittle(GameTestHelper h) {
		Range range = new Range(h, "civilizations:battle_tank", Optional.empty());
		range.whenReady(() -> {
			range.shootAt(middle(range.body()));
			h.assertTrue(range.health() < 1 && range.health() > 0.99, "health " + range.health());
		});
	}

	@GameTest(maxTicks = 300, skyAccess = true)
	public void bulletsDestroyATruck(GameTestHelper h) {
		Range range = new Range(h, "civilizations:truck", Optional.empty());
		range.whenReady(() -> {
			CraftBody body = range.body();
			for (int shot = 0; shot < 20 && !body.isRemoved(); shot++) {
				range.shootAt(middle(body));
			}
			h.assertTrue(body.isRemoved(), "the truck still stands with health " + range.health());
		});
	}

	@GameTest(maxTicks = 300, skyAccess = true)
	public void playersDamageOthersInPeaceButNotTheirOwnSide(GameTestHelper h) {
		CivServer civ = CivServer.get(h.getLevel().getServer());
		BlockPos base = h.absolutePos(new BlockPos(4, 1, 4));
		Village town = new Village(9971, "Owner 9971", Positions.toPos(base.offset(0, 0, FAR)), 1L);
		ServerPlayer ruler = MockPlayers.make(h);
		Kingdom owner = TestKingdoms.ruled(civ.state(), town, new PlayerRef(ruler.getUUID()));
		TestCleanup.onFinish(h, () -> {
			TestKingdoms.remove(civ.state(), town);
			ruler.discard();
		});
		Range range = new Range(h, "civilizations:truck", Optional.of(owner));
		range.whenReady(() -> {
			CraftBody body = range.body();
			Vec3 way = new Vec3(0, 0, -1);
			h.assertFalse(body.hurtByBullet(h.getLevel(), ruler, way, 8), "the ruler damages the own truck");
			h.assertTrue(body.hurtByBullet(h.getLevel(), range.shooter, way, 8), "a stranger does no damage in peace");
		});
	}

	@GameTest(maxTicks = 300, skyAccess = true)
	public void aBulletHitsAMovingCraftWhereThePlayerSeesIt(GameTestHelper h) {
		Range range = new Range(h, "civilizations:truck", Optional.empty());
		range.whenReady(() -> {
			CraftBody body = range.body();
			Vec3 seen = middle(body);
			for (int tick = 0; tick < 5; tick++) {
				body.tick();
			}
			CraftMotion start = body.motion();
			for (int tick = 0; tick < 3; tick++) {
				body.moveTo(CraftMotion.at(body.motion().position().add(new Vec3d(3, 0, 0)), start.yaw()));
				body.tick();
			}
			Vec3 eye = range.shooter.getEyePosition();
			h.assertTrue(body.hitSeenBy(range.shooter, eye, seen).isPresent(), "misses the place that the player sees");
			h.assertTrue(body.hitSeenBy(range.shooter, eye, middle(body)).isEmpty(), "hits the place of the server");
		});
	}
}
