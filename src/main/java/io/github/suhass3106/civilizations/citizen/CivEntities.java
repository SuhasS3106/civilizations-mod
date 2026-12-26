package io.github.suhass3106.civilizations.citizen;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.body.GrenadeProjectile;
import io.github.suhass3106.civilizations.military.body.SoldierBody;
import io.github.suhass3106.civilizations.military.body.SoldierHorse;
import io.github.suhass3106.civilizations.military.craft.BallProjectile;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.CraftPart;
import io.github.suhass3106.civilizations.military.craft.DeckAnchor;
import io.github.suhass3106.civilizations.military.craft.MissileProjectile;
import io.github.suhass3106.civilizations.military.craft.StoneProjectile;
import io.github.suhass3106.civilizations.train.TrainAnchor;
import io.github.suhass3106.civilizations.train.TrainEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.npc.villager.Villager;

public final class CivEntities {
	private static final ResourceKey<EntityType<?>> CITIZEN_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "citizen"));
	private static final ResourceKey<EntityType<?>> TRAIN_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train"));

	public static final EntityType<CitizenEntity> CITIZEN = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		CITIZEN_KEY,
		EntityType.Builder.of(CitizenEntity::new, MobCategory.MISC).sized(0.6F, 1.9F).clientTrackingRange(10)
			.build(CITIZEN_KEY));

	public static final EntityType<TrainEntity> TRAIN = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		TRAIN_KEY,
		EntityType.Builder.<TrainEntity>of(TrainEntity::new, MobCategory.MISC).sized(3.2F, 5.3F).clientTrackingRange(10)
			.updateInterval(1)
			.build(TRAIN_KEY));

	private static final ResourceKey<EntityType<?>> TRAIN_ANCHOR_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "train_anchor"));

	public static final EntityType<TrainAnchor> TRAIN_ANCHOR = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		TRAIN_ANCHOR_KEY,
		EntityType.Builder.<TrainAnchor>of(TrainAnchor::new, MobCategory.MISC).sized(0.1F, 0.1F)
			.clientTrackingRange(10).updateInterval(1).noSummon()
			.build(TRAIN_ANCHOR_KEY));

	private static final ResourceKey<EntityType<?>> SOLDIER_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "soldier"));

	public static final EntityType<SoldierBody> SOLDIER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		SOLDIER_KEY,
		EntityType.Builder.of(SoldierBody::new, MobCategory.MISC).sized(0.6F, 1.9F).clientTrackingRange(10)
			.build(SOLDIER_KEY));

	private static final ResourceKey<EntityType<?>> SOLDIER_HORSE_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "soldier_horse"));

	public static final EntityType<SoldierHorse> SOLDIER_HORSE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		SOLDIER_HORSE_KEY,
		EntityType.Builder.<SoldierHorse>of(SoldierHorse::new, MobCategory.MISC).sized(1.3965F, 1.6F).eyeHeight(1.52F)
			.passengerAttachments(1.44375F).clientTrackingRange(10).noLootTable()
			.build(SOLDIER_HORSE_KEY));

	private static final ResourceKey<EntityType<?>> CRAFT_KEY= ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "craft"));

	public static final EntityType<CraftBody> CRAFT = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		CRAFT_KEY,
		EntityType.Builder.<CraftBody>of(CraftBody::new, MobCategory.MISC).sized(3.2F, 2.4F).clientTrackingRange(32)
			.updateInterval(1).noSummon()
			.build(CRAFT_KEY));

	private static final ResourceKey<EntityType<?>> CRAFT_PART_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "craft_part"));

	public static final EntityType<CraftPart> CRAFT_PART = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		CRAFT_PART_KEY,
		EntityType.Builder.<CraftPart>of(CraftPart::new, MobCategory.MISC).sized(7F, 3F).clientTrackingRange(32)
			.updateInterval(1).noSummon()
			.build(CRAFT_PART_KEY));

	private static final ResourceKey<EntityType<?>> DECK_ANCHOR_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "deck_anchor"));

	public static final EntityType<DeckAnchor> DECK_ANCHOR = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		DECK_ANCHOR_KEY,
		EntityType.Builder.<DeckAnchor>of(DeckAnchor::new, MobCategory.MISC).sized(0.1F, 0.1F).clientTrackingRange(32)
			.updateInterval(1).noSummon()
			.build(DECK_ANCHOR_KEY));

	private static final ResourceKey<EntityType<?>> STONE_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "catapult_stone"));

	public static final EntityType<StoneProjectile> STONE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		STONE_KEY,
		EntityType.Builder.<StoneProjectile>of(StoneProjectile::new, MobCategory.MISC).sized(0.8F, 0.8F)
			.clientTrackingRange(16).updateInterval(2).noSummon().noLootTable()
			.build(STONE_KEY));

	private static final ResourceKey<EntityType<?>> GRENADE_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "grenade"));

	public static final EntityType<GrenadeProjectile> GRENADE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		GRENADE_KEY,
		EntityType.Builder.<GrenadeProjectile>of(GrenadeProjectile::new, MobCategory.MISC).sized(0.25F, 0.25F)
			.clientTrackingRange(8).updateInterval(2).noSummon().noLootTable()
			.build(GRENADE_KEY));

	private static final ResourceKey<EntityType<?>> CANNON_BALL_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "cannon_ball"));

	public static final EntityType<BallProjectile> CANNON_BALL = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		CANNON_BALL_KEY,
		EntityType.Builder.<BallProjectile>of(BallProjectile::new, MobCategory.MISC).sized(0.4F, 0.4F)
			.clientTrackingRange(16).updateInterval(1).noSummon().noLootTable()
			.build(CANNON_BALL_KEY));

	private static final ResourceKey<EntityType<?>> MISSILE_KEY = ResourceKey.create(Registries.ENTITY_TYPE,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "missile"));

	public static final EntityType<MissileProjectile> MISSILE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
		MISSILE_KEY,
		EntityType.Builder.<MissileProjectile>of(MissileProjectile::new, MobCategory.MISC).sized(0.4F, 0.4F)
			.clientTrackingRange(16).updateInterval(1).noSummon().noLootTable()
			.build(MISSILE_KEY));

	private CivEntities() {
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(CITIZEN,
			Villager.createAttributes().add(Attributes.ATTACK_DAMAGE, 3.0));
		FabricDefaultAttributeRegistry.register(SOLDIER, SoldierBody.createAttributes());
		FabricDefaultAttributeRegistry.register(SOLDIER_HORSE, AbstractHorse.createBaseHorseAttributes());
	}
}
