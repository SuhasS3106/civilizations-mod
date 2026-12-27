package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public final class MuzzleFlash {
	public static final SimpleParticleType SMALL = FabricParticleTypes.simple(true);
	public static final SimpleParticleType LARGE = FabricParticleTypes.simple(true);
	private static final int SMOKE = 14;
	private static final double SMOKE_SPEED = 0.35;
	private static final double SMOKE_SPREAD = 0.04;

	private MuzzleFlash() {
	}

	public static void register() {
		register("small_muzzle_flash", SMALL);
		register("large_muzzle_flash", LARGE);
	}

	private static void register(String name, SimpleParticleType type) {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE,
			Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name), type);
	}

	static void show(ServerLevel level, GunCrew.Shell shell, CraftSound sound, Vec3d speed) {
		boolean isLarge = sound == CraftSound.SHOT_CANNON || sound == CraftSound.SHOT_HEAVY;
		if (sound.hasAFlash()) {
			puff(level, isLarge ? LARGE : SMALL, shell.from(), speed);
		}
		if (isLarge || sound == CraftSound.SHOT_MISSILE) {
			smoke(level, shell, speed);
		}
	}

	private static void smoke(ServerLevel level, GunCrew.Shell shell, Vec3d speed) {
		RandomSource random = level.getRandom();
		Vec3d ahead = shell.velocity().normalize();
		for (int i = 0; i < SMOKE; i++) {
			Vec3d aside = new Vec3d(random.nextGaussian(), random.nextGaussian(), random.nextGaussian())
				.scale(SMOKE_SPREAD);
			puff(level, ParticleTypes.LARGE_SMOKE, shell.from(),
				speed.add(ahead.scale(SMOKE_SPEED * random.nextDouble())).add(aside));
		}
	}

	private static void puff(ServerLevel level, SimpleParticleType type, Vec3 from, Vec3d speed) {
		level.sendParticles(type, true, false, from.x, from.y, from.z, 0, speed.x(), speed.y(), speed.z(), 1);
	}
}
