package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.military.gun.Bullets;
import io.github.suhass3106.civilizations.network.GunPayloads.BulletFired;
import io.github.suhass3106.civilizations.sim.military.gun.AircraftGun;
import io.github.suhass3106.civilizations.sim.military.gun.Ballistics;
import io.github.suhass3106.civilizations.sim.military.gun.Bullet;
import io.github.suhass3106.civilizations.sim.military.gun.GunStats;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import io.github.suhass3106.civilizations.world.Vectors;
import java.util.HashSet;
import java.util.Set;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

final class AircraftGunFire {
	private static final int NO_GUN_IN_THE_HAND = -1;

	private AircraftGunFire() {
	}

	static void launch(ServerLevel level, ServerPlayer pilot, WeaponType weapon, GunCrew.Shell shell) {
		GunStats gun = AircraftGun.stats(weapon);
		Bullets.of(level).fireFrom(pilot, gun, shell.from(), Vectors.of(shell.velocity())).forEach(bullet -> show(pilot, gun, bullet));	}

	private static void show(ServerPlayer pilot, GunStats gun, Bullet bullet) {
		BulletFired message = new BulletFired(Vectors.of(bullet.position()), Vectors.of(bullet.velocity()),
			(float) gun.gravity(), Ballistics.lifeTicks(gun), NO_GUN_IN_THE_HAND, 0);
		Set<ServerPlayer> watchers = new HashSet<>(PlayerLookup.tracking(pilot));
		watchers.add(pilot);
		watchers.stream().filter(watcher -> ServerPlayNetworking.canSend(watcher, BulletFired.TYPE))
			.forEach(watcher -> ServerPlayNetworking.send(watcher, message));
	}
}
