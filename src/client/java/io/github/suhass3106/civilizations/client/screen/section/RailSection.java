package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuyTrain;
import io.github.suhass3106.civilizations.network.RealmPayloads.DealAction;
import io.github.suhass3106.civilizations.network.RealmPayloads.LineAction;
import io.github.suhass3106.civilizations.network.RealmPayloads.LineVerb;
import io.github.suhass3106.civilizations.network.RealmPayloads.OrderLine;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTrainOrder;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetTrainStops;
import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import io.github.suhass3106.civilizations.sim.rail.train.Service;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RailForms;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class RailSection {
	private enum Page {
		LINES,
		NEW_LINE
	}

	private static final int ABOVE_LIST = 22;
	private static final int INNER = Sections.ROW_WIDTH - 12;
	private static final int STATION_BUTTON = 84;
	private static final int STATIONS_PER_ROW = 4;
	private static final long ORDER_STEP = 16;
	private static final long BIG_ORDER_STEP = 64;
	private static final int NONE = -1;

	private static Page page = Page.LINES;
	private static int fromVillage = NONE;
	private static int toVillage = NONE;
	private static int composing = NONE;
	private static int wagons = 1;
	private static int coaches;
	private static int editing = NONE;
	private static int armed = NONE;
	private static int routing = NONE;
	private static List<Integer> draft = List.of();

	private RailSection() {
	}

	public static void reset() {
		routing = NONE;
		composing = NONE;
		editing = NONE;
		armed = NONE;
	}

	public static FlowLayout build(RealmView view, int height, Runnable openPage, Runnable refresh) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.LinesPart part = view.lines();
		FlowLayout root = Sections.column(4);
		root.child(pages(theme, part, openPage));
		FlowLayout list = Sections.column(4);
		switch (page) {
			case LINES -> lines(theme, view, list, refresh);
			case NEW_LINE -> newLine(theme, view, list, refresh);
		}
		root.child(Sections.scroll(theme, height - ABOVE_LIST, list));
		return root;
	}

	private static FlowLayout pages(Theme theme, ViewPart.LinesPart part, Runnable refresh) {
		FlowLayout line = Sections.fixedRow(Sections.WIDTH, 18, 4);
		line.child(pageButton(Page.LINES, 76, refresh));
		line.child(pageButton(Page.NEW_LINE, 76, refresh));
		line.child(Sections.cellRight(theme, "ink_muted",
			Component.translatable("civilizations.rail.summary", part.lines().size(), part.trainCount()), 186));
		return line;
	}

	private static ButtonComponent pageButton(Page target, int width, Runnable refresh) {
		ButtonComponent button = Sections.button(
			Component.translatable("civilizations.rail.page." + target.name().toLowerCase(Locale.ROOT)), width, 18,
			() -> {
				page = target;
				reset();
				refresh.run();
			});
		button.active(page != target);
		return button;
	}

	private static void lines(Theme theme, RealmView view, FlowLayout list, Runnable refresh) {
		ViewPart.LinesPart part = view.lines();
		if (!part.withoutLine().isEmpty()) {
			list.child(withoutLine(theme, view, refresh));
		}
		part.deals().forEach(deal -> list.child(dealCard(theme, deal)));
		if (part.lines().isEmpty()) {
			list.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.rail.none"),
				Sections.ROW_WIDTH));
			list.child(Sections.button(Component.translatable("civilizations.rail.page.new_line"), 120, 20, () -> {
				page = Page.NEW_LINE;
				refresh.run();
			}));
			return;
		}
		for (ViewPart.LineRow line : part.lines()) {
			list.child(lineCard(theme, view, line, refresh));
		}
	}

	private static FlowLayout dealCard(Theme theme, ViewPart.DealRow deal) {
		FlowLayout card = card(theme);
		deal.info().forEach(words -> card.child(Sections.cell(theme, "ink", translated(words), INNER)));
		buttonRows(card, deal.buttons().stream().map(button -> Sections.button(translated(button.label()),
			STATION_BUTTON, 18, () -> ClientPlayNetworking.send(
				new DealAction(deal.dealId(), button.verb(), button.target(), button.value())))).toList());
		return card;
	}

	private static Component translated(ViewPart.Words words) {
		return Component.translatable(words.key(), words.words().toArray());
	}

	private static FlowLayout lineCard(Theme theme, RealmView view, ViewPart.LineRow line, Runnable refresh) {
		FlowLayout card = card(theme);
		FlowLayout top = Sections.fixedRow(INNER, 20, 4);
		top.child(Sections.icon(Items.RAIL, 16));
		top.child(Sections.cell(theme, "ink",
			Component.translatable("civilizations.rail.route", line.from(),
				line.isASiding() ? Sections.buildingName(line.to()) : line.to()), 132));
		top.child(Sections.cell(theme, statusToken(line.status()), Component.translatable(
			"civilizations.rail.status." + line.status().name().toLowerCase(Locale.ROOT)), 56));
		lineButtons(line, top, refresh);
		card.child(top);
		card.child(detail(theme, line));
		if (composing == line.edgeId()) {
			card.child(composer(theme, view.lines(), line, refresh));
		}
		trains(theme, view, line.trains(), card, refresh);
		return card;
	}

	private static FlowLayout withoutLine(Theme theme, RealmView view, Runnable refresh) {
		FlowLayout card = card(theme);
		card.child(Sections.text(theme, "head", "civilizations.rail.without_line"));
		trains(theme, view, view.lines().withoutLine(), card, refresh);
		return card;
	}

	private static void trains(Theme theme, RealmView view, List<ViewPart.TrainRow> trains, FlowLayout card,
			Runnable refresh) {
		for (ViewPart.TrainRow train : trains) {
			card.child(trainRow(theme, train, refresh));
			card.child(stopsRow(theme, train, refresh));
			train.noWayTo().ifPresent(stop -> card.child(Sections.cell(theme, "negative",
				Component.translatable("civilizations.rail.no_way", stop), INNER)));
			if (routing == train.trainId()) {
				card.child(stopsEditor(theme, train, refresh));
			}
			if (editing == train.trainId()) {
				card.child(goods(theme, view, train, refresh));
			}
		}
	}

	private static FlowLayout card(Theme theme) {
		FlowLayout card = Sections.column(3);
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.of(5, 5, 6, 6));
		card.horizontalSizing(Sizing.fixed(Sections.ROW_WIDTH));
		return card;
	}

	private static void lineButtons(ViewPart.LineRow line, FlowLayout top, Runnable refresh) {
		switch (line.status()) {
			case ACTIVE -> {
				if (line.isASiding()) {
					return;
				}
				boolean hasOtherButton = line.canGrow() || line.laying() > 0 || line.waitsForTrains();
				int width = hasOtherButton ? 54 : 112;
				ButtonComponent buy = Sections.button(Component.translatable("civilizations.rail.new_train"), width, 18,
					() -> {
						composing = composing == line.edgeId() ? NONE : line.edgeId();
						wagons = 1;
						coaches = 0;
						refresh.run();
					});
				buy.active(line.hasRoom());
				if (!buy.active()) {
					buy.tooltip(Component.translatable("civilizations.rail.line_full"));
				}
				top.child(buy);
				if (line.laying() > 0 || line.waitsForTrains()) {
					top.child(cancelButton(line, 54, refresh));
				} else if (line.canGrow()) {
					top.child(tracksButton(line));
				}
			}
			case FAILED -> top.child(Sections.button(Component.translatable("civilizations.rail.try_again"), 112, 18,
				() -> ClientPlayNetworking.send(line.isASiding()
					? new LineAction(line.edgeId(), LineVerb.CANCEL, line.tracks())
					: new OrderLine(line.fromVillageId(), line.toVillageId()))));
			case BLOCKED -> {
				top.child(Sections.button(Component.translatable("civilizations.rail.resume"), 54, 18,
					() -> ClientPlayNetworking.send(new LineAction(line.edgeId(), LineVerb.RESUME, line.tracks()))));
				top.child(cancelButton(line, 54, refresh));
			}
			case PLANNING, BUILDING -> top.child(cancelButton(line, 112, refresh));
			case QUOTED -> top.child(discardButton(line, 112));
			case ABANDONED -> {
			}
		}
	}

	private static ButtonComponent tracksButton(ViewPart.LineRow line) {
		if (!line.quotes().isEmpty()) {
			return discardButton(line, 54);
		}
		ButtonComponent ask = Sections.button(Component.translatable("civilizations.rail.more_tracks"), 54, 18,
			() -> ClientPlayNetworking.send(new LineAction(line.edgeId(), LineVerb.ASK_FOR_TRACKS, line.tracks())));
		ask.tooltip(Component.translatable("civilizations.rail.more_tracks_tooltip"));
		return ask;
	}

	private static ButtonComponent discardButton(ViewPart.LineRow line, int width) {
		return Sections.button(Component.translatable("civilizations.rail.discard"), width, 18,
			() -> ClientPlayNetworking.send(new LineAction(line.edgeId(), LineVerb.CANCEL, line.tracks())));
	}

	private static ButtonComponent cancelButton(ViewPart.LineRow line, int width, Runnable refresh) {
		boolean confirm = armed == line.edgeId();
		ButtonComponent cancel = Sections.button(Component.translatable(
			confirm ? "civilizations.rail.cancel_confirm" : "civilizations.rail.cancel"), width, 18, () -> {
				if (confirm) {
					armed = NONE;
					ClientPlayNetworking.send(new LineAction(line.edgeId(), LineVerb.CANCEL, line.tracks()));
				} else {
					armed = line.edgeId();
				}
				refresh.run();
			});
		cancel.tooltip(Component.translatable("civilizations.rail.cancel_tooltip"));
		return cancel;
	}

	private static FlowLayout quotesDetail(Theme theme, ViewPart.LineRow line) {
		FlowLayout box = Sections.column(3);
		box.padding(Insets.left(20));
		line.quotes().forEach(quote -> box.child(quoteDetail(theme, line, quote)));
		box.child(line.isASiding() ? Sections.text(theme, "ink_muted", "civilizations.rail.siding_price")
			: Sections.text(theme, "ink_muted", "civilizations.rail.quote_expires",
				RailForms.hoursLeft(line.quotes().getFirst().expiresInTicks())));
		if (line.status() == EdgeStatus.ACTIVE) {
			box.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.rail.wide_bridge_closes"),
				INNER - 20));
		}
		return box;
	}

	private static FlowLayout quoteDetail(Theme theme, ViewPart.LineRow line, ViewPart.QuoteRow quote) {
		FlowLayout box = Sections.column(1);
		FlowLayout offer = Sections.fixedRow(INNER - 20, 18, 6);
		offer.child(Sections.button(Component.translatable("civilizations.rail.build_quote"), 40, 18,
			() -> ClientPlayNetworking.send(new LineAction(line.edgeId(), switch (quote.costs().bridge()) {
				case AS_WIDE_AS_THE_TRACKS -> LineVerb.BUILD;
				case OLD_BRIDGE -> LineVerb.KEEP_THE_BRIDGE;
				case ROOM_FOR_ONE_MORE -> LineVerb.BUILD_A_WIDER_BRIDGE;
			}, quote.costs().tracks()))));
		offer.child(Sections.text(theme, "ink", "civilizations.rail.quote_detail", quote.costs().tracks(),
			Math.round(line.length()), quote.costs().total()));
		box.child(offer);
		MutableComponent parts = Component.empty();
		for (RailForms.QuotePart part : RailForms.quoteParts(quote.costs())) {
			if (!parts.getSiblings().isEmpty()) {
				parts.append(" · ");
			}
			parts.append(Component.translatable(part.key(), part.crowns()));
		}
		box.child(Sections.text(theme, "ink_muted", parts));
		RailForms.quoteNote(line, quote.costs()).ifPresent(note -> box.child(Sections.cell(theme, "ink_muted",
			Component.translatable(note, quote.costs().placesToPass()), INNER - 20)));
		return box;
	}

	private static FlowLayout detail(Theme theme, ViewPart.LineRow line) {
		if (!line.quotes().isEmpty()) {
			return quotesDetail(theme, line);
		}
		FlowLayout row = Sections.fixedRow(INNER, 11, 6);
		row.padding(Insets.left(20));
		switch (line.status()) {
			case BUILDING, BLOCKED -> {
				int built = Meters.percent((long) line.builtDistance(), (long) Math.max(1, line.length()));
				row.child(Sections.bar(theme, 120, Sections.SLIM_BAR, built,
					line.status() == EdgeStatus.BLOCKED ? "negative" : "positive"));
				row.child(Sections.text(theme, "ink_muted", "civilizations.rail.built", built,
					Math.round(line.length()), line.cost()));
			}
			case ACTIVE -> {
				row.child(Sections.text(theme, "ink_muted", "civilizations.rail.open_detail", line.trains().size(),
					Math.round(line.length()), line.tracks() - line.laying()));
				if (line.levelForOneMoreTrack() != RailOrders.NO_LEVEL) {
					row.child(Sections.text(theme, "ink_muted", "civilizations.rail.level_for_more_tracks",
						line.levelForOneMoreTrack()));
				}
				if (line.waitsForTrains()) {
					row.child(Sections.text(theme, "accent", "civilizations.rail.waits_for_trains"));
				}
				if (line.laying() > 0) {
					row.child(Sections.text(theme, "accent", "civilizations.rail.laying", line.laying(),
						Meters.percent((long) line.builtDistance(), (long) Math.max(1, line.length()))));
				}
			}
			case PLANNING -> row.child(Sections.text(theme, "ink_muted", "civilizations.rail.planning_detail"));
			case FAILED -> row.child(Sections.text(theme, "negative", line.isASiding()
				? "civilizations.rail.siding_failed_detail" : "civilizations.rail.failed_detail"));
			case ABANDONED, QUOTED -> {
			}
		}
		return row;
	}

	private static FlowLayout composer(Theme theme, ViewPart.LinesPart part, ViewPart.LineRow line,
			Runnable refresh) {
		List<CarKind> cars = RailForms.train(wagons, coaches);
		boolean fits = RailForms.fits(line, cars);
		FlowLayout box = Sections.column(3);
		box.surface(Sections.boxed(theme, "panel", "edge"));
		box.padding(Insets.of(4));
		box.child(Sections.text(theme, "head", "civilizations.rail.composer"));
		FlowLayout strip = Sections.row(2);
		for (CarKind car : cars) {
			strip.child(carChip(theme, car));
		}
		box.child(strip);
		FlowLayout counts = Sections.row(4);
		counts.child(stepper(theme, "civilizations.rail.wagons", wagons, value -> wagons = value, refresh));
		counts.child(stepper(theme, "civilizations.rail.coaches", coaches, value -> coaches = value, refresh));
		box.child(counts);
		if (line.longestTrain() <= 0) {
			box.child(Sections.text(theme, "negative", "civilizations.rail.no_platform"));
		}
		box.child(Sections.text(theme, fits ? "ink_muted" : "negative", "civilizations.rail.composer_detail",
			String.format(Locale.ROOT, "%.1f", RailForms.length(cars)),
			String.format(Locale.ROOT, "%.1f", line.longestTrain()),
			wagons * part.terms().wagonItems(), coaches * part.terms().coachSeats()));
		FlowLayout actions = Sections.row(4);
		ButtonComponent buy = Sections.button(Component.translatable("civilizations.rail.buy"), 90, 18, () -> {
			ClientPlayNetworking.send(new BuyTrain(line.edgeId(), cars));
			composing = NONE;
			refresh.run();
		});
		buy.active(fits && line.hasRoom());
		if (!fits) {
			buy.tooltip(Component.translatable("civilizations.rail.too_long"));
		}
		actions.child(buy);
		actions.child(Sections.button(Component.translatable("civilizations.rail.close"), 60, 18, () -> {
			composing = NONE;
			refresh.run();
		}));
		box.child(actions);
		return box;
	}

	private static FlowLayout carChip(Theme theme, CarKind car) {
		FlowLayout chip = Sections.row(0);
		chip.surface(Sections.boxed(theme, "card", "edge"));
		chip.padding(Insets.of(2));
		chip.child(Sections.icon(carItem(car), 14));
		chip.tooltip(carName(car));
		return chip;
	}

	private interface Setter {
		void set(int value);
	}

	private static FlowLayout stepper(Theme theme, String key, int value, Setter setter, Runnable refresh) {
		FlowLayout row = Sections.row(3);
		row.child(Sections.cell(theme, "ink", Component.translatable(key), 48));
		ButtonComponent less = Sections.button(Component.literal("-"), 16, 16, () -> {
			setter.set(Math.max(0, value - 1));
			refresh.run();
		});
		less.active(value > 0);
		row.child(less);
		row.child(Sections.cellRight(theme, "ink", Component.literal(String.valueOf(value)), 14));
		row.child(Sections.button(Component.literal("+"), 16, 16, () -> {
			setter.set(value + 1);
			refresh.run();
		}));
		return row;
	}

	private static FlowLayout trainRow(Theme theme, ViewPart.TrainRow train, Runnable refresh) {
		FlowLayout row = Sections.fixedRow(INNER, 18, 4);
		row.padding(Insets.left(20));
		row.child(Sections.icon(Items.MINECART, 12));
		row.child(Sections.cell(theme, "ink", Component.translatable("civilizations.rail.train_name",
			train.trainId(), Component.translatable(
				"civilizations.rail.phase." + train.phase().name().toLowerCase(Locale.ROOT))), 128));
		long goods = train.cargo().values().stream().mapToLong(Long::longValue).sum();
		row.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.rail.train_load",
			train.food(), goods, train.passengers()), 108));
		row.child(Sections.button(Component.translatable(editing == train.trainId()
			? "civilizations.rail.close" : "civilizations.rail.goods"), 50, 16, () -> {
				editing = editing == train.trainId() ? NONE : train.trainId();
				refresh.run();
			}));
		return row;
	}

	private static FlowLayout stopsRow(Theme theme, ViewPart.TrainRow train, Runnable refresh) {
		FlowLayout row = Sections.fixedRow(INNER, 18, 4);
		row.padding(Insets.left(20));
		String names = train.stops().stream().map(ViewPart.StopRow::name).collect(Collectors.joining(" > "));
		row.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.rail.stops", names), 256));
		boolean open = routing == train.trainId();
		row.child(Sections.button(Component.translatable(
			open ? "civilizations.rail.close" : "civilizations.rail.stops_change"), 50, 16, () -> {
				routing = open ? NONE : train.trainId();
				draft = train.stops().stream().map(ViewPart.StopRow::villageId).toList();
				refresh.run();
			}));
		return row;
	}

	private static FlowLayout stopsEditor(Theme theme, ViewPart.TrainRow train, Runnable refresh) {
		FlowLayout box = Sections.column(3);
		box.surface(Sections.boxed(theme, "panel", "edge"));
		box.padding(Insets.of(4));
		box.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.rail.stops_hint"), INNER - 8));
		Map<Integer, String> names = Stream.concat(train.stops().stream(), train.choices().stream())
			.collect(Collectors.toMap(ViewPart.StopRow::villageId, ViewPart.StopRow::name, (one, same) -> one));
		for (int i = 0; i < draft.size(); i++) {
			box.child(stopRow(theme, i, names.getOrDefault(draft.get(i), ""), refresh));
		}
		if (draft.size() < Service.MAX_STOPS) {
			box.child(Sections.text(theme, "head", "civilizations.rail.stops_add"));
			buttonRows(box, train.choices().stream().map(stop -> Sections.button(Component.literal(stop.name()),
				STATION_BUTTON, 18, () -> redraft(RailForms.withStop(draft, stop.villageId()), refresh))).toList());
		}
		Optional<String> problem = Service.listProblem(draft);
		problem.ifPresent(text -> box.child(Sections.cell(theme, "negative", Component.literal(text), INNER - 8)));
		ButtonComponent set = Sections.button(Component.translatable("civilizations.rail.stops_set"), 90, 18, () -> {
			ClientPlayNetworking.send(new SetTrainStops(train.trainId(), draft));
			routing = NONE;
			refresh.run();
		});
		set.active(problem.isEmpty());
		box.child(set);
		return box;
	}

	private static FlowLayout stopRow(Theme theme, int index, String name, Runnable refresh) {
		FlowLayout row = Sections.fixedRow(INNER - 8, 18, 4);
		row.child(Sections.cell(theme, "ink", Component.translatable("civilizations.rail.stop", index + 1, name), 150));
		ButtonComponent earlier = Sections.button(Component.translatable("civilizations.rail.stop_earlier"), 60, 16,
			() -> redraft(RailForms.earlier(draft, index), refresh));
		earlier.active(index > 0);
		row.child(earlier);
		row.child(Sections.button(Component.translatable("civilizations.rail.stop_remove"), 60, 16,
			() -> redraft(RailForms.withoutStop(draft, index), refresh)));
		return row;
	}

	private static void redraft(List<Integer> stops, Runnable refresh) {
		draft = stops;
		refresh.run();
	}

	private static void buttonRows(FlowLayout list, List<ButtonComponent> buttons) {
		for (int start = 0; start < buttons.size(); start += STATIONS_PER_ROW) {
			FlowLayout row = Sections.row(4);
			buttons.subList(start, Math.min(buttons.size(), start + STATIONS_PER_ROW)).forEach(row::child);
			list.child(row);
		}
	}

	private static FlowLayout goods(Theme theme, RealmView view, ViewPart.TrainRow train, Runnable refresh) {
		FlowLayout box = Sections.column(2);
		box.surface(Sections.boxed(theme, "panel", "edge"));
		box.padding(Insets.of(4));
		box.child(Sections.cell(theme, "ink_muted", carsText(train.cars()), INNER - 8));
		TreeSet<String> items = new TreeSet<>(view.treasury().stockpile().keySet());
		items.addAll(train.orders().keySet());
		if (items.isEmpty()) {
			box.child(Sections.text(theme, "ink_muted", "civilizations.rail.goods_none"));
		}
		int index = 0;
		for (String item : items) {
			box.child(goodsRow(theme, view, train, item, index++, refresh));
		}
		return box;
	}

	private static FlowLayout goodsRow(Theme theme, RealmView view, ViewPart.TrainRow train, String id, int index,
			Runnable refresh) {
		long carry = train.orders().getOrDefault(id, 0L);
		long stored = view.treasury().stockpile().getOrDefault(id, 0L);
		FlowLayout row = Sections.fixedRow(INNER - 8, 18, 3);
		if (index % 2 == 0) {
			row.surface(Surface.flat(theme.colour("stripe")));
		}
		Optional<Item> item = item(id);
		row.child(Sections.icon(item.orElse(Items.BARRIER), 14));
		row.child(Sections.cell(theme, "ink", item.map(i -> (Component) Component.translatable(i.getDescriptionId())).orElse(Component.literal(id)), 96));
		row.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.rail.stored", stored), 56));
		row.child(orderButton("-" + BIG_ORDER_STEP, train, id, carry - BIG_ORDER_STEP, refresh));
		row.child(orderButton("-" + ORDER_STEP, train, id, carry - ORDER_STEP, refresh));
		row.child(Sections.cellRight(theme, carry > 0 ? "ink" : "ink_muted",
			Component.translatable("civilizations.rail.carry", carry), 40));
		row.child(orderButton("+" + ORDER_STEP, train, id, carry + ORDER_STEP, refresh));
		row.child(orderButton("+" + BIG_ORDER_STEP, train, id, carry + BIG_ORDER_STEP, refresh));
		return row;
	}

	private static ButtonComponent orderButton(String label, ViewPart.TrainRow train, String item, long count,
			Runnable refresh) {
		return Sections.button(Component.literal(label), 24, 16,
			() -> ClientPlayNetworking.send(new SetTrainOrder(train.trainId(), item, Math.max(0, count))));
	}

	private static void newLine(Theme theme, RealmView view, FlowLayout list, Runnable refresh) {
		ViewPart.LinesPart part = view.lines();
		List<ViewPart.StationRow> stations = part.stations();
		List<ViewPart.StationRow> targets = Stream.concat(stations.stream(), part.abroad().stream()).toList();
		list.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.rail.new_line_hint"),
			Sections.ROW_WIDTH));
		if (stations.isEmpty() || targets.size() < 2) {
			list.child(Sections.cell(theme, "negative", Component.translatable("civilizations.rail.need_stations",
				stations.size()), Sections.ROW_WIDTH));
			return;
		}
		ViewPart.StationRow from = choose(stations, fromVillage, home(view, stations));
		ViewPart.StationRow to = choose(targets, toVillage, firstOther(targets, from));
		fromVillage = from.villageId();
		toVillage = to.villageId();
		list.child(Sections.text(theme, "head", "civilizations.rail.from"));
		stationButtons(stations, from, true, list, refresh);
		list.child(Sections.text(theme, "head", "civilizations.rail.to"));
		stationButtons(targets, to, false, list, refresh);
		list.child(summary(theme, part, from, to, refresh));
	}

	private static void stationButtons(List<ViewPart.StationRow> stations, ViewPart.StationRow chosen,
			boolean origin, FlowLayout list, Runnable refresh) {
		List<ButtonComponent> buttons = new ArrayList<>();
		for (ViewPart.StationRow station : stations) {
			boolean picked = station.villageId() == chosen.villageId();
			ButtonComponent button = Sections.button(Component.literal(picked ? "> " + station.name() + " <"
				: station.name()), STATION_BUTTON, 18, () -> {
					if (origin) {
						fromVillage = station.villageId();
					} else {
						toVillage = station.villageId();
					}
					refresh.run();
				});
			button.active(!picked);
			buttons.add(button);
		}
		buttonRows(list, buttons);
	}

	private static FlowLayout summary(Theme theme, ViewPart.LinesPart part, ViewPart.StationRow from,
			ViewPart.StationRow to, Runnable refresh) {
		FlowLayout card = card(theme);
		card.child(Sections.text(theme, "ink", "civilizations.rail.route", from.name(), to.name()));
		boolean isAbroad = part.abroad().contains(to);
		Optional<RailForms.LineProblem> problem = isAbroad ? Optional.empty() : RailForms.problem(part, from, to);
		problem.ifPresentOrElse(
			p -> card.child(Sections.text(theme, "negative",
				"civilizations.rail.problem." + p.name().toLowerCase(Locale.ROOT))),
			() -> card.child(Sections.cell(theme, "ink_muted",
				Component.translatable("civilizations.rail.plan_note", RailForms.distance(from, to)), INNER)));
		ButtonComponent order = Sections.button(Component.translatable(
				isAbroad ? "civilizations.rail.deal.propose" : "civilizations.rail.order"), 120, 20, () -> {
			ClientPlayNetworking.send(isAbroad
				? new DealAction(0, ViewPart.DealVerb.PROPOSE, to.villageId(), from.villageId())
				: new OrderLine(from.villageId(), to.villageId()));
			page = Page.LINES;
			refresh.run();
		});
		order.active(problem.isEmpty());
		card.child(order);
		return card;
	}

	private static ViewPart.StationRow choose(List<ViewPart.StationRow> stations, int villageId,
			ViewPart.StationRow fallback) {
		return stations.stream().filter(s -> s.villageId() == villageId).findFirst().orElse(fallback);
	}

	private static ViewPart.StationRow home(RealmView view, List<ViewPart.StationRow> stations) {
		return stations.stream().filter(s -> s.name().equals(view.header().villageName())).findFirst()
			.orElse(stations.getFirst());
	}

	private static ViewPart.StationRow firstOther(List<ViewPart.StationRow> stations, ViewPart.StationRow from) {
		return stations.stream().filter(s -> s.villageId() != from.villageId()).findFirst().orElse(from);
	}

	private static String statusToken(EdgeStatus status) {
		return switch (status) {
			case ACTIVE -> "positive";
			case BLOCKED, FAILED -> "negative";
			case PLANNING, BUILDING, QUOTED -> "accent";
			case ABANDONED -> "ink_muted";
		};
	}

	private static Item carItem(CarKind car) {
		return switch (car) {
			case LOCOMOTIVE -> Items.FURNACE_MINECART;
			case WAGON -> Items.CHEST_MINECART;
			case COACH -> Items.MINECART;
		};
	}

	private static Component carName(CarKind car) {
		return Component.translatable("civilizations.rail.car." + car.name().toLowerCase(Locale.ROOT));
	}

	private static Component carsText(List<CarKind> cars) {
		return Component.translatable("civilizations.rail.cars_text",
			cars.stream().filter(c -> c == CarKind.WAGON).count(),
			cars.stream().filter(c -> c == CarKind.COACH).count());
	}

	private static Optional<Item> item(String id) {
		Identifier parsed = Identifier.tryParse(id);
		if (parsed == null) {
			return Optional.empty();
		}
		Item item = BuiltInRegistries.ITEM.getValue(parsed);
		return item == Items.AIR ? Optional.empty() : Optional.of(item);
	}
}
