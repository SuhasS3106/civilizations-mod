package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.sim.ApprovalBreakdown;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.ItemComponent;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Positioning;
import io.wispforest.owo.ui.core.Sizing;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class ApprovalSection {
	private static final int BAR_WIDTH = Sections.ROW_WIDTH;
	private static final int BAR_HEIGHT = 10;
	private static final int METER_TOP = 3;
	private static final int LABEL_TOP = BAR_HEIGHT + 7;
	private static final int LINE_HEIGHT = 9;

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
		root.child(Sections.scroll(height, list));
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

	private static FlowLayout meter(Theme theme, ViewPart.ApprovalPart part, Meters.Tier tier) {
		FlowLayout holder = UIContainers.verticalFlow(Sizing.fixed(BAR_WIDTH),
			Sizing.fixed(METER_TOP + LABEL_TOP + LINE_HEIGHT));
		holder.padding(Insets.top(METER_TOP));
		holder.child(Sections.bar(theme, BAR_WIDTH, BAR_HEIGHT,
			Meters.percent(Math.round(part.value()), 100), Sections.tierToken(tier)));
		mark(theme, holder, "civilizations.approval.emigration", part.emigrationThreshold(), true);
		mark(theme, holder, "civilizations.approval.strike", part.strikeThreshold(), false);
		return holder;
	}

	private static void mark(Theme theme, FlowLayout holder, String key, double threshold, boolean before) {
		int x = (int) (BAR_WIDTH * threshold / 100);
		FlowLayout line = Sections.block(theme, "ink", 1, BAR_HEIGHT + 4);
		line.positioning(Positioning.absolute(x, 1));
		holder.child(line);
		Component text = Component.translatable(key, Math.round(threshold));
		LabelComponent label = Sections.text(theme, "ink_muted", text);
		int width = Minecraft.getInstance().font.width(text);
		label.positioning(Positioning.absolute(before ? Math.max(0, x - width - 2) : x + 3, LABEL_TOP));
		holder.child(label);
	}

	private static FlowLayout factor(Theme theme, ApprovalBreakdown.Line line, int index) {
		FlowLayout row = Sections.stripedRow(theme, index, 20, 0);
		ItemComponent icon = Sections.icon(item(line.key()), 16);
		icon.margins(Insets.right(5));
		row.child(icon);
		row.child(Sections.cell(theme, "ink",
			Component.translatableWithFallback("civilizations.approval." + line.key(), line.key()), 86));
		row.child(Sections.bar(theme, 180, 6,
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
