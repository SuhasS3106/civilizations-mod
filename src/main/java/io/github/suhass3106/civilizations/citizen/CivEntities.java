package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.Villager;

public final class CivEntities {
	private static final ResourceKey<EntityType<?>> CITIZEN_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "citizen"));

	public static final EntityType<CitizenEntity> CITIZEN = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		CITIZEN_KEY,
		EntityType.Builder.of(CitizenEntity::new, MobCategory.MISC).sized(0.6F, 1.95F).clientTrackingRange(10)
			.build(CITIZEN_KEY));

	private CivEntities() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(CITIZEN, Villager.createAttributes());
	}
}
