package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuildRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.ChangeComplex;
import io.github.suhass3106.civilizations.network.RealmPayloads.ComplexChange;
import io.github.suhass3106.civilizations.network.RealmPayloads.DemolishRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetAutoGrowth;
import io.github.suhass3106.civilizations.network.RealmPayloads.UpgradeRequest;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.sim.economy.Power;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.github.suhass3106.civilizations.ui.view.BuildingSearch;
import io.wispforest.owo.ui.component.ItemComponent;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.UIComponent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;

public final class BuildSection {
	private enum Page {
		CATALOGUE,
		QUEUE,
		BUILDINGS
	}

	private static final Set<Integer> ARMED = new HashSet<>();
	private static final Component LEVEL_HEADING = Component.translatable("civilizations.build.column.level");
	private static final int ABOVE_LIST = 22;
	private static final int WORDS_WIDTH = 150;
	private static final int PRICE_WIDTH = 94;
	private static final int CHIP_HEIGHT = 12;
	private static final int CHIP_GAP = 5;
	private static final int JOB_SEGMENTS = 10;
	private static final int ID_WIDTH = 26;
	private static final int NAME_WIDTH = 78;
	private static final int CELL_PAD = 6;
	private static final int STAFF_WIDTH = 56;
	private static final int STAFF_GAP = 10;
	private static final int UPGRADE_WIDTH = 56;
	private static final int DEMOLISH_WIDTH = 60;
	private static final int MAX_QUERY = 40;
	private static final int SEARCH_HEIGHT = 24;
	private static final int HEADINGS_LEFT = 22;
	private static final int COUNT_RIGHT = 3;

	private static final int NOT_ARMED = -1;

	private static int removalArmedFor = NOT_ARMED;
	private static Page page = Page.CATALOGUE;
	private static String query = "";
	private static TextBoxComponent search;
	private static LabelComponent shownCount;

	private BuildSection() {
	}

	public static void disarm() {
		ARMED.clear();
		removalArmedFor = NOT_ARMED;
		search = null;
		shownCount = null;
	}

	public static void showCatalogue() {
		page = Page.CATALOGUE;
	}

