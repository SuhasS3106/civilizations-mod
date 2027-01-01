package io.github.suhass3106.civilizations.economy;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.block.CivBlocks;
import io.github.suhass3106.civilizations.block.FlagItem;
import io.github.suhass3106.civilizations.block.GateItem;
import io.github.suhass3106.civilizations.military.HornItem;
import io.github.suhass3106.civilizations.military.MessageItem;
import io.github.suhass3106.civilizations.military.gun.GunItem;
import io.github.suhass3106.civilizations.sim.VillageKind;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class CivItems {
	private static final ResourceKey<Item> CROWN_KEY =
		ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "crown"));
	private static final ResourceKey<CreativeModeTab> INGREDIENTS_TAB =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("ingredients"));

	private static final ResourceKey<Item> FLAG_KEY =
		ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "settlement_flag"));

	public static final Item CROWN = Registry.register(
		BuiltInRegistries.ITEM, CROWN_KEY, new Item(new Item.Properties().setId(CROWN_KEY).stacksTo(64)));

	public static final FlagItem FLAG = Registry.register(
		BuiltInRegistries.ITEM, FLAG_KEY,
		new FlagItem(new Item.Properties().setId(FLAG_KEY).stacksTo(1), VillageKind.SETTLEMENT));
	public static final Item MILITARY_FLAG =
		register("military_flag", properties -> new FlagItem(properties.stacksTo(1), VillageKind.COMPLEX));

	private static final ResourceKey<CreativeModeTab> COMBAT_TAB =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("combat"));

	private static final ResourceKey<CreativeModeTab> FUNCTIONAL_TAB =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("functional_blocks"));

	public static final Item GUN_BARREL = register("gun_barrel", Item::new);
	public static final Item FLINTLOCK = register("flintlock", Item::new);
	public static final Item GUN_STOCK = register("gun_stock", Item::new);
	public static final Item PAPER_CARTRIDGE = register("paper_cartridge", Item::new);
	public static final Item FABRIC = register("fabric", Item::new);
	public static final Item HORN = register("horn", HornItem::new);
	public static final Item BAYONET = register("bayonet", Item::new);
	public static final Item LONG_BARREL = register("long_barrel", Item::new);
	public static final Item RING_SIGHT = register("ring_sight", Item::new);
	public static final Item HEAVY_STOCK = register("heavy_stock", Item::new);
	public static final Item GUN_ORDER = register("gun_order", properties -> new Item(properties.stacksTo(1)));
	public static final Item MESSAGE = register("message", properties -> new MessageItem(properties.stacksTo(1)));
	private static final int GUN_ENCHANTABILITY = 12;
	public static final Item MUSKET = gun("musket", 0, 400);
	public static final Item PISTOL = gun("pistol", 11, 400);
	public static final Item BLUNDERBUSS = gun("blunderbuss", 5, 300);
	public static final Item RIFLE = gun("rifle", 1, 600);
	public static final Item SNIPER_RIFLE = gun("sniper_rifle", 0, 600);
	public static final Item REVOLVER = gun("revolver", 12, 500);
	public static final Item MACHINE_GUN = gun("machine_gun", 0, 2000);
	public static final Item SUBMACHINE_GUN = gun("submachine_gun", 7, 1200);
	public static final Item ASSAULT_RIFLE = gun("assault_rifle", 2, 1500);

	public static final Item GUN_TABLE = register("gun_table",
		properties -> new BlockItem(CivBlocks.GUN_TABLE, properties.useBlockDescriptionPrefix()));

	public static final Item GATE = register("gate", properties -> new GateItem(properties.stacksTo(16)));

	private CivItems() {
	}

	private static Item gun(String name, int shorterThanMusket, int durability) {
		return register(name, properties -> new GunItem(CivilizationsMod.MOD_ID + ":" + name, shorterThanMusket,
			properties.durability(durability).repairable(Items.IRON_INGOT).enchantable(GUN_ENCHANTABILITY)));
	}

	private static Item register(String name, Function<Item.Properties, Item> maker) {
		ResourceKey<Item> key =
			ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, name));
		return Registry.register(BuiltInRegistries.ITEM, key, maker.apply(new Item.Properties().setId(key)));
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(INGREDIENTS_TAB).register(output -> {
			output.accept(CROWN);
			output.accept(GUN_BARREL);
			output.accept(FLINTLOCK);
			output.accept(GUN_STOCK);
			output.accept(BAYONET);
			output.accept(LONG_BARREL);
			output.accept(RING_SIGHT);
			output.accept(HEAVY_STOCK);
		});
		CreativeModeTabEvents.modifyOutputEvent(FUNCTIONAL_TAB).register(output -> {
			output.accept(MILITARY_FLAG);
			output.accept(GUN_TABLE);
			output.accept(GATE);
		});
		CreativeModeTabEvents.modifyOutputEvent(COMBAT_TAB).register(output -> {
			output.accept(PISTOL);
			output.accept(MUSKET);
			output.accept(BLUNDERBUSS);
			output.accept(REVOLVER);
			output.accept(RIFLE);
			output.accept(SNIPER_RIFLE);
			output.accept(MACHINE_GUN);
			output.accept(SUBMACHINE_GUN);
			output.accept(ASSAULT_RIFLE);
			output.accept(PAPER_CARTRIDGE);
		});
	}
}
