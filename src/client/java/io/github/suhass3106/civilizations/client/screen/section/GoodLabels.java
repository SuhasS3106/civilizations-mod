package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class GoodLabels {
	private GoodLabels() {
	}

	static Item icon(String good) {
		return switch (good) {
			case Goods.WOOD -> Items.OAK_LOG;
			case Goods.ORE -> Items.IRON_ORE;
			case Goods.METAL -> Items.IRON_INGOT;
			case Goods.COINS -> Items.GOLD_INGOT;
			default -> BuiltInRegistries.ITEM.getValue(Identifier.parse(good));
		};
	}

	public static Component name(String good) {
		return switch (good) {
			case Goods.WOOD -> Component.translatable("civilizations.good.wood");
			case Goods.ORE -> Component.translatable("civilizations.good.ore");
			case Goods.METAL -> Component.translatable("civilizations.good.metal");
			case Goods.COINS -> Component.translatable("civilizations.good.coins");
			default -> Component.translatable(icon(good).getDescriptionId());
		};
	}

	static Component costs(List<ViewPart.CostRow> rows) {
		Component text = Component.empty();
		for (int i = 0; i < rows.size(); i++) {
			ViewPart.CostRow row = rows.get(i);
			if (i > 0) {
				text = text.copy().append(", ");
			}
			text = text.copy().append(Component.literal(row.amount() + " ")).append(name(row.good()));
		}
		return text;
	}
}