	public static FlowLayout build(RealmView view, int height, Runnable closeScreen, Runnable openPage,
			Runnable refresh) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.BuildPart part = view.build();
		FlowLayout root = Sections.column(4);
		FlowLayout top = pages(openPage);
		if (view.header().complex() == ViewPart.ComplexSize.NO_COMPLEX) {
			growthSwitch(top, theme, part.growth());
		} else {
			complexButtons(top, view.header(), refresh);
		}
		root.child(top);
		FlowLayout list = Sections.column(page == Page.BUILDINGS ? 0 : 3);
		int above = ABOVE_LIST;
		switch (page) {
			case CATALOGUE -> part.catalogue().forEach(entry -> list.child(catalogue(theme, entry, closeScreen)));
			case QUEUE -> queue(theme, part, list);
			case BUILDINGS -> {
				buildings(theme, part.buildings(), root, list, refresh);
				above += SEARCH_HEIGHT;
			}
		}
		root.child(Sections.scroll(theme, height - above, list));
		return root;
	}

	private static FlowLayout pages(Runnable refresh) {
		FlowLayout line = Sections.fixedRow(Sections.WIDTH, 18, 4);
		line.child(pageButton(Page.CATALOGUE, 76, refresh));
		line.child(pageButton(Page.QUEUE, 76, refresh));
		line.child(pageButton(Page.BUILDINGS, 94, refresh));
		return line;
	}

	private static void complexButtons(FlowLayout line, ViewPart.Header header, Runnable refresh) {
		int id = header.villageId();
		ButtonComponent enlarge = Sections.button(Component.translatable("civilizations.complex.enlarge"), 46, 18,
			() -> ClientPlayNetworking.send(new ChangeComplex(id, ComplexChange.ENLARGE)));
		enlarge.active(header.complex() == ViewPart.ComplexSize.SMALL);
		line.child(enlarge);
		boolean armed = removalArmedFor == id;
		line.child(Sections.button(Component.translatable(
			armed ? "civilizations.complex.remove_confirm" : "civilizations.complex.remove"), 46, 18, () -> {
				if (armed) {
					ClientPlayNetworking.send(new ChangeComplex(id, ComplexChange.REMOVE));
				}
				removalArmedFor = armed ? NOT_ARMED : id;
				refresh.run();
			}));
	}

	private static void growthSwitch(FlowLayout line, Theme theme, ViewPart.GrowthRow growth) {
		line.child(Sections.cellRight(theme, "ink_muted",
			Component.translatable("civilizations.growth.label"), 54));
		String state = growth.on() ? "civilizations.growth.button.on" : "civilizations.growth.button.off";
		line.child(Sections.button(Component.translatable(state), 36, 18,
			() -> ClientPlayNetworking.send(new SetAutoGrowth(!growth.on()))));
	}

	private static ButtonComponent pageButton(Page target, int width, Runnable refresh) {
		ButtonComponent button = Sections.button(
			Component.translatable("civilizations.build.page." + target.name().toLowerCase(Locale.ROOT)), width, 18,
			() -> {
				page = target;
				refresh.run();
			});
		button.active(page != target);
		return button;
	}

	private static FlowLayout catalogue(Theme theme, ViewPart.CatalogueEntry entry, Runnable closeScreen) {
		boolean met = entry.requirements().stream().allMatch(r -> r.have() >= r.min());
		FlowLayout card = Sections.fixedRow(Sections.ROW_WIDTH, 30, 6);
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.left(6));
		card.child(Sections.icon(Sections.buildingItem(entry.id()), 16));
		FlowLayout words = Sections.column(2);
		words.child(Sections.cell(theme, "ink", Sections.buildingName(entry.id()), WORDS_WIDTH));
		words.child(met
			? Sections.cell(theme, "ink_muted", gives(entry.category(), entry.effects()), WORDS_WIDTH)
			: missing(theme, entry.requirements()));
		card.child(words);
		card.child(price(theme, entry.cost()));
		ButtonComponent order = Sections.button(Component.translatable("civilizations.build.order"), 56, 20, () -> {
			ClientPlayNetworking.send(new BuildRequest(entry.id()));
			closeScreen.run();
		});
		order.active(met && entry.affordable());
		if (!order.active()) {
			order.tooltip(Component.translatable(entry.affordable() ? "civilizations.invalid.requirements"
				: "civilizations.invalid.cannot_afford"));
		}
		card.child(order);
		return card;
	}

	private static Component gives(String category, Effects effects) {
		List<Component> parts = new ArrayList<>();
		add(parts, "beds", effects.beds());
		add(parts, "food", effects.foodPerDay());
		add(parts, "jobs", effects.jobSlots());
		add(parts, "storage", effects.storage());
		add(parts, "radius", effects.buildRadius());
		if (parts.isEmpty()) {
			return Component.translatableWithFallback("civilizations.category." + category, category);
		}
		return Component.literal(parts.stream().map(Component::getString).collect(Collectors.joining(", ")));
	}

	private static void add(List<Component> parts, String key, int amount) {
		if (amount > 0) {
			parts.add(Component.translatable("civilizations.build.gives." + key, amount));
		}
	}

	private static FlowLayout missing(Theme theme, List<ViewPart.RequirementRow> requirements) {
		FlowLayout line = Sections.fixedRow(WORDS_WIDTH, CHIP_HEIGHT, CHIP_GAP);
		line.child(Sections.text(theme, "negative", "civilizations.build.needs_label"));
		requirements.stream().filter(r -> r.have() < r.min()).forEach(r -> line.child(missing(theme, r)));
		return line;
	}

	private static UIComponent missing(Theme theme, ViewPart.RequirementRow row) {
		return row.topic()
			.<UIComponent>map(topic -> Sections.text(theme, "negative", "civilizations.topic." + topic))
			.orElseGet(() -> chip(theme, "negative", Sections.buildingItem(row.building()), row.have() + "/" + row.min(),
				Sections.buildingName(row.building())));
	}

	private static FlowLayout price(Theme theme, List<ViewPart.CostRow> cost) {
		FlowLayout line = Sections.fixedRow(PRICE_WIDTH, CHIP_HEIGHT, CHIP_GAP);
		line.horizontalAlignment(HorizontalAlignment.RIGHT);
		cost.forEach(row -> line.child(chip(theme, row.have() >= row.amount() ? "ink" : "negative",
			GoodLabels.icon(row.good()), String.format(Locale.ROOT, "%,d", row.amount()), GoodLabels.name(row.good()))));
		return line;
	}

	private static FlowLayout chip(Theme theme, String token, Item item, String amount, Component name) {
		FlowLayout chip = Sections.row(2);
		chip.child(Sections.icon(item, CHIP_HEIGHT));
		chip.child(Sections.text(theme, token, Component.literal(amount)));
		chip.tooltip(name);
		return chip;
	}

	private static void queue(Theme theme, ViewPart.BuildPart part, FlowLayout list) {
		Component need = part.growth().need()
			.map(n -> (Component) Component.translatable("civilizations.need." + n.name().toLowerCase(Locale.ROOT)))
			.orElse(Component.translatable("civilizations.need.nothing"));
		list.child(Sections.text(theme, "ink_muted", "civilizations.growth.needs", need));
		if (part.jobs().isEmpty()) {
			list.child(Sections.text(theme, "ink_muted", "civilizations.build.queue_empty"));
		}
		part.jobs().forEach(job -> list.child(job(theme, job, part.growth())));
	}

	private static FlowLayout job(Theme theme, ViewPart.JobRow job, ViewPart.GrowthRow growth) {
		FlowLayout card = Sections.fixedRow(Sections.ROW_WIDTH, 40, 6);
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.left(6));
		card.child(Sections.icon(Sections.buildingItem(job.definitionId()), 16));
		FlowLayout words = Sections.column(2);
		FlowLayout top = Sections.row(0);
		top.child(Sections.cell(theme, "ink", Component.translatable("civilizations.build.building",
			Sections.buildingName(job.definitionId()), job.level()), 170));
		boolean planned = growth.jobId().filter(id -> id == job.id()).isPresent();
		top.child(Sections.cellRight(theme, "head",
			planned ? Component.translatable("civilizations.build.planned") : Component.empty(), 136));
		words.child(top);
		words.child(Sections.text(theme, "ink_muted", "civilizations.build.progress",
			Component.translatable("civilizations.stage." + job.stage().name().toLowerCase(Locale.ROOT)),
			job.next(), job.total()));
		words.child(Sections.bar(theme, 306, Sections.SLIM_BAR,
			Meters.percent(job.next(), job.total()), "positive").segments(JOB_SEGMENTS));
		card.child(words);
		return card;
	}

	private static int levelWidth() {
		return Sections.widest(Stream.of(LEVEL_HEADING, Component.literal("00"))) + CELL_PAD;
	}

	public static Optional<TextBoxComponent> searchBox() {
		return page == Page.BUILDINGS ? Optional.ofNullable(search) : Optional.empty();
	}

	private static void buildings(Theme theme, List<ViewPart.BuildingRow> buildings, FlowLayout root,
			FlowLayout list, Runnable refresh) {
		FlowLayout rows = Sections.column(0);
		FlowLayout bar = Sections.fixedRow(Sections.ROW_WIDTH, 20, 4);
		search = UIComponents.textBox(Sizing.fixed(Sections.ROW_WIDTH), query);
		search.setMaxLength(MAX_QUERY);
		search.setHint(Component.translatable("civilizations.build.search"));
		search.onChanged().subscribe(text -> {
			query = text;
			fillBuildings(theme, buildings, rows, refresh);
		});
		bar.child(search);
		root.child(bar);
		FlowLayout headings = Sections.fixedRow(Sections.ROW_WIDTH, 12, 0);
		headings.padding(Insets.left(HEADINGS_LEFT));
		headings.child(Sections.cell(theme, "head", Component.translatable("civilizations.build.column.id"), ID_WIDTH));
		headings.child(Sections.cell(theme, "head",
			Component.translatable("civilizations.build.column.building"), NAME_WIDTH));
		headings.child(Sections.cell(theme, "head", LEVEL_HEADING, levelWidth()));
		headings.child(Sections.cell(theme, "head",
			Component.translatable("civilizations.build.column.staff"), STAFF_WIDTH));
		int columns = HEADINGS_LEFT + ID_WIDTH + NAME_WIDTH + levelWidth() + STAFF_WIDTH;
		shownCount = Sections.cellRight(theme, "ink_muted", Component.empty(),
			Sections.ROW_WIDTH - columns - COUNT_RIGHT);
		headings.child(shownCount);
		list.child(headings);
		list.child(Sections.rule(theme, Sections.ROW_WIDTH));
		list.child(rows);
		fillBuildings(theme, buildings, rows, refresh);
	}

	private static void fillBuildings(Theme theme, List<ViewPart.BuildingRow> buildings, FlowLayout rows,
			Runnable refresh) {
		rows.clearChildren();
		List<ViewPart.BuildingRow> shown = buildings.stream()
			.filter(b -> BuildingSearch.matches(b, Sections.buildingName(b.definitionId()).getString(), query))
			.toList();
		for (int i = 0; i < shown.size(); i++) {
			rows.child(building(theme, shown.get(i), i, refresh));
		}
		if (shown.isEmpty()) {
			rows.child(Sections.text(theme, "ink_muted", "civilizations.build.search_none", query));
		}
		if (shownCount != null) {
			shownCount.text(shown.size() == buildings.size()
				? Component.translatable("civilizations.build.count", buildings.size())
				: Component.translatable("civilizations.build.search_count", shown.size(), buildings.size()));
		}
	}

	private static FlowLayout building(Theme theme, ViewPart.BuildingRow building, int index, Runnable refresh) {
		FlowLayout row = Sections.stripedRow(theme, index, 23, 0);
		ItemComponent icon = Sections.icon(Sections.buildingItem(building.definitionId()), 16);
		icon.margins(Insets.right(3));
		row.child(icon);
		row.child(Sections.cell(theme, "ink_muted", Component.literal("#" + building.id()), ID_WIDTH));
		row.child(Sections.cell(theme, "ink", Sections.buildingName(building.definitionId()), NAME_WIDTH));
		row.child(Sections.cell(theme, "ink", Component.literal(String.valueOf(building.level())), levelWidth()));
		boolean hasNoEnergy = building.problem().filter(Power.Problem.NO_ENERGY::equals).isPresent();
		Component staffText = hasNoEnergy ? Component.translatable("civilizations.build.off.no_energy")
			: building.staffRequired() > 0 || building.staffWorking() > 0
			? Component.translatable("civilizations.build.staff", building.staffWorking(), building.staffRequired())
			: Component.empty();
		String staffToken = hasNoEnergy || building.staffWorking() < building.staffRequired() ? "negative" : "ink_muted";
		LabelComponent staff = Sections.cell(theme, staffToken, staffText, STAFF_WIDTH);
		building.problem().ifPresent(problem -> Sections.explain(staff,
			Component.translatable("civilizations.build.off." + problem.name().toLowerCase(Locale.ROOT) + ".about")));
		staff.margins(Insets.right(STAFF_GAP));
		row.child(staff);
		ButtonComponent upgrade = Sections.button(Component.translatable("civilizations.build.upgrade"),
			UPGRADE_WIDTH, 19,
			() -> ClientPlayNetworking.send(new UpgradeRequest(building.id())));
		upgrade.active(building.upgradable());
		building.next().ifPresent(next -> upgrade.tooltip(next.staff() > 0
			? Component.translatable("civilizations.build.upgrade_cost_staff", GoodLabels.costs(next.cost()), next.staff())
			: Component.translatable("civilizations.build.upgrade_cost", GoodLabels.costs(next.cost()))));
		upgrade.margins(Insets.right(4));
		row.child(upgrade);
		boolean armed = ARMED.contains(building.id());
		ButtonComponent demolish = Sections.button(Component.translatable(
			armed ? "civilizations.build.demolish_confirm" : "civilizations.build.demolish"), DEMOLISH_WIDTH, 19, () -> {
				if (armed) {
					ARMED.remove(building.id());
					ClientPlayNetworking.send(new DemolishRequest(building.id()));
				} else {
					ARMED.add(building.id());
				}
				refresh.run();
			});
		demolish.active(!building.busy());
		row.child(demolish);
		return row;
	}
}
