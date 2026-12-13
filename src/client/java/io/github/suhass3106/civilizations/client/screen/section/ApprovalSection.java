package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Positioning;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import net.minecraft.network.chat.Component;

public final class ApprovalSection {
	private static final int BAR_WIDTH = 240;
	private static final int BAR_HEIGHT = 8;

	private ApprovalSection() {
	}

	public static FlowLayout build(RealmView view) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.ApprovalPart part = view.approval();
		FlowLayout root = Sections.column(4);
		root.child(Sections.text(theme, "accent", "civilizations.approval.value", Math.round(part.value())));
		root.child(barWithMarks(theme, part));
		root.child(Sections.text(theme, "ink_muted", "civilizations.approval.limits",
			Math.round(part.strikeThreshold()), Math.round(part.emigrationThreshold())));
		part.breakdown().factors().forEach(line -> root.child(Sections.text(theme,
			line.positive() ? "positive" : "negative", "civilizations.approval.factor",
			Component.translatableWithFallback("civilizations.approval." + line.key(), line.key()),
			Math.round(line.contribution()), Math.round(line.max()))));
		part.breakdown().events().forEach(event -> root.child(Sections.text(theme,
			event.current() >= 0 ? "positive" : "negative", "civilizations.approval.event",
			Component.translatableWithFallback("civilizations.event." + event.key(), event.key()),
			Math.round(event.current()))));
		return root;
	}

	private static FlowLayout barWithMarks(Theme theme, ViewPart.ApprovalPart part) {
		Meters.Tier tier = Meters.approvalTier(part.value(), part.strikeThreshold());
		FlowLayout holder = UIContainers.verticalFlow(Sizing.fixed(BAR_WIDTH), Sizing.fixed(BAR_HEIGHT));
		holder.child(Sections.bar(theme, BAR_WIDTH, BAR_HEIGHT, Meters.percent(Math.round(part.value()), 100),
			Sections.tierToken(tier)));
		holder.child(mark(theme, part.strikeThreshold()));
		holder.child(mark(theme, part.emigrationThreshold()));
		return holder;
	}

	private static FlowLayout mark(Theme theme, double threshold) {
		FlowLayout mark = UIContainers.verticalFlow(Sizing.fixed(1), Sizing.fixed(BAR_HEIGHT));
		mark.surface(Surface.flat(theme.colour("ink")));
		mark.positioning(Positioning.absolute((int) (BAR_WIDTH * threshold / 100), 0));
		return mark;
	}
}
