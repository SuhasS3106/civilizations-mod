package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.hud.Amounts;
import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.ClaimLand;
import io.github.suhass3106.civilizations.sim.economy.CampStep;
import io.github.suhass3106.civilizations.sim.economy.Goods;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.kingdom.ClaimRefusal;
import io.github.suhass3106.civilizations.sim.kingdom.Claims;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns.Stage;
import io.github.suhass3106.civilizations.sim.military.news.Telegraph;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ResourceTally;
import io.github.suhass3106.civilizations.ui.view.ResourcesViews;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.github.suhass3106.civilizations.ui.view.WaitingWork;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import io.github.suhass3106.civilizations.network.RealmPayloads.TakePowder;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;

public final class ResourcesSection {
	private static final Set<String> MAIN_GOODS = Set.of(Goods.WOOD, Goods.ORE, Goods.METAL, Goods.POWDER);
	private static final int TAKE_WIDTH = 52;
	private static final int TAKE_HEIGHT = 13;
	private static final int GAP = 4;
	private static final int CARD_WIDTH = (Sections.ROW_WIDTH - GAP) / 2;
	private static final int CARD_HEIGHT = 44;
	private static final int WORDS_WIDTH = CARD_WIDTH - 34;
	private static final int AMOUNT_WIDTH = 52;
	private static final int STORAGE_WIDTH = 78;
	private static final int WAITING_LIMIT = 4;
	private static final int WAITING_HEIGHT = 20;
	private static final int WAITING_NAME_WIDTH = 126;
	private static final int WAITING_COST_WIDTH = 186;
	private static final int OUTPOST_HEIGHT = 40;
	private static final int OUTPOST_BAR = 100;
	private static final int CLAIM_WIDTH = 56;
	private static final int SLOTS_PER_ROW = 14;

	private ResourcesSection() {
	}

	public static boolean changes(ViewPart part) {
		return part instanceof ViewPart.ResourcesPart || part instanceof ViewPart.Header
			|| part instanceof ViewPart.TreasuryPart || part instanceof ViewPart.BuildPart;
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		FlowLayout list = Sections.column(GAP);
		pairs(cards(theme, view)).forEach(list::child);
		waiting(theme, view, list);
		outposts(theme, view, list);
		lands(theme, view.resources().lands(), list);
		otherGoods(theme, view.resources(), list);
		FlowLayout root = Sections.column(0);
		root.child(Sections.scroll(theme, height, list));
		return root;
	}

	private static List<FlowLayout> cards(Theme theme, RealmView view) {
		ViewPart.ResourcesPart part = view.resources();
		List<FlowLayout> cards = new ArrayList<>();
		cards.add(good(theme, Goods.COINS, view.header().coins(), view.treasury().forecast().net(), 0));
		cards.add(good(theme, GoodLabels.FOOD, view.header().food(), view.header().foodDelta(), 0));
		for (String good : List.of(Goods.WOOD, Goods.ORE, Goods.METAL)) {
			ViewPart.FlowRow flow = part.flow(good);
			cards.add(good(theme, good, part.amount(good), flow.net(), flow.onTheWay()));
		}
		cards.add(storage(theme, part));
		if (part.energy() > 0) {
			cards.add(good(theme, GoodLabels.ENERGY, part.energy(), 0, 0));
		}
		ViewPart.FlowRow powder = part.flow(Goods.POWDER);
		if (part.amount(Goods.POWDER) > 0 || powder.made() > 0) {
			cards.add(good(theme, Goods.POWDER, part.amount(Goods.POWDER), powder.net(), powder.onTheWay()));
		}
		for (String good : ResourcesViews.INDUSTRY) {
			ViewPart.FlowRow flow = part.flow(good);
			if (part.amount(good) > 0 || flow.made() > 0 || flow.onTheWay() > 0) {
				cards.add(good(theme, good, part.amount(good), flow.net(), flow.onTheWay()));
			}
		}
		return cards;
	}

	private static List<FlowLayout> pairs(List<FlowLayout> cards) {
		List<FlowLayout> rows = new ArrayList<>();
		for (int i = 0; i < cards.size(); i += 2) {
			FlowLayout row = Sections.row(GAP);
			cards.subList(i, Math.min(cards.size(), i + 2)).forEach(row::child);
			rows.add(row);
		}
		return rows;
	}

