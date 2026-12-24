package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.screen.TopicTreeComponent;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.client.theme.TopicIcons;
import io.github.suhass3106.civilizations.network.RealmPayloads.CancelResearch;
import io.github.suhass3106.civilizations.network.RealmPayloads.SpeedUpResearch;
import io.github.suhass3106.civilizations.network.RealmPayloads.StartResearch;
import io.github.suhass3106.civilizations.sim.research.Knowledge;
import io.github.suhass3106.civilizations.sim.research.Missing;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart.AllyTopic;
import io.github.suhass3106.civilizations.ui.view.ViewPart.CostRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.ResearchPart;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.TopicState;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.UIComponent;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.Locale;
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
		ResearchPart part = view.research();
		FlowLayout root = Sections.column(GAP);
		root.child(Sections.cell(theme, "ink", status(part), Sections.WIDTH));
		FlowLayout panes = Sections.row(GAP);
		panes.verticalAlignment(VerticalAlignment.TOP);
		int paneHeight = height - STATUS_HEIGHT - GAP;
		FlowLayout card = Sections.card(theme, CARD_WIDTH, paneHeight);
		fill(card, theme, part, paneHeight);
		panes.child(Sections.scroll(theme, TREE_WIDTH, paneHeight,
			new TopicTreeComponent(theme, TopicIcons.load(), part, () -> selected, id -> {
				selected = selected.equals(id) ? "" : id;
				fill(card, theme, part, paneHeight);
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

	private static void fill(FlowLayout card, Theme theme, ResearchPart part, int height) {
		card.clearChildren();
		Optional<TopicRow> topic = part.topic(selected);
		FlowLayout words = Sections.column(3);
		topic.ifPresentOrElse(row -> describe(words, theme, row), () -> overview(words, theme, part));
		boolean button = topic.filter(row -> row.state() != TopicState.FINISHED).isPresent();
		card.child(Sections.scroll(theme, CARD_INNER, height - 12 - (button ? BUTTON_HEIGHT + 2 : 0), words));
		if (button) {
			card.child(action(topic.get(), part));
		}
	}

	private static void overview(FlowLayout words, Theme theme, ResearchPart part) {
		line(words, theme, "ink_muted", Component.translatable("civilizations.research.select"));
		if (!part.queue().isEmpty()) {
			line(words, theme, "head", Component.translatable("civilizations.research.queue"));
			part.queue().forEach(id -> line(words, theme, "ink", TopicTreeComponent.name(id)));
		}
		for (AllyTopic ally : part.allies()) {
			line(words, theme, "ink", Component.translatable("civilizations.research.ally", ally.kingdom(),
				TopicTreeComponent.name(ally.topic())));
			words.child(Sections.button(Component.translatable("civilizations.research.help"), TEXT_WIDTH, BUTTON_HEIGHT,
				() -> ClientPlayNetworking.send(new SpeedUpResearch(ally.kingdomId()))));
		}
	}

	private static void describe(FlowLayout words, Theme theme, TopicRow topic) {
		line(words, theme, "head", TopicTreeComponent.name(topic.id()));
		line(words, theme, "ink_muted", Component.translatable(
			"civilizations.research.state." + topic.state().name().toLowerCase(Locale.ROOT)));
		line(words, theme, "ink", Component.translatable("civilizations.research.hours", topic.hours()));
		for (CostRow cost : topic.cost()) {
			line(words, theme, cost.have() >= cost.amount() ? "ink" : "negative",
				Component.translatable("civilizations.research.cost", cost.amount(), GoodLabels.name(cost.good())));
		}
		if (!topic.unlocks().isEmpty()) {
			line(words, theme, "head", Component.translatable("civilizations.research.unlocks"));
			topic.unlocks().forEach(id -> line(words, theme, "ink", Sections.buildingName(id)));
		}
		if (topic.missing().stream().anyMatch(m -> m.kind() != Missing.Kind.GOODS)) {
			line(words, theme, "head", Component.translatable("civilizations.research.missing"));
			topic.missing().stream().filter(m -> m.kind() != Missing.Kind.GOODS)
				.forEach(m -> line(words, theme, "negative", text(m)));
		}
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

	private static void line(FlowLayout words, Theme theme, String token, Component text) {
		words.child(Sections.cell(theme, token, text, TEXT_WIDTH));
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
