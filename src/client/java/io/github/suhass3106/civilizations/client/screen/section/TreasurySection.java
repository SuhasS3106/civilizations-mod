package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTaxRate;
import io.github.suhass3106.civilizations.sim.DayAccount;
import io.github.suhass3106.civilizations.sim.Taxes;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Sizing;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class TreasurySection {
	private static final double STEP = 0.05;
	private static final int LIST_HEIGHT = 150;

	private TreasurySection() {
	}

	public static FlowLayout build(RealmView view) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.TreasuryPart part = view.treasury();
		FlowLayout list = Sections.column(3);
		list.child(Sections.text(theme, "accent", "civilizations.treasury.balance", part.balance()));
		list.child(taxRow(theme, part.taxRate()));
		DayAccount forecast = part.forecast();
		list.child(Sections.text(theme, "ink", "civilizations.treasury.forecast", forecast.taxes(), forecast.levy(),
			forecast.paid(), forecast.net()));
		list.child(Sections.text(theme, "accent", "civilizations.treasury.ledger"));
		for (DayAccount day : part.ledger()) {
			list.child(Sections.text(theme, day.net() >= 0 ? "positive" : "negative",
				"civilizations.treasury.day", day.day(), day.net()));
		}
		list.child(Sections.text(theme, "accent", "civilizations.treasury.stockpile", part.capacity()));
		part.stockpile().forEach((item, count) ->
			list.child(Sections.text(theme, "ink", Component.literal(item + ": " + count))));
		list.child(Sections.text(theme, "ink_muted", part.seatIsBell() ? "civilizations.treasury.hint_bell"
			: "civilizations.treasury.hint_ledger", part.emeraldRate()));
		FlowLayout root = Sections.column(0);
		root.horizontalSizing(Sizing.fill());
		root.child(UIContainers.verticalScroll(Sizing.fill(), Sizing.fixed(LIST_HEIGHT), list));
		return root;
	}

	private static FlowLayout taxRow(Theme theme, double rate) {
		FlowLayout row = Sections.row(4);
		row.child(Sections.text(theme, "ink", "civilizations.treasury.tax", Math.round(rate * 100)));
		row.child(Sections.button(Component.literal("-"), () -> send(rate - STEP)));
		row.child(Sections.button(Component.literal("+"), () -> send(rate + STEP)));
		return row;
	}

	private static void send(double rate) {
		double clamped = Math.max(0, Math.min(Taxes.MAX_TAX_RATE, rate));
		ClientPlayNetworking.send(new SetTaxRate(Math.round(clamped / STEP) * STEP));
	}
}