	private static FlowLayout good(Theme theme, String good, long amount, long perDay, long onTheWay) {
		String key = good.substring(good.indexOf(':') + 1);
		FlowLayout words = Sections.column(2);
		words.child(title(theme, GoodLabels.name(good), Component.literal(Amounts.full(amount)), AMOUNT_WIDTH));
		Component rate = perDay == 0 ? Component.translatable("civilizations.resources.no_change")
			: Component.translatable("civilizations.resources.per_day", Amounts.signed(perDay));
		Component flow = onTheWay == 0 ? rate
			: Component.translatable("civilizations.resources.and_on_the_way", rate, Amounts.full(onTheWay));
		words.child(Sections.cell(theme, perDay == 0 ? "ink_muted" : perDay > 0 ? "positive" : "negative", flow,
			WORDS_WIDTH));
		Component source = Component.translatable("civilizations.resources.source." + key);
		if (good.equals(Goods.POWDER)) {
			FlowLayout last = Sections.row(0);
			last.child(Sections.cell(theme, "ink_muted", source, WORDS_WIDTH - TAKE_WIDTH));
			last.child(Sections.button(Component.translatable("civilizations.resources.take_powder"), TAKE_WIDTH, TAKE_HEIGHT,
				() -> ClientPlayNetworking.send(new TakePowder(Items.GUNPOWDER.getDefaultMaxStackSize()))));
			words.child(last);
		} else {
			words.child(Sections.cell(theme, "ink_muted", source, WORDS_WIDTH));
		}
		FlowLayout card = card(theme, ResourcesViews.INDUSTRY.contains(good) ? "good_other" : "good_" + key);
		card.child(Sections.icon(GoodLabels.icon(good), 16));
		card.child(words);
		Sections.explain(card, Component.translatable("civilizations.resources.about." + key));
		return card;
	}

	private static FlowLayout storage(Theme theme, ViewPart.ResourcesPart part) {
		boolean nearlyFull = ResourceTally.nearlyFull(part.stored(), part.capacity());
		FlowLayout words = Sections.column(3);
		words.child(title(theme, Component.translatable("civilizations.resources.storage"),
			Component.literal(Amounts.compact(part.stored()) + " / " + Amounts.compact(part.capacity())), STORAGE_WIDTH));
		words.child(Sections.bar(theme, WORDS_WIDTH, Sections.SLIM_BAR, Meters.percent(part.stored(), part.capacity()),
			nearlyFull ? "negative" : "accent"));
		words.child(Sections.cell(theme, nearlyFull ? "negative" : "ink_muted", Component.translatable(nearlyFull
			? "civilizations.resources.storage_full" : "civilizations.resources.storage_free",
			Amounts.full(Math.max(0, part.capacity() - part.stored()))), WORDS_WIDTH));
		FlowLayout card = card(theme, "good_other");
		card.child(Sections.icon(Items.CHEST, 16));
		card.child(words);
		Sections.explain(card, Component.translatable("civilizations.resources.about.storage"));
		return card;
	}

