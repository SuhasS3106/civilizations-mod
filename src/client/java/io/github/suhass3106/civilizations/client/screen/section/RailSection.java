package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.container.FlowLayout;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class RailSection {
	private static final int ROW_HEIGHT = 14;
	private static final int ROUTE_WIDTH = 148;
	private static final int STATUS_WIDTH = 68;
	private static final int COST_WIDTH = 72;

	private RailSection() {
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		FlowLayout list = Sections.column(3);
		list.child(Sections.text(theme, "head", "civilizations.section.rail"));
		if (view.lines().lines().isEmpty()) {
			list.child(Sections.text(theme, "ink_muted", "civilizations.rail.none"));
		}
		int index = 0;
		for (ViewPart.LineRow line : view.lines().lines()) {
			list.child(line(theme, line, index++));
			for (ViewPart.TrainRow train : line.trains()) {
				list.child(Sections.text(theme, "ink_muted", "civilizations.rail.train", train.trainId(),
					Component.translatable("civilizations.rail.phase." + train.phase().name().toLowerCase(Locale.ROOT)),
					train.food(), train.cargo().values().stream().mapToLong(Long::longValue).sum(),
					train.passengers()));
			}
		}
		FlowLayout root = Sections.column(0);
		root.child(Sections.scroll(height, list));
		return root;
	}

	private static FlowLayout line(Theme theme, ViewPart.LineRow line, int index) {
		FlowLayout row = Sections.stripedRow(theme, index, ROW_HEIGHT, 6);
		row.child(Sections.cell(theme, "ink", Component.translatable("civilizations.rail.route", line.from(), line.to()),
			ROUTE_WIDTH));
		row.child(Sections.cell(theme, "ink_muted",
			Component.translatable("civilizations.rail.status." + line.status().name().toLowerCase(Locale.ROOT)),
			STATUS_WIDTH));
		row.child(Sections.cellRight(theme, "ink_muted",
			Component.translatable("civilizations.rail.cost", line.cost()), COST_WIDTH));
		int built = Meters.percent((long) line.builtDistance(), (long) Math.max(1, line.length()));
		row.child(Sections.cellRight(theme, "ink", Component.literal(built + "%"), 38));
		return row;
	}
}
