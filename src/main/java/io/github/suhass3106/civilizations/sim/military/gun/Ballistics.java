package io.github.suhass3106.civilizations.sim.military.gun;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.SplittableRandom;
import java.util.stream.IntStream;

public final class Ballistics {
	static final double LAST_RANGE = 4;
	private static final double FAR_DAMAGE = 0.5;
	private static final double NEARLY_VERTICAL = 0.99;
	private static final Vec3d EAST = new Vec3d(1, 0, 0);
	private static final int NOBODY = -1;

	private Ballistics() {
	}

	public static List<Bullet> fire(GunStats gun, Vec3d eye, Vec3d look, boolean aimed, SplittableRandom random) {
		double spread = Math.toRadians(aimed ? gun.spreadAimed() : gun.spreadHip());
		Vec3d forward = look.normalize();
		return IntStream.range(0, gun.pellets())
			.mapToObj(i -> spread(forward, spread, random).scale(gun.speed()))
			.map(velocity -> new Bullet(NOBODY, NOBODY, gun.id(), eye, velocity, 0, 0))
			.toList();
	}

	public static Bullet step(Bullet bullet, GunStats gun) {
		Vec3d velocity = bullet.velocity();
		return new Bullet(bullet.id(), bullet.shooterEntity(), bullet.weaponId(), bullet.position().add(velocity),
			velocity.subtract(Vec3d.UP.scale(gun.gravity())), bullet.travelled() + velocity.length(), bullet.age() + 1);
	}

	public static double damageAt(GunStats gun, double travelled) {
		double beyond = Math.clamp(travelled / gun.goodRange() - 1, 0.0, 1.0);
		return gun.damage() * (1 - beyond * (1 - FAR_DAMAGE));
	}

	public static boolean spent(Bullet bullet, GunStats gun) {
		return bullet.travelled() >= LAST_RANGE * gun.goodRange();
	}

	public static int lifeTicks(GunStats gun) {
		return (int) Math.ceil(LAST_RANGE * gun.goodRange() / gun.speed());
	}

	public static int lifeTicks(Bullet bullet, GunStats gun) {
		return (int) Math.ceil(Math.max(0, LAST_RANGE * gun.goodRange() - bullet.travelled()) / gun.speed());
	}

	private static Vec3d spread(Vec3d forward, double cone, SplittableRandom random) {
		double angle = cone * Math.sqrt(random.nextDouble());
		double turn = random.nextDouble() * 2 * Math.PI;
		Vec3d side = forward.cross(Math.abs(forward.y()) > NEARLY_VERTICAL ? EAST : Vec3d.UP).normalize();
		Vec3d up = side.cross(forward);
		Vec3d away = side.scale(Math.cos(turn)).add(up.scale(Math.sin(turn)));
		return forward.scale(Math.cos(angle)).add(away.scale(Math.sin(angle)));
	}
}