	private static FlowLayout card(Theme theme, String stripe) {
		FlowLayout card = Sections.fixedRow(CARD_WIDTH, CARD_HEIGHT, 5);
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.of(1, 1, 1, 4));
		card.child(Sections.block(theme, stripe, 3, CARD_HEIGHT - 2));
		return card;
	}

	private static FlowLayout title(Theme theme, Component name, Component amount, int amountWidth) {
		FlowLayout line = Sections.row(0);
		line.child(Sections.cell(theme, "head", name, WORDS_WIDTH - amountWidth));
		line.child(Sections.cellRight(theme, "ink", amount, amountWidth));
		return line;
	}

	private static void waiting(Theme theme, RealmView view, FlowLayout list) {
		list.child(Sections.text(theme, "head", "civilizations.resources.waiting"));
		List<WaitingWork> waiting = WaitingWork.of(view.build(), WAITING_LIMIT);
		if (waiting.isEmpty()) {
			list.child(Sections.text(theme, "ink_muted", "civilizations.resources.nothing_waits"));
			return;
		}
		FlowLayout rows = Sections.column(0);
		for (int i = 0; i < waiting.size(); i++) {
			rows.child(waitingRow(theme, i, waiting.get(i)));
		}
		list.child(rows);
	}

	private static FlowLayout waitingRow(Theme theme, int index, WaitingWork work) {
		FlowLayout row = Sections.stripedRow(theme, index, WAITING_HEIGHT, 6);
		row.child(Sections.icon(Sections.buildingItem(work.definitionId()), 16));
		row.child(Sections.cell(theme, "ink", Component.translatable("civilizations.build.building",
			Sections.buildingName(work.definitionId()), work.level()), WAITING_NAME_WIDTH));
		FlowLayout costs = Sections.fixedRow(WAITING_COST_WIDTH, WAITING_HEIGHT, 6);
		costs.horizontalAlignment(HorizontalAlignment.RIGHT);
		for (ViewPart.CostRow cost : work.cost()) {
			boolean enough = cost.have() >= cost.amount();
			FlowLayout chip = Sections.row(2);
			chip.child(Sections.icon(GoodLabels.icon(cost.good()), 12));
			chip.child(Sections.text(theme, enough ? "positive" : "negative", Component.literal(enough
				? Amounts.compact(cost.amount())
				: Amounts.compact(cost.have()) + "/" + Amounts.compact(cost.amount()))));
			chip.tooltip(GoodLabels.name(cost.good()));
			costs.child(chip);
		}
		row.child(costs);
		return row;
	}

	private static void outposts(Theme theme, RealmView view, FlowLayout list) {
		ViewPart.ResourcesPart part = view.resources();
		list.child(Sections.text(theme, "head", "civilizations.resources.outposts"));
		if (part.outposts().isEmpty()) {
			list.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.resources.no_outposts"),
				Sections.ROW_WIDTH));
		}
		part.outposts().forEach(outpost -> list.child(outpost(theme, outpost)));
		Map<Integer, String> names = names(view);
		part.links().forEach(link -> list.child(link(theme, link, names)));
	}

	private static void lands(Theme theme, List<ViewPart.LandRow> lands, FlowLayout list) {
		list.child(Sections.text(theme, "head", "civilizations.resources.lands"));
		if (lands.isEmpty()) {
			list.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.resources.no_lands"),
				Sections.ROW_WIDTH));
		}
		lands.forEach(land -> list.child(land(theme, land)));
	}

	private static FlowLayout land(Theme theme, ViewPart.LandRow land) {
		FlowLayout card = Sections.fixedRow(Sections.ROW_WIDTH, OUTPOST_HEIGHT, 8);
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.horizontal(6));
		card.child(Sections.icon(GoodLabels.icon(CampStep.goodOf(land.resource())), 16));
		int width = Sections.ROW_WIDTH - CLAIM_WIDTH - 48;
		FlowLayout words = Sections.column(2);
		words.child(Sections.cell(theme, "head", Component.translatable("civilizations.resources.land_name",
			resource(land.resource()), land.distance(), land.x(), land.z()), width));
		String state = land.refusal().map(ClaimRefusal::textKey)
			.orElse(land.here() ? "civilizations.resources.land_ready" : "civilizations.resources.land_go");
		words.child(Sections.cell(theme, land.refusal().isPresent() ? "negative" : land.here() ? "positive" : "ink_muted",
			Component.translatable(state), width));
		card.child(words);
		ButtonComponent claim = Sections.button(Component.translatable("civilizations.claim.button"), CLAIM_WIDTH, 20,
			() -> ClientPlayNetworking.send(new ClaimLand(land.key())));
		claim.active(land.claimable());
		Sections.explain(claim, Component.translatable("civilizations.claim.cost", Claims.OUTPOST_COINS,
			Claims.OUTPOST_WOOD, Claims.OUTPOST_BUILDERS));
		card.child(claim);
		return card;
	}

	private static FlowLayout outpost(Theme theme, ViewPart.OutpostRow outpost) {
		FlowLayout card = Sections.fixedRow(Sections.ROW_WIDTH, OUTPOST_HEIGHT, 8);
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.horizontal(6));
		String good = outpost.resource() == null ? Goods.WOOD : CampStep.goodOf(outpost.resource());
		card.child(Sections.icon(GoodLabels.icon(good), 16));
		int width = Sections.ROW_WIDTH - OUTPOST_BAR - 48;
		FlowLayout words = Sections.column(2);
		words.child(Sections.cell(theme, "head", Component.translatable("civilizations.resources.outpost_name",
			outpost.name(), stage(outpost.stage()), resource(outpost.resource())), width));
		words.child(Sections.cell(theme, outpost.perDay() > 0 ? "positive" : "negative", Component.translatable(
			"civilizations.resources.outpost_work", Amounts.signed(outpost.perDay()), outpost.workers(),
			outpost.workerSlots()), width));
		card.child(words);
		FlowLayout store = Sections.column(3);
		store.child(Sections.cellRight(theme, "ink", Component.literal(Amounts.compact(outpost.stored()) + " / "
			+ Amounts.compact(outpost.capacity())), OUTPOST_BAR));
		store.child(Sections.bar(theme, OUTPOST_BAR, Sections.SLIM_BAR,
			Meters.percent(outpost.stored(), outpost.capacity()),
			ResourceTally.nearlyFull(outpost.stored(), outpost.capacity()) ? "negative" : "accent"));
		card.child(store);
		return card;
	}

	private static FlowLayout link(Theme theme, ViewPart.LinkRow link, Map<Integer, String> names) {
		FlowLayout column = Sections.column(1);
		column.child(Sections.cell(theme, token(link.state()), Component.translatable(
			"civilizations.resources.link_line", names.getOrDefault(link.from(), "?"),
			names.getOrDefault(link.to(), "?"), Component.translatable("civilizations.link.kind."
				+ link.kind().name().toLowerCase(Locale.ROOT)),
			Component.translatable("civilizations.link.state." + link.state().name().toLowerCase(Locale.ROOT)),
			link.length()), Sections.ROW_WIDTH));
		if (link.state() == LinkState.BROKEN) {
			column.child(Sections.text(theme, "ink_muted", "civilizations.link.broken_reason"));
		}
		if (link.wire() != Telegraph.Wire.NONE) {
			column.child(Sections.text(theme, link.wire() == Telegraph.Wire.CUT ? "negative" : "positive",
				"civilizations.link.wire." + link.wire().name().toLowerCase(Locale.ROOT)));
		}
		return column;
	}

	private static void otherGoods(Theme theme, ViewPart.ResourcesPart part, FlowLayout list) {
		List<Map.Entry<String, Long>> others = part.goods().entrySet().stream()
			.filter(entry -> !MAIN_GOODS.contains(entry.getKey()) && !ResourcesViews.INDUSTRY.contains(entry.getKey()))
			.sorted(Map.Entry.comparingByKey())
			.toList();
		if (others.isEmpty()) {
			return;
		}
		list.child(Sections.text(theme, "head", "civilizations.resources.other"));
		for (int from = 0; from < others.size(); from += SLOTS_PER_ROW) {
			FlowLayout row = Sections.row(2);
			others.subList(from, Math.min(others.size(), from + SLOTS_PER_ROW))
				.forEach(entry -> row.child(TreasurySection.slot(theme, entry.getKey(), entry.getValue())));
			list.child(row);
		}
	}

	private static Map<Integer, String> names(RealmView view) {
		Map<Integer, String> names = new HashMap<>();
		view.header().settlements().forEach(s -> names.put(s.villageId(), s.name()));
		view.resources().outposts().forEach(o -> names.put(o.villageId(), o.name()));
		return names;
	}

	private static Component stage(Stage stage) {
		return Component.translatable("civilizations.stage." + stage.name().toLowerCase(Locale.ROOT));
	}

	private static Component resource(Resource resource) {
		return resource == null ? Component.empty()
			: Component.translatable("civilizations.resource." + resource.name().toLowerCase(Locale.ROOT));
	}

	private static String token(LinkState state) {
		return switch (state) {
			case WORKING -> "positive";
			case BROKEN -> "negative";
			case NO_ROUTE -> "ink_muted";
		};
	}
}
