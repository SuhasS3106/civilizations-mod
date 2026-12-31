package io.github.suhass3106.civilizations.military.body;

import io.github.suhass3106.civilizations.military.gun.Bullets;
import io.github.suhass3106.civilizations.network.GunPayloads.BulletFired;
import io.github.suhass3106.civilizations.sim.military.Soldier;
import io.github.suhass3106.civilizations.sim.military.gun.Ballistics;
import io.github.suhass3106.civilizations.sim.military.gun.Bullet;
import io.github.suhass3106.civilizations.sim.military.gun.GunNumber;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

public final class SoldierGun {
	private static final double SPREAD_OF_A_SOLDIER = 2;
	private static final double MUZZLE = 1.2;
	private static final int SMOKE = 4;
	private static final float VOLUME = 3;
	private static final float PITCH = 0.8F;

	private SoldierGun() {
	}

	public static boolean fire(ServerLevel level, Mob body, Soldier soldier, WeaponType weapon, int ammunition, Vec3 aim,
			double spread) {
		Optional<GunStats> stats = weapon.gun();
		if (stats.isEmpty() || soldier.ammunition < ammunition) {
			return false;
		}
		GunStats gun = stats.get().times(Map.of(GunNumber.SPREAD_AIMED, SPREAD_OF_A_SOLDIER * spread));
		soldier.ammunition -= ammunition;
		Vec3 way = direction(body.getEyePosition(), aim, gun);
		List<Bullet> bullets = Bullets.of(level).fireForTheRecord(body, gun, way,
			aim.distanceTo(body.getEyePosition()));
		for (Bullet bullet : bullets) {
			BulletFired message = new BulletFired(Vectors.of(bullet.position()), Vectors.of(bullet.velocity()),
				(float) gun.gravity(), Ballistics.lifeTicks(gun), body.getId(), 0);
			PlayerLookup.tracking(body).stream().filter(player -> ServerPlayNetworking.canSend(player, BulletFired.TYPE))
				.forEach(player -> ServerPlayNetworking.send(player, message));
		}
		Vec3 muzzle = body.getEyePosition().add(way.scale(MUZZLE));
		level.sendParticles(ParticleTypes.LARGE_SMOKE, muzzle.x, muzzle.y, muzzle.z, SMOKE, 0.15, 0.1, 0.15, 0.02);
		level.playSound(null, body.getX(), body.getY(), body.getZ(), SoundEvents.FIREWORK_ROCKET_LARGE_BLAST,
			SoundSource.HOSTILE, VOLUME, PITCH);
		return true;
	}

	static Vec3 direction(Vec3 from, Vec3 to, GunStats gun) {
		Vec3 way = to.subtract(from);
		double ticks = way.length() / gun.speed();
		double drop = gun.gravity() * ticks * Math.max(0, ticks - 1) / 2;
		return way.add(0, drop, 0).normalize();
	}
}
