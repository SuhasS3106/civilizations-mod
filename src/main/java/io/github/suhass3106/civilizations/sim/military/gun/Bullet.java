package io.github.suhass3106.civilizations.sim.military.gun;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;

public record Bullet(int id, int shooterEntity, String weaponId, Vec3d position, Vec3d velocity, double travelled, int age) {
	public Bullet firedBy(int bulletId, int entityId) {
		return new Bullet(bulletId, entityId, weaponId, position, velocity, travelled, age);
	}
}
