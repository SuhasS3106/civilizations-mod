package io.github.suhass3106.civilizations.block;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.function.UnaryOperator;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class CivBlocks {
	public static final LayerBlock BALLAST_LAYER = layer("ballast_layer",
		p -> p.mapColor(MapColor.STONE).sound(SoundType.GRAVEL).strength(0.6F));
	public static final LayerBlock STONE_BRICK_LAYER = layer("stone_brick_layer",
		p -> p.mapColor(MapColor.STONE).sound(SoundType.STONE).strength(1.5F));
	public static final LayerBlock GRASS_LAYER = layer("grass_layer",
		p -> p.mapColor(MapColor.GRASS).sound(SoundType.GRASS).strength(0.6F));

	public static final FlagBlock SETTLEMENT_FLAG = flag("settlement_flag", MapColor.WOOL);
	public static final FlagBlock MILITARY_FLAG = flag("military_flag", MapColor.COLOR_RED);

	private static final ResourceKey<Block> GUN_TABLE_KEY =
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun_table"));
	public static final GunTableBlock GUN_TABLE = Registry.register(BuiltInRegistries.BLOCK, GUN_TABLE_KEY,
		new GunTableBlock(BlockBehaviour.Properties.of().setId(GUN_TABLE_KEY)
			.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(2.5F).noOcclusion()));

	private static final ResourceKey<Block> GATE_KEY =
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gate"));
	public static final GateBlock GATE = Registry.register(BuiltInRegistries.BLOCK, GATE_KEY,
		new GateBlock(BlockBehaviour.Properties.of().setId(GATE_KEY)
			.mapColor(MapColor.WOOD).sound(SoundType.WOOD).strength(4F, 1200F).noOcclusion().noLootTable()
			.pushReaction(PushReaction.BLOCK)
			.isSuffocating((state, level, pos) -> false)
			.isViewBlocking((state, level, pos) -> false)
			.isValidSpawn((state, level, pos, type) -> false)));

	private static final ResourceKey<Block> MOVING_PART_KEY =
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "moving_part"));
	public static final MovingPartBlock MOVING_PART = Registry.register(BuiltInRegistries.BLOCK, MOVING_PART_KEY,
		new MovingPartBlock(BlockBehaviour.Properties.of().setId(MOVING_PART_KEY)
			.mapColor(MapColor.NONE).sound(SoundType.WOOD).strength(1F, 1200F).noOcclusion().noCollision().noLootTable()
			.pushReaction(PushReaction.BLOCK)
			.isValidSpawn((state, level, pos, type) -> false)));

	private static final ResourceKey<Block> RAIL_SIGNAL_KEY =
		ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "rail_signal"));
	public static final RailSignalBlock RAIL_SIGNAL = Registry.register(BuiltInRegistries.BLOCK, RAIL_SIGNAL_KEY,
		new RailSignalBlock(BlockBehaviour.Properties.of().setId(RAIL_SIGNAL_KEY)
			.mapColor(MapColor.METAL).sound(SoundType.METAL).strength(1.5F).noOcclusion().noLootTable()
			.lightLevel(RailSignalBlock::light)
			.isValidSpawn((state, level, pos, type) -> false)));

	public static final TagKey<Block> RAIL_BED =
		TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "rail_bed"));

	private CivBlocks() {
	}

	private static FlagBlock flag(String name, MapColor colour) {
		ResourceKey<Block> key =
			ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
		return Registry.register(BuiltInRegistries.BLOCK, key, new FlagBlock(BlockBehaviour.Properties.of().setId(key)
			.mapColor(colour).sound(SoundType.WOOL).strength(1.0F).pushReaction(PushReaction.BLOCK).noLootTable()));
	}

	private static LayerBlock layer(String name, UnaryOperator<BlockBehaviour.Properties> look) {
		ResourceKey<Block> key =
			ResourceKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
		BlockBehaviour.Properties properties = look.apply(BlockBehaviour.Properties.of().setId(key))
			.noLootTable()
			.forceSolidOn()
			.isValidSpawn((state, level, pos, type) -> false);
		return Registry.register(BuiltInRegistries.BLOCK, key, new LayerBlock(properties));
	}

	public static void register() {
	}
}
