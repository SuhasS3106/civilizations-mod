package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.hud.Amounts;
import io.github.suhass3106.civilizations.client.screen.section.GoodLabels;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ResourceTally;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

final class ResourceStrip {
	static final int HEIGHT = 18;
	private static final int ICON = 14;
	private static final int GAP = 3;
	private static final int RATE_FROM_WIDTH = 66;

	private record Entry(Item icon, String token, Component amount, long perDay, Component name) {
	}

	private ResourceStrip() {
	}

	static boolean changes(ViewPart part) {
		return part instanceof ViewPart.Header || part instanceof ViewPart.TreasuryPart
			|| part instanceof ViewPart.ResourcesPart;
	}

	static FlowLayout empty(Theme theme, int width) {
		FlowLayout strip = Sections.fixedRow(width, HEIGHT, 0);
		strip.surface(Sections.boxed(theme, "tab", "frame_edge"));
		return strip;
	}

	static void fill(FlowLayout strip, Theme theme, RealmView view, int width) {
		strip.clearChildren();
		List<Entry> entries = entries(view);
		int cell = width / entries.size();
		entries.forEach(entry -> strip.child(cell(theme, entry, cell)));
	}

	private static List<Entry> entries(RealmView view) {
		ViewPart.ResourcesPart part = view.resources();
		String storageToken = ResourceTally.nearlyFull(part.stored(), part.capacity()) ? "banner_bad" : "banner_text";
		return List.of(
			entry(Goods.COINS, view.header().coins(), view.treasury().forecast().net()),
			entry(GoodLabels.FOOD, view.header().food(), view.header().foodDelta()),
			entry(Goods.WOOD, part.amount(Goods.WOOD), part.flow(Goods.WOOD).net()),
			entry(Goods.ORE, part.amount(Goods.ORE), part.flow(Goods.ORE).net()),
			entry(Goods.METAL, part.amount(Goods.METAL), part.flow(Goods.METAL).net()),
			new Entry(Items.CHEST, storageToken, Component.literal(Amounts.compact(part.stored()) + "/"
				+ Amounts.compact(part.capacity())), 0, Component.translatable("civilizations.resources.storage")));
	}

	private static Entry entry(String good, long amount, long perDay) {
		return new Entry(GoodLabels.icon(good), "banner_text", Component.literal(Amounts.compact(amount)), perDay,
			GoodLabels.name(good));
	}

	private static FlowLayout cell(Theme theme, Entry entry, int width) {
		FlowLayout cell = Sections.fixedRow(width, HEIGHT, GAP);
		cell.horizontalAlignment(HorizontalAlignment.CENTER);
		cell.child(Sections.icon(entry.icon(), ICON));
		LabelComponent amount = Sections.text(theme, entry.token(), entry.amount());
		cell.child(amount);
		Component rate = Component.translatable("civilizations.resources.per_day", Amounts.signed(entry.perDay()));
		if (entry.perDay() != 0 && width >= RATE_FROM_WIDTH) {
			cell.child(Sections.text(theme, entry.perDay() > 0 ? "hud_gain" : "banner_bad",
				Component.literal(Amounts.signed(entry.perDay()))));
		}
		cell.tooltip(entry.perDay() == 0 ? List.of(entry.name()) : List.of(entry.name(), rate));
		return cell;
	}
}
