package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTaxRate;
import io.github.suhass3106.civilizations.sim.DayAccount;
import io.github.suhass3106.civilizations.sim.Taxes;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Positioning;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class TreasurySection {
	private static final double STEP = 0.05;
	private static final int DAYS = 7;
	private static final int SLOTS_PER_ROW = 14;
	private static final int BALANCE_WIDTH = 166;
	private static final int CARD_GAP = 8;

	private TreasurySection() {
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.TreasuryPart part = view.treasury();
		FlowLayout list = Sections.column(5);
		FlowLayout cards = Sections.row(CARD_GAP);
		cards.child(balance(theme, part.balance()));
		cards.child(tax(theme, part.taxRate()));
		list.child(cards);
		FlowLayout money = Sections.row(0);
		money.verticalAlignment(VerticalAlignment.TOP);
		money.child(forecast(theme, part.forecast()));
		money.child(history(theme, part.ledger()));
		list.child(money);
		list.child(stockpile(theme, part));
		list.child(Sections.cell(theme, "ink_muted", Component.translatable(part.seatIsBell()
			? "civilizations.treasury.hint_bell" : "civilizations.treasury.hint_ledger", part.emeraldRate()),
			Sections.ROW_WIDTH));
		FlowLayout root = Sections.column(0);
		root.child(Sections.scroll(height, list));
		return root;
	}

	private static FlowLayout balance(Theme theme, long balance) {
		FlowLayout card = Sections.fixedRow(BALANCE_WIDTH, 44, 8);
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.left(8));
		card.child(Sections.icon(Items.GOLD_INGOT, 28));
		FlowLayout words = Sections.column(4);
		words.child(Sections.big(theme, "ink", Component.literal(String.format(Locale.ROOT, "%,d", balance)), 2));
		words.child(Sections.text(theme, "ink_muted", "civilizations.treasury.crowns"));
		card.child(words);
		return card;
	}

	private static FlowLayout tax(Theme theme, double rate) {
		FlowLayout card = Sections.card(theme, 172, 44);
		card.child(Sections.text(theme, "ink_muted", "civilizations.treasury.tax_label"));
		FlowLayout row = Sections.row(8);
		row.child(Sections.button(Component.literal("-"), 18, 18, () -> send(rate - STEP)));
		LabelComponent value = Sections.cell(theme, "ink",
			Component.literal(Math.round(rate * 100) + "%"), 40);
		value.horizontalTextAlignment(HorizontalAlignment.CENTER);
		row.child(value);
		row.child(Sections.button(Component.literal("+"), 18, 18, () -> send(rate + STEP)));
		card.child(row);
		return card;
	}

	private static FlowLayout forecast(Theme theme, DayAccount forecast) {
		FlowLayout column = Sections.column(3);
		column.horizontalSizing(Sizing.fixed(BALANCE_WIDTH + CARD_GAP));
		column.child(Sections.text(theme, "head", "civilizations.treasury.tomorrow"));
		column.child(line(theme, "taxes", forecast.taxes()));
		column.child(line(theme, "levy", forecast.levy()));
		column.child(line(theme, "paid", -forecast.paid()));
		column.child(Sections.rule(theme, 150));
		column.child(line(theme, "net", forecast.net()));
		return column;
	}

	private static FlowLayout line(Theme theme, String key, long amount) {
		FlowLayout line = Sections.row(0);
		line.child(Sections.cell(theme, "ink", Component.translatable("civilizations.treasury." + key), 90));
		line.child(Sections.cellRight(theme, amount < 0 ? "negative" : "positive",
			Component.literal(String.format(Locale.ROOT, "%+,d", amount)), 60));
		return line;
	}

	private static FlowLayout history(Theme theme, List<DayAccount> ledger) {
		FlowLayout column = Sections.column(3);
		column.child(Sections.text(theme, "head", "civilizations.realm.ledger"));
		if (ledger.isEmpty()) {
			column.child(Sections.text(theme, "ink_muted", "civilizations.treasury.no_days"));
			return column;
		}
		List<DayAccount> recent = ledger.subList(Math.max(0, ledger.size() - DAYS), ledger.size());
		column.child(Sections.chart(theme, recent, 22, 3, 18, true));
		return column;
	}

	private static FlowLayout stockpile(Theme theme, ViewPart.TreasuryPart part) {
		FlowLayout column = Sections.column(3);
		long used = part.stockpile().values().stream().mapToLong(Long::longValue).sum();
		column.child(Sections.text(theme, "head", "civilizations.treasury.stockpile_used", used, part.capacity()));
		FlowLayout row = Sections.row(2);
		int filled = 0;
		for (Map.Entry<String, Long> entry : part.stockpile().entrySet()) {
			if (filled == SLOTS_PER_ROW) {
				column.child(row);
				row = Sections.row(2);
				filled = 0;
			}
			row.child(slot(theme, entry.getKey(), entry.getValue()));
			filled++;
		}
		column.child(row);
		return column;
	}

	private static FlowLayout slot(Theme theme, String id, long count) {
		FlowLayout slot = UIContainers.verticalFlow(Sizing.fixed(22), Sizing.fixed(22));
		slot.surface(Sections.boxed(theme, "stripe", "edge"));
		slot.padding(Insets.of(3));
		slot.allowOverflow(true);
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
		slot.child(Sections.icon(item, 16));
		LabelComponent number = Sections.cellRight(theme, "banner_text",
			Component.literal(String.valueOf(count)), 20);
		number.shadow(true);
		number.positioning(Positioning.absolute(-2, 10));
		slot.child(number);
		slot.tooltip(Component.translatable(item.getDescriptionId()));
		return slot;
	}

	private static void send(double rate) {
		double clamped = Math.max(0, Math.min(Taxes.MAX_TAX_RATE, rate));
		ClientPlayNetworking.send(new SetTaxRate(Math.round(clamped / STEP) * STEP));
	}
}
