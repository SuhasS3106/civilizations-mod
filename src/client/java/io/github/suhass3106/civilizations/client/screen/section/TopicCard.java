package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.screen.TopicTreeComponent;
import io.github.suhass3106.civilizations.client.theme.Shade;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.client.theme.TopicIcons;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Missing;
import io.github.suhass3106.civilizations.ui.view.ViewPart.CostRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicState;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

final class TopicCard {
	private static final int ICON = 16;
	private static final int SLOT = 24;
	private static final int GAP = 4;
	private static final int BADGE_HEIGHT = 13;
	private static final int BADGE_MARK = 3;
	private static final float BADGE_TINT = 0.22f;
	private static final int PROGRESS_HEIGHT = 7;
	private static final int STOCK_HEIGHT = 4;

	private final Theme theme;
	private final TopicIcons icons;
	private final int width;

	TopicCard(Theme theme, TopicIcons icons, int width) {
		this.theme = theme;
		this.icons = icons;
		this.width = width;
	}

	void describe(FlowLayout words, TopicRow topic, int percent) {
		words.child(title(topic));
		words.child(badge(topic.state()));
		if (topic.state() == TopicState.ACTIVE) {
			words.child(Sections.bar(theme, width, PROGRESS_HEIGHT, percent, "positive"));
		}
		List<Missing> missing = topic.missing().stream().filter(m -> m.kind() != Missing.Kind.GOODS).toList();
		if (!missing.isEmpty()) {
			heading(words, "civilizations.research.missing");
			missing.forEach(m -> entry(words, icon(m), "negative", text(m)));
		}
		heading(words, "civilizations.research.price");
		entry(words, Items.CLOCK, "ink", Component.translatable("civilizations.research.hours", topic.hours()));
		topic.cost().forEach(cost -> cost(words, cost));
		if (!topic.unlocks().isEmpty()) {
			heading(words, "civilizations.research.unlocks");
			topic.unlocks().forEach(id -> entry(words, unlockIcon(topic, id), "ink", Sections.buildingName(id)));
		}
	}

	void heading(FlowLayout words, String key) {
		FlowLayout heading = Sections.column(1);
		heading.margins(Insets.top(GAP));
		heading.child(Sections.cell(theme, "head", Component.translatable(key), width));
		heading.child(Sections.rule(theme, width));
		words.child(heading);
	}

	void topicEntry(FlowLayout words, String topicId, Component text) {
		entry(words, icons.of(topicId).getItem(), "ink", text);
	}

	private void entry(FlowLayout words, Item icon, String token, Component text) {
		FlowLayout row = Sections.row(GAP);
		row.child(Sections.icon(icon, ICON));
		row.child(Sections.cell(theme, token, text, width - ICON - GAP));
		words.child(row);
	}

	private FlowLayout title(TopicRow topic) {
		FlowLayout slot = Sections.block(theme, "panel", SLOT, SLOT);
		slot.surface(Sections.boxed(theme, "panel", "edge"));
		slot.horizontalAlignment(HorizontalAlignment.CENTER);
		slot.verticalAlignment(VerticalAlignment.CENTER);
		slot.child(Sections.icon(icons.of(topic.id()).getItem(), ICON));
		FlowLayout title = Sections.row(GAP);
		title.child(slot);
		title.child(Sections.cell(theme, "head", TopicTreeComponent.name(topic.id()), width - SLOT - GAP));
		return title;
	}

	private FlowLayout badge(TopicState state) {
		String token = stateToken(state);
		FlowLayout badge = Sections.fixedRow(width, BADGE_HEIGHT, GAP);
		badge.surface(Surface.flat(Shade.mix(theme.colour("card"), theme.colour(token), BADGE_TINT)));
		badge.child(Sections.block(theme, token, BADGE_MARK, BADGE_HEIGHT));
		badge.child(Sections.text(theme, "ink",
			Component.translatable("civilizations.research.state." + state.name().toLowerCase(Locale.ROOT))));
		return badge;
	}

	private static String stateToken(TopicState state) {
		return switch (state) {
			case FINISHED -> "topic_finished";
			case ACTIVE, OPEN -> "positive";
			case QUEUED -> "topic_queued";
			case LOCKED -> "topic_locked";
		};
	}

	private void cost(FlowLayout words, CostRow cost) {
		boolean enough = cost.have() >= cost.amount();
		String token = enough ? "ink" : "negative";
		Component amount = Component.literal(String.format(Locale.ROOT, "%,d", cost.amount()));
		int amountWidth = Minecraft.getInstance().font.width(amount) + 1;
		int nameWidth = width - ICON - 2 * GAP - amountWidth;
		FlowLayout row = Sections.row(GAP);
		row.child(Sections.icon(GoodLabels.icon(cost.good()), ICON));
		row.child(Sections.cell(theme, token, GoodLabels.name(cost.good()), nameWidth));
		row.child(Sections.cellRight(theme, token, amount, amountWidth));
		words.child(row);
		if (!enough) {
			int percent = (int) (100 * cost.have() / cost.amount());
			words.child(Sections.bar(theme, width, STOCK_HEIGHT, percent, "negative"));
			Sections.explain(row, Component.translatable("civilizations.research.stock", cost.have(), cost.amount()));
		}
	}

	private Item unlockIcon(TopicRow topic, String id) {
		return BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).orElseGet(() -> {
			Item building = Sections.buildingItem(id);
			return building == Items.BRICKS ? icons.of(topic.id()).getItem() : building;
		});
	}

	private Item icon(Missing missing) {
		return switch (missing.kind()) {
			case ERA -> Items.BELL;
			case TOPIC -> icons.of(missing.what()).getItem();
			case KNOWLEDGE -> Items.EXPERIENCE_BOTTLE;
			case LIBRARY -> Items.BOOKSHELF;
			case BUILDING -> Sections.buildingItem(missing.what());
			case GOODS -> GoodLabels.icon(missing.what());
		};
	}

	private static Component text(Missing missing) {
		return switch (missing.kind()) {
			case ERA -> Component.translatable("civilizations.research.missing.era",
				Component.translatable("civilizations.era." + missing.what()));
			case TOPIC -> TopicTreeComponent.name(missing.what());
			case KNOWLEDGE -> Component.translatable("civilizations.research.missing.knowledge", missing.have(),
				missing.wanted());
			case LIBRARY -> Component.translatable("civilizations.research.missing.building",
				Sections.buildingName(Knowledge.ladderBuilding((int) missing.wanted())),
				Knowledge.ladderLevel((int) missing.wanted()));
			case BUILDING -> Component.translatable("civilizations.research.missing.building",
				Sections.buildingName(missing.what()), missing.wanted());
			case GOODS -> Component.translatable("civilizations.research.cost", missing.wanted(),
				GoodLabels.name(missing.what()));
		};
	}
}
