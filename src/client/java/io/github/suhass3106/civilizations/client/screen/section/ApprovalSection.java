package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Gauge;
import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.sim.ApprovalBreakdown;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.ItemComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Insets;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class ApprovalSection {
	private static final int BAR_WIDTH = Sections.ROW_WIDTH;
	private static final int BAR_HEIGHT = 12;
	private static final int METER_TOP = 3;
	private static final int SEGMENTS = 10;
	private static final float LEAVE_TINT = 0.45f;
	private static final float STRIKE_TINT = 0.4f;
	private static final int FACTOR_BAR_WIDTH = 180;

	private ApprovalSection() {
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.ApprovalPart part = view.approval();
		Meters.Tier tier = Meters.approvalTier(part.value(), part.strikeThreshold());
		FlowLayout list = Sections.column(3);
		list.child(summary(theme, part, tier));
		list.child(meter(theme, part, tier));
		list.child(Sections.text(theme, "head", "civilizations.approval.shapes"));
		List<ApprovalBreakdown.Line> factors = part.breakdown().factors();
		for (int i = 0; i < factors.size(); i++) {
			list.child(factor(theme, factors.get(i), i));
		}
		part.breakdown().events().forEach(event -> list.child(Sections.text(theme,
			event.current() >= 0 ? "positive" : "negative", "civilizations.approval.event",
			Component.translatableWithFallback("civilizations.event." + event.key(), event.key()),
			Math.round(event.current()))));
		FlowLayout root = Sections.column(0);
		root.child(Sections.scroll(theme, height, list));
		return root;
	}

	private static FlowLayout summary(Theme theme, ViewPart.ApprovalPart part, Meters.Tier tier) {
		FlowLayout row = Sections.row(10);
		String token = tier == Meters.Tier.ACCENT ? "head" : Sections.tierToken(tier);
		row.child(Sections.big(theme, token, Component.literal(Math.round(part.value()) + "%"), 3));
		FlowLayout words = Sections.column(3);
		words.child(Sections.text(theme, "head", "civilizations.section.approval"));
		words.child(Sections.text(theme, "ink_muted", "civilizations.approval.state."
			+ switch (tier) {
				case POSITIVE -> "content";
				case ACCENT -> "restless";
				case NEGATIVE -> "striking";
			}));
		row.child(words);
		return row;
	}

	private static Gauge meter(Theme theme, ViewPart.ApprovalPart part, Meters.Tier tier) {
		int leave = (int) Math.round(part.emigrationThreshold());
		int strike = (int) Math.round(part.strikeThreshold());
		Gauge gauge = Sections.bar(theme, BAR_WIDTH, BAR_HEIGHT,
			Meters.percent(Math.round(part.value()), 100), Sections.tierToken(tier))
			.segments(SEGMENTS)
			.zone(0, leave, "negative", LEAVE_TINT)
			.zone(leave, strike, "accent", STRIKE_TINT)
			.mark(leave, Component.translatable("civilizations.approval.emigration", leave))
			.mark(strike, Component.translatable("civilizations.approval.strike", strike));
		gauge.margins(Insets.top(METER_TOP));
		return gauge;
	}

	private static FlowLayout factor(Theme theme, ApprovalBreakdown.Line line, int index) {
		FlowLayout row = Sections.stripedRow(theme, index, 20, 0);
		ItemComponent icon = Sections.icon(item(line.key()), 16);
		icon.margins(Insets.right(5));
		row.child(icon);
		row.child(Sections.cell(theme, "ink",
			Component.translatableWithFallback("civilizations.approval." + line.key(), line.key()), 86));
		row.child(Sections.bar(theme, FACTOR_BAR_WIDTH, Sections.SLIM_BAR,
			Meters.percent(Math.round(line.contribution()), Math.round(line.max())),
			line.positive() ? "positive" : "negative"));
		row.child(Sections.cellRight(theme, "ink",
			Component.literal(Math.round(line.contribution()) + " / " + Math.round(line.max())), 48));
		return row;
	}

	private static Item item(String key) {
		return switch (key) {
			case "food" -> Items.BREAD;
			case "beds" -> Items.OAK_DOOR;
			case "employment" -> Items.IRON_HOE;
			case "tax" -> Items.GOLD_INGOT;
			default -> Items.WRITABLE_BOOK;
		};
	}
}
