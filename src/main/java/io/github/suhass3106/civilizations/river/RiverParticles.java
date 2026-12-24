package io.github.suhass3106.civilizations.river;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public final class RiverParticles {
	public static final SimpleParticleType RIPPLE = FabricParticleTypes.simple();

	private RiverParticles() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE,
			Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "river_ripple"), RIPPLE);
	}
}
