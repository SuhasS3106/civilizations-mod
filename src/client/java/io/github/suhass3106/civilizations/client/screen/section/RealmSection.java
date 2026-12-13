package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.MapComponent;
import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.ChronicleText;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import net.minecraft.network.chat.Component;

public final class RealmSection {
	private static final int MAP_SIDE = 150;
	private static final int COLUMN = 110;
	private static final int CHART_HEIGHT = 18;
	private static final int CHRONICLE_LINES = 4;

	private RealmSection() {
	}

	public static FlowLayout build(RealmView view) {
		Theme theme = Theme.forEra(view.header().era());
		FlowLayout root = UIContainers.horizontalFlow(Sizing.fill(), Sizing.fill());
		root.gap(6);
		root.child(left(view, theme));
		root.child(new MapComponent(MAP_SIDE, view.map(), view.markers(), view.build().jobs(), theme));
		root.child(right(view, theme));
		return root;
	}

	private static FlowLayout left(RealmView view, Theme theme) {
		ViewPart.Header header = view.header();
		FlowLayout card = Sections.panel(theme, Sizing.fixed(COLUMN), Sizing.content());
		card.child(Sections.text(theme, "ink", Component.literal(header.villageName())));
		int approval = (int) Math.round(header.approval());
		Meters.Tier tier = Meters.approvalTier(header.approval(), view.approval().strikeThreshold());
		card.child(Sections.text(theme, "ink_muted", "civilizations.realm.approval", approval));
		card.child(Sections.bar(theme, COLUMN - 10, 5, Meters.percent(approval, 100), Sections.tierToken(tier)));
		header.stage().ifPresent(stage -> card.child(Sections.text(theme, "ink",
			"civilizations.stage." + stage.name().toLowerCase(java.util.Locale.ROOT))));
		FlowLayout chronicle = Sections.column(1);
		int from = Math.max(0, header.chronicle().size() - CHRONICLE_LINES);
		for (String entry : header.chronicle().subList(from, header.chronicle().size())) {
			String text = ChronicleText.format(entry,
				id -> Component.translatable("civilizations.building." + Sections.shortId(id)).getString());
			chronicle.child(Sections.text(theme, "ink_muted", Component.literal(text)));
		}
		card.child(chronicle);
		return card;
	}

	private static FlowLayout right(RealmView view, Theme theme) {
		ViewPart.Header header = view.header();
		ViewPart.TreasuryPart treasury = view.treasury();
		FlowLayout column = Sections.panel(theme, Sizing.fixed(COLUMN), Sizing.content());
		column.child(Sections.text(theme, "accent", "civilizations.realm.treasury", header.coins()));
		column.child(Sections.text(theme, "ink", "civilizations.realm.population", header.living(), header.beds()));
		int food = Meters.percent(treasury.forecast().foodProduced(), treasury.forecast().foodEaten());
		column.child(Sections.text(theme, "ink_muted", "civilizations.realm.food", food));
		column.child(Sections.bar(theme, COLUMN - 10, 5, food, "positive"));
		int beds = Meters.percent(header.living(), header.beds());
		column.child(Sections.text(theme, "ink_muted", "civilizations.realm.beds", beds));
		column.child(Sections.bar(theme, COLUMN - 10, 5, beds, beds >= 100 ? "negative" : "accent"));
		column.child(Sections.text(theme, "ink", "civilizations.realm.ledger"));
		column.child(chart(treasury, theme));
		return column;
	}

	private static FlowLayout chart(ViewPart.TreasuryPart treasury, Theme theme) {
		FlowLayout chart = UIContainers.horizontalFlow(Sizing.fixed(COLUMN - 10),
			Sizing.fixed(CHART_HEIGHT * 2));
		chart.gap(2);
		int[] bars = Meters.ledgerBars(treasury.ledger(), CHART_HEIGHT);
		for (int bar : bars) {
			FlowLayout up = UIContainers.verticalFlow(Sizing.fixed(8), Sizing.fixed(CHART_HEIGHT));
			up.verticalAlignment(VerticalAlignment.BOTTOM);
			FlowLayout down = UIContainers.verticalFlow(Sizing.fixed(8), Sizing.fixed(CHART_HEIGHT));
			if (bar > 0) {
				up.child(block(theme, 8, bar, "positive"));
			} else if (bar < 0) {
				down.child(block(theme, 8, -bar, "negative"));
			}
			FlowLayout day = UIContainers.verticalFlow(Sizing.fixed(8), Sizing.fixed(CHART_HEIGHT * 2));
			day.child(up);
			day.child(down);
			chart.child(day);
		}
		return chart;
	}

	private static FlowLayout block(Theme theme, int width, int height, String token) {
		FlowLayout block = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.fixed(height));
		block.surface(Surface.flat(theme.colour(token)));
		return block;
	}
}
