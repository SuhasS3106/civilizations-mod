package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.network.CivPayloads.Price;
import io.github.suhass3106.civilizations.sim.Ids;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.ui.ReadableIds;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class GoodLabels {
	public static final String FOOD = "civilizations:food";
	public static final String ENERGY = "civilizations:energy";

	private GoodLabels() {
	}

	public static Item icon(String good) {
		return switch (good) {
			case FOOD -> Items.BREAD;
			case ENERGY -> Items.LAVA_BUCKET;
			case Goods.WOOD -> Items.OAK_LOG;
			case Goods.ORE -> Items.IRON_ORE;
			case Goods.METAL -> Items.IRON_INGOT;
			case Goods.POWDER -> Items.GUNPOWDER;
			case Goods.COAL -> Items.COAL;
			case Goods.OIL -> Items.INK_SAC;
			case Goods.STEEL -> Items.NETHERITE_INGOT;
			case Goods.FUEL -> Items.BLAZE_POWDER;
			case Goods.ELECTRONICS -> Items.COMPARATOR;
			case Goods.COINS -> Items.GOLD_INGOT;
			default -> BuiltInRegistries.ITEM.getValue(Identifier.parse(good));
		};
	}

	public static Component name(String good) {
		return switch (good) {
			case Goods.WOOD -> Component.translatable("civilizations.good.wood");
			case Goods.ORE -> Component.translatable("civilizations.good.ore");
			case Goods.METAL -> Component.translatable("civilizations.good.metal");
			case Goods.POWDER -> Component.translatable("civilizations.good.powder");
			case Goods.COAL -> Component.translatable("civilizations.good.coal");
			case Goods.OIL -> Component.translatable("civilizations.good.oil");
			case Goods.STEEL -> Component.translatable("civilizations.good.steel");
			case Goods.FUEL -> Component.translatable("civilizations.good.fuel");
			case Goods.ELECTRONICS -> Component.translatable("civilizations.good.electronics");
			case Goods.WOOL -> Component.translatable("civilizations.good.wool");
			case Goods.FABRIC -> Component.translatable("civilizations.good.fabric");
			case Goods.WATER -> Component.translatable("civilizations.good.water");
			case Goods.LIGHT_AMMUNITION -> Component.translatable("civilizations.good.light_ammunition");
			case Goods.HEAVY_AMMUNITION -> Component.translatable("civilizations.good.heavy_ammunition");
			case Goods.COINS -> Component.translatable("civilizations.good.coins");
			case FOOD -> Component.translatable("civilizations.good.food");
			case ENERGY -> Component.translatable("civilizations.good.energy");
			default -> unknownName(good);
		};
	}

	private static Component unknownName(String good) {
		Item item = icon(good);
		if (item != Items.AIR) {
			return Component.translatable(item.getDescriptionId());
		}
		return Component.translatableWithFallback("civilizations.good." + Ids.path(good), readable(good));
	}

	public static String readable(String good) {
		return ReadableIds.of(good);
	}

	static Component costs(List<ViewPart.CostRow> rows) {
		return prices(rows.stream().map(row -> new Price(row.good(), row.amount())).toList());
	}

	public static Component prices(List<Price> prices) {
		MutableComponent text = Component.empty();
		for (Price price : prices) {
			if (!text.getSiblings().isEmpty()) {
				text.append(", ");
			}
			text.append(price.amount() + " ").append(name(price.good()));
		}
		return text;
	}
}
