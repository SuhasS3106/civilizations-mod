package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.map.FogTexture;
import io.github.suhass3106.civilizations.client.map.ForecastTextures;
import io.github.suhass3106.civilizations.client.map.MapCameraState;
import io.github.suhass3106.civilizations.client.map.MapTerrainTexture;
import io.github.suhass3106.civilizations.client.screen.KeptScroll;
import io.github.suhass3106.civilizations.client.screen.MapComponent;
import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.AirPayloads.AirOrder;
import io.github.suhass3106.civilizations.network.AirPayloads.BringUp;
import io.github.suhass3106.civilizations.network.AirPayloads.Order;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.ui.ReadableIds;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart.BaseRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.PlaneRow;
import io.github.suhass3106.civilizations.ui.view.ViewPart.PlaneState;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import io.wispforest.owo.ui.util.UISounds;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class AirSection {
	private static final int BASES_WIDTH = 84;
	private static final int PLANES_WIDTH = 120;
	private static final int GAP = 5;
	private static final int MAP_WIDTH = Sections.WIDTH - BASES_WIDTH - PLANES_WIDTH - 2 * GAP;
	private static final int BUTTON_HEIGHT = 14;
	private static final int BUTTON_GAP = 2;
	private static final int HEAD_HEIGHT = 12;
	private static final int LEAST_MAP = 48;
	private static final int NO_PLANE = -1;
	private static final String NEEDS_AIRCRAFT = "civilizations.air.needs_aircraft";

	private static int chosenBase;
	private static int chosenPlane = NO_PLANE;
	private static Pos target;

	private final Theme theme;
	private final int height;
	private final FlowLayout root;
	private final FlowLayout bases;
	private final FlowLayout planes;
	private final FlowLayout orders;
	private final MapComponent map;
	private RealmView view;

	public AirSection(RealmView view, int height, MapTerrainTexture terrain, ForecastTextures forecast, FogTexture fog,
			MapCameraState camera) {
		this.height = height;
		theme = Theme.forEra(view.header().era());
		root = Sections.fixedRow(Sections.WIDTH, height, GAP);
		bases = column(BASES_WIDTH);
		planes = column(PLANES_WIDTH);
		FlowLayout right = column(MAP_WIDTH);
		int side = Math.clamp(height - 2 * (BUTTON_HEIGHT + BUTTON_GAP), LEAST_MAP, MAP_WIDTH);
		map = new MapComponent(side, view, theme, terrain, forecast, fog, camera);
		map.pickTarget(Optional.ofNullable(target), place -> {
			target = place;
			fillOrders();
		});
		orders = Sections.column(BUTTON_GAP);
		right.child(map);
		right.child(orders);
		root.child(bases);
		root.child(planes);
		root.child(right);
		root.verticalAlignment(VerticalAlignment.TOP);
		refresh(view);
	}

	private FlowLayout column(int width) {
		FlowLayout column = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.fixed(height));
		column.gap(BUTTON_GAP);
		return column;
	}

	public static boolean isShown(RealmView view) {
		return !view.air().bases().isEmpty();
	}

	public static void reset() {
		chosenBase = 0;
		chosenPlane = NO_PLANE;
		target = null;
	}

	public FlowLayout root() {
		return root;
	}

	public MapComponent map() {
		return map;
	}

	public void refresh(RealmView next) {
		view = next;
		List<Double> offsets = KeptScroll.offsets(root);
		chosenBase = Math.clamp(chosenBase, 0, Math.max(0, view.air().bases().size() - 1));
		fillBases();
		fillPlanes();
		fillOrders();
		KeptScroll.restore(root, offsets);
	}

	private List<PlaneRow> planesOfTheBase() {
		List<BaseRow> rows = view.air().bases();
		return rows.isEmpty() ? List.of() : rows.get(chosenBase).planes();
	}

	private Optional<PlaneRow> plane() {
		return planesOfTheBase().stream().filter(row -> row.craftId() == chosenPlane).findFirst();
	}

	private void fillBases() {
		bases.clearChildren();
		bases.child(Sections.text(theme, "head", "civilizations.air.bases"));
		FlowLayout list = Sections.column(BUTTON_GAP);
		int width = BASES_WIDTH - Sections.GUTTER;
		List<BaseRow> rows = view.air().bases();
		for (int i = 0; i < rows.size(); i++) {
			BaseRow base = rows.get(i);
			int index = i;
			FlowLayout card = choice(width, i == chosenBase, () -> {
				chosenBase = index;
				chosenPlane = NO_PLANE;
			});
			card.child(Sections.cell(theme, "ink", base.name().isEmpty()
				? Component.translatable("civilizations.air.no_base") : Component.literal(base.name()), width - 6));
			card.child(Sections.cell(theme, "ink_muted", base.places() == 0
				? Component.translatable("civilizations.air.aircraft", base.planes().size())
				: Component.translatable(base.ship() ? "civilizations.air.ship_places" : "civilizations.air.field_places",
					base.planes().size(), base.places()), width - 6));
			list.child(card);
		}
		bases.child(Sections.scroll(theme, BASES_WIDTH, height - HEAD_HEIGHT, list));
	}

	private void fillPlanes() {
		planes.clearChildren();
		planes.child(Sections.text(theme, "head", "civilizations.air.planes"));
		FlowLayout list = Sections.column(BUTTON_GAP);
		int width = PLANES_WIDTH - Sections.GUTTER;
		List<PlaneRow> rows = planesOfTheBase();
		if (rows.isEmpty()) {
			list.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.air.empty"), width));
		}
		for (PlaneRow row : rows) {
			FlowLayout card = choice(width, row.craftId() == chosenPlane, () -> chosenPlane = row.craftId());
			card.child(Sections.cell(theme, "ink", ReadableIds.unit(row.typeId()), width - 6));
			card.child(Sections.cell(theme, stateToken(row.state()), Component.translatable(
				"civilizations.air.state." + word(row.state())), width - 6));
			card.child(Sections.cell(theme, "ink_muted",
				Component.translatable("civilizations.air.supply", row.fuelPercent(), row.ammunition()), width - 6));
			list.child(card);
		}
		int listHeight = height - HEAD_HEIGHT - BUTTON_HEIGHT - BUTTON_GAP;
		planes.child(Sections.scroll(theme, PLANES_WIDTH, listHeight, list));
		ButtonComponent bringUp = Sections.button(Component.translatable("civilizations.air.bring_up"), width,
			BUTTON_HEIGHT, () -> plane().ifPresent(row -> ClientPlayNetworking.send(new BringUp(row.craftId()))));
		explain(bringUp, plane().isEmpty() ? Optional.of(NEEDS_AIRCRAFT)
			: plane().filter(row -> row.state() == PlaneState.BELOW_DECK).isPresent() ? Optional.empty()
				: Optional.of("civilizations.air.not_below_deck"));
		planes.child(bringUp);
	}

	private void fillOrders() {
		orders.clearChildren();
		orders.child(pair(Order.STRIKE, Order.PATROL));
		orders.child(pair(Order.ESCORT, Order.RETURN));
	}

	private FlowLayout pair(Order first, Order second) {
		FlowLayout row = Sections.fixedRow(MAP_WIDTH, BUTTON_HEIGHT, BUTTON_GAP);
		row.child(button(first));
		row.child(button(second));
		return row;
	}

	private ButtonComponent button(Order order) {
		ButtonComponent button = Sections.button(Component.translatable("civilizations.air.order." + word(order)),
			(MAP_WIDTH - BUTTON_GAP) / 2, BUTTON_HEIGHT, () -> send(order));
		explain(button, refusal(plane().map(PlaneRow::state), order, target != null));
		return button;
	}

	private static void explain(ButtonComponent button, Optional<String> refusal) {
		button.active(refusal.isEmpty());
		refusal.ifPresent(key -> Sections.explain(button, Component.translatable(key)));
	}

	private void send(Order order) {
		Optional<Vec3d> place = order == Order.RETURN ? Optional.empty()
			: Optional.ofNullable(target).map(at -> new Vec3d(at.x() + 0.5, at.y(), at.z() + 0.5));
		plane().ifPresent(row -> ClientPlayNetworking.send(new AirOrder(row.craftId(), order, place)));
	}

	static Optional<String> refusal(Optional<PlaneState> state, Order order, boolean hasTarget) {
		if (state.isEmpty()) {
			return Optional.of(NEEDS_AIRCRAFT);
		}
		if (order == Order.RETURN) {
			return state.get() == PlaneState.FLIES ? Optional.empty()
				: Optional.of("civilizations.air.recall.no_mission");
		}
		return switch (state.get()) {
			case FLIES, RETURNS -> Optional.of("civilizations.flight.refused.busy");
			case REPAIRS -> Optional.of("civilizations.air.not_ready");
			case NO_FUEL -> Optional.of("civilizations.flight.refused.no_fuel");
			case READY, BELOW_DECK -> hasTarget ? Optional.empty() : Optional.of("civilizations.air.needs_target");
		};
	}

	private FlowLayout choice(int width, boolean chosen, Runnable choose) {
		FlowLayout card = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.content());
		card.padding(Insets.of(3));
		card.gap(1);
		Surface resting = Sections.boxed(theme, chosen ? "stripe" : "card", chosen ? "accent" : "edge");
		card.surface(resting);
		card.mouseDown().subscribe((event, doubled) -> {
			UISounds.playButtonSound();
			choose.run();
			refresh(view);
			return true;
		});
		return card;
	}

	private static String stateToken(PlaneState state) {
		return switch (state) {
			case READY, BELOW_DECK -> "positive";
			case FLIES, RETURNS -> "ink";
			case REPAIRS, NO_FUEL -> "negative";
		};
	}

	private static String word(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}
}
