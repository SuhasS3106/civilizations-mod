package io.github.suhass3106.civilizations.military.gun;

import io.github.suhass3106.civilizations.CivilizationsMod;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

public record StockRecipe(ShapedRecipe shaped) implements CraftingRecipe {
	private static final RecipeSerializer<StockRecipe> SERIALIZER = Registry.register(BuiltInRegistries.RECIPE_SERIALIZER,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "gun_stock"),
		new RecipeSerializer<>(ShapedRecipe.MAP_CODEC.xmap(StockRecipe::new, StockRecipe::shaped),
			ShapedRecipe.STREAM_CODEC.map(StockRecipe::new, StockRecipe::shaped)));

	public static void register() {
	}

	@Override
	public boolean matches(CraftingInput input, Level level) {
		return shaped.matches(input, level);
	}

	@Override
	public ItemStack assemble(CraftingInput input) {
		ItemStack stock = shaped.assemble(input);
		input.items().stream().filter(wood -> !wood.isEmpty()).findFirst()
			.ifPresent(wood -> stock.set(GunParts.WOOD, GunParts.id(wood.getItem())));
		return stock;
	}

	@Override
	public RecipeSerializer<StockRecipe> getSerializer() {
		return SERIALIZER;
	}

	@Override
	public String group() {
		return shaped.group();
	}

	@Override
	public CraftingBookCategory category() {
		return shaped.category();
	}

	@Override
	public boolean showNotification() {
		return shaped.showNotification();
	}

	@Override
	public PlacementInfo placementInfo() {
		return shaped.placementInfo();
	}

	@Override
	public List<RecipeDisplay> display() {
		return shaped.display();
	}
}
