package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import org.jspecify.annotations.Nullable;

public final class CivDamage {
	public static final ResourceKey<DamageType> BULLET = ResourceKey.create(Registries.DAMAGE_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "bullet"));

	private CivDamage() {
	}

	public static DamageSource bullet(ServerLevel level, @Nullable Entity shooter) {
		return new DamageSource(level.registryAccess().lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(BULLET), shooter);
	}
}
