package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.screen.TopicTreeComponent;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.client.theme.TopicIcons;
import io.github.suhass3106.civilizations.network.RealmPayloads.CancelResearch;
import io.github.suhass3106.civilizations.network.RealmPayloads.SpeedUpResearch;
import io.github.suhass3106.civilizations.network.RealmPayloads.StartResearch;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ActiveTopic;
import io.github.suhass3106.civilizations.ui.view.ViewPart.AllyTopic;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ResearchPart;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicState;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.UIComponent;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class ResearchSection {
	private static final int STATUS_HEIGHT = 12;
	private static final int GAP = 4;
	private static final int TREE_WIDTH = TopicTreeComponent.WIDTH + Sections.GUTTER;
	private static final int CARD_WIDTH = Sections.WIDTH - TREE_WIDTH - GAP;
	private static final int CARD_INNER = CARD_WIDTH - 10;
	private static final int TEXT_WIDTH = CARD_INNER - Sections.GUTTER;
	private static final int BUTTON_HEIGHT = 16;

	private static String selected = "";

	private ResearchSection() {
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		TopicIcons icons = TopicIcons.load();
		ResearchPart part = view.research();
		FlowLayout root = Sections.column(GAP);
		root.child(Sections.cell(theme, "ink", status(part), Sections.WIDTH));
		FlowLayout panes = Sections.row(GAP);
		panes.verticalAlignment(VerticalAlignment.TOP);
		int paneHeight = height - STATUS_HEIGHT - GAP;
		FlowLayout card = Sections.card(theme, CARD_WIDTH, paneHeight);
		fill(card, theme, icons, part, paneHeight);
		panes.child(Sections.scroll(theme, TREE_WIDTH, paneHeight,
			new TopicTreeComponent(theme, icons, part, () -> selected, id -> {
				selected = selected.equals(id) ? "" : id;
				fill(card, theme, icons, part, paneHeight);
			})));
		panes.child(card);
		root.child(panes);
		return root;
	}

	private static Component status(ResearchPart part) {
		return part.active().map(active -> (Component) Component.translatable(
				active.paused() ? "civilizations.research.paused" : "civilizations.research.active", part.knowledge(),
				TopicTreeComponent.name(active.id()), active.percent(), active.hoursLeft()))
			.orElseGet(() -> Component.translatable("civilizations.research.idle", part.knowledge()));
	}

	private static void fill(FlowLayout card, Theme theme, TopicIcons icons, ResearchPart part, int height) {
		card.clearChildren();
		Optional<TopicRow> topic = part.topic(selected);
		FlowLayout words = Sections.column(3);
		TopicCard details = new TopicCard(theme, icons, TEXT_WIDTH);
		topic.ifPresentOrElse(
			row -> details.describe(words, row, part.active().map(ActiveTopic::percent).orElse(0)),
			() -> overview(words, details, theme, part));
		boolean button = topic.filter(row -> row.state() != TopicState.FINISHED).isPresent();
		card.child(Sections.scroll(theme, CARD_INNER, height - 12 - (button ? BUTTON_HEIGHT + 2 : 0), words));
		if (button) {
			card.child(action(topic.get(), part));
		}
	}

	private static void overview(FlowLayout words, TopicCard details, Theme theme, ResearchPart part) {
		words.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.research.select"), TEXT_WIDTH));
		if (!part.queue().isEmpty()) {
			details.heading(words, "civilizations.research.queue");
			part.queue().forEach(id -> details.topicEntry(words, id, TopicTreeComponent.name(id)));
		}
		for (AllyTopic ally : part.allies()) {
			details.topicEntry(words, ally.topic(), Component.translatable("civilizations.research.ally", ally.kingdom(),
				TopicTreeComponent.name(ally.topic())));
			words.child(Sections.button(Component.translatable("civilizations.research.help"), TEXT_WIDTH, BUTTON_HEIGHT,
				() -> ClientPlayNetworking.send(new SpeedUpResearch(ally.kingdomId()))));
		}
	}

	private static UIComponent action(TopicRow topic, ResearchPart part) {
		boolean listed = topic.state() == TopicState.ACTIVE || topic.state() == TopicState.QUEUED;
		boolean busy = part.active().isPresent() || !part.queue().isEmpty();
		if (listed) {
			return Sections.button(Component.translatable("civilizations.research.cancel"), CARD_INNER, BUTTON_HEIGHT,
				() -> ClientPlayNetworking.send(new CancelResearch(topic.id())));
		}
		var start = Sections.button(Component.translatable(busy ? "civilizations.research.add"
			: "civilizations.research.start"), CARD_INNER, BUTTON_HEIGHT,
			() -> ClientPlayNetworking.send(new StartResearch(topic.id())));
		start.active(busy || topic.state() == TopicState.OPEN);
		return start;
	}
}
