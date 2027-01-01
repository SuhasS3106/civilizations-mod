package io.github.suhass3106.civilizations.client.screen;

import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.sim.DayAccount;
import io.github.suhass3106.civilizations.sim.Ids;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.ui.view.Meters;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.component.ItemComponent;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.ScrollContainer;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.HorizontalAlignment;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Positioning;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.UIComponent;
import io.wispforest.owo.ui.core.VerticalAlignment;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class Sections {
	public static final int WIDTH = 352;
	public static final int SCROLLBAR = 4;
	public static final int GUTTER = SCROLLBAR + 2;
	public static final int ROW_WIDTH = WIDTH - GUTTER;
	public static final int SLIM_BAR = 7;
	private static final int TOOLTIP_WIDTH = 190;

	private static final Identifier VILLAGER = Identifier.withDefaultNamespace("textures/entity/villager/villager.png");

	private Sections() {
	}

	public static LabelComponent text(Theme theme, String token, Component text) {
		LabelComponent label = UIComponents.label(text);
		label.color(theme.color(token));
		label.shadow(false);
		return label;
	}

	public static LabelComponent text(Theme theme, String token, String key, Object... args) {
		return text(theme, token, Component.translatable(key, args));
	}

	public static LabelComponent cell(Theme theme, String token, Component text, int width) {
		LabelComponent label = text(theme, token, text);
		label.horizontalSizing(Sizing.fixed(width));
		return label;
	}

	public static LabelComponent cellRight(Theme theme, String token, Component text, int width) {
		LabelComponent label = cell(theme, token, text, width);
		label.horizontalTextAlignment(HorizontalAlignment.RIGHT);
		return label;
	}

	public static BigText big(Theme theme, String token, Component text, int scale) {
		return new BigText(text, scale, theme.colour(token));
	}

	public static FlowLayout column(int gap) {
		FlowLayout flow = UIContainers.verticalFlow(Sizing.content(), Sizing.content());
		flow.gap(gap);
		return flow;
	}

	public static FlowLayout row(int gap) {
		FlowLayout flow = UIContainers.horizontalFlow(Sizing.content(), Sizing.content());
		flow.gap(gap);
		flow.verticalAlignment(VerticalAlignment.CENTER);
		return flow;
	}

	public static FlowLayout fixedRow(int width, int height, int gap) {
		FlowLayout flow = UIContainers.horizontalFlow(Sizing.fixed(width), Sizing.fixed(height));
		flow.gap(gap);
		flow.verticalAlignment(VerticalAlignment.CENTER);
		return flow;
	}

	public static FlowLayout stripedRow(Theme theme, int index, int height, int gap) {
		FlowLayout flow = fixedRow(ROW_WIDTH, height, gap);
		flow.padding(Insets.left(3));
		if (index % 2 == 0) {
			flow.surface(Surface.flat(theme.colour("stripe")));
		}
		return flow;
	}

	public static Surface boxed(Theme theme, String fill, String edge) {
		return Surface.flat(theme.colour(fill)).and(Surface.outline(theme.colour(edge)));
	}

	public static FlowLayout panel(Theme theme, Sizing width, Sizing height) {
		FlowLayout flow = UIContainers.verticalFlow(width, height);
		flow.surface(boxed(theme, "panel", "edge"));
		flow.padding(Insets.of(4));
		flow.gap(2);
		return flow;
	}

	public static FlowLayout card(Theme theme, int width, int height) {
		FlowLayout flow = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.fixed(height));
		flow.surface(boxed(theme, "card", "edge"));
		flow.padding(Insets.of(5));
		flow.gap(2);
		return flow;
	}

	public static FlowLayout block(Theme theme, String token, int width, int height) {
		FlowLayout block = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.fixed(height));
		block.surface(Surface.flat(theme.colour(token)));
		return block;
	}

	public static FlowLayout rule(Theme theme, int width) {
		return block(theme, "edge", width, 1);
	}

	public static Gauge bar(Theme theme, int width, int height, int percent, String fillToken) {
		return new Gauge(theme, width, height, percent, fillToken);
	}

	public static FlowLayout chart(Theme theme, List<DayAccount> ledger, int barWidth, int gap, int half,
			boolean labelled) {
		FlowLayout chart = UIContainers.horizontalFlow(Sizing.content(), Sizing.content());
		chart.gap(gap);
		int[] bars = Meters.ledgerBars(ledger, half);
		for (int i = 0; i < bars.length; i++) {
			chart.child(day(theme, ledger.get(i).day(), bars[i], barWidth, half, labelled));
		}
		return chart;
	}

	private static FlowLayout day(Theme theme, long number, int bar, int width, int half, boolean labelled) {
		FlowLayout up = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.fixed(half));
		up.verticalAlignment(VerticalAlignment.BOTTOM);
		if (bar > 0) {
			up.child(block(theme, "positive", width, bar));
		}
		FlowLayout down = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.fixed(half));
		if (bar < 0) {
			down.child(block(theme, "negative", width, -bar));
		}
		FlowLayout day = column(0);
		day.horizontalAlignment(HorizontalAlignment.CENTER);
		day.child(up);
		day.child(rule(theme, width));
		day.child(down);
		if (labelled) {
			day.child(text(theme, "ink_muted", "civilizations.treasury.day_short", number));
		}
		return day;
	}

	public static <C extends UIComponent> ScrollContainer<C> scroll(Theme theme, int height, C content) {
		return scroll(theme, WIDTH, height, content);
	}

	public static <C extends UIComponent> ScrollContainer<C> scroll(Theme theme, int width, int height, C content) {
		ScrollContainer<C> scroll = new KeptScroll<>(width, height, content);
		scroll.scrollbarThiccness(SCROLLBAR);
		scroll.scrollbar(scrollbar(theme.colour("track"), theme.colour("edge")));
		return scroll;
	}

	private static ScrollContainer.Scrollbar scrollbar(int track, int thumb) {
		return (graphics, x, y, width, height, trackX, trackY, trackWidth, trackHeight, touched, direction, active) -> {
			if (!active) {
				return;
			}
			graphics.fill(trackX, trackY, trackX + trackWidth, trackY + trackHeight, track);
			graphics.fill(x, y, x + width, y + height, thumb);
		};
	}

	public static ItemComponent icon(Item item, int size) {
		ItemComponent icon = UIComponents.item(new ItemStack(item));
		icon.sizing(Sizing.fixed(size));
		return icon;
	}

	public static Item buildingItem(String definitionId) {
		return switch (Ids.path(definitionId)) {
			case "house" -> Items.OAK_DOOR;
			case "bunkhouse" -> Items.BED.red();
			case "lumber_camp" -> Items.IRON_AXE;
			case "mining_camp" -> Items.IRON_PICKAXE;
			case "loading_platform" -> Items.CHEST_MINECART;
			case "coal_mine" -> Items.COAL;
			case "steelworks" -> Items.NETHERITE_INGOT;
			case "power_station" -> Items.REDSTONE;
			case "electronics_factory" -> Items.COMPARATOR;
			case "radar_station" -> Items.DAYLIGHT_DETECTOR;
			case "missile_site" -> Items.FIREWORK_ROCKET;
			case "jet_airfield" -> Items.ELYTRA;
			case "helicopter_pad" -> Items.FEATHER;
			case "balloon_site" -> Items.LEAD;
			case "outpost" -> Items.LANTERN;
			case "refinery" -> Items.BLAST_FURNACE;
			case "gunpowder_factory" -> Items.GUNPOWDER;
			case "gunsmith_shop" -> CivItems.MUSKET;
			case "arsenal" -> Items.ANVIL;
			case "cannon_post" -> Items.DISPENSER;
			case "star_fort", "star_fort_corner", "star_fort_gate" -> Items.STONE_BRICK_WALL;
			case "university" -> Items.BOOKSHELF;
			case "wheat_field" -> Items.WHEAT;
			case "large_field" -> Items.HAY_BLOCK;
			case "warehouse" -> Items.BARREL;
			case "train_station" -> Items.RAIL;
			case "town_hall" -> Items.BELL;
			case "town_square" -> Items.CHISELED_STONE_BRICKS;
			default -> Items.BRICKS;
		};
	}

	public static FlowLayout face() {
		FlowLayout face = UIContainers.verticalFlow(Sizing.fixed(8), Sizing.fixed(11));
		face.allowOverflow(true);
		face.child(UIComponents.texture(VILLAGER, 8, 8, 8, 10, 64, 64));
		UIComponent nose = UIComponents.texture(VILLAGER, 26, 2, 2, 4, 64, 64);
		nose.positioning(Positioning.absolute(3, 7));
		face.child(nose);
		return face;
	}

	public static void explain(UIComponent component, Component text) {
		component.tooltip(Minecraft.getInstance().font.split(text, TOOLTIP_WIDTH).stream()
			.map(ClientTooltipComponent::create).toList());
	}

	public static int widest(Stream<Component> texts) {
		return texts.mapToInt(text -> Minecraft.getInstance().font.width(text)).max().orElse(0);
	}

	public static String tierToken(Meters.Tier tier) {
		return switch (tier) {
			case POSITIVE -> "positive";
			case ACCENT -> "accent";
			case NEGATIVE -> "negative";
		};
	}

	public static ButtonComponent button(Component text, Runnable action) {
		return UIComponents.button(text, b -> action.run());
	}

	public static ButtonComponent button(Component text, int width, int height, Runnable action) {
		ButtonComponent button = button(text, action);
		button.sizing(Sizing.fixed(width), Sizing.fixed(height));
		return button;
	}

	public static String linkToken(LinkState state) {
		return switch (state) {
			case WORKING -> "positive";
			case BROKEN -> "negative";
			case NO_ROUTE -> "ink_muted";
		};
	}

	public static String key(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}

	public static Component buildingName(String definitionId) {
		return BuildingNames.of(definitionId);
	}
}
