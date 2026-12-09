package io.github.suhass3106.civilizations.economy;

import io.github.suhass3106.civilizations.CivilizationsMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;

public final class CivItems {
	private static final ResourceKey<Item> CROWN_KEY =
		ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "crown"));
	private static final ResourceKey<CreativeModeTab> INGREDIENTS_TAB =
		ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.withDefaultNamespace("ingredients"));

	public static final Item CROWN = Registry.register(
		BuiltInRegistries.ITEM, CROWN_KEY, new Item(new Item.Properties().setId(CROWN_KEY).stacksTo(64)));

	private CivItems() {
	}

	public static void register() {
		CreativeModeTabEvents.modifyOutputEvent(INGREDIENTS_TAB).register(output -> output.accept(CROWN));
	}
}
