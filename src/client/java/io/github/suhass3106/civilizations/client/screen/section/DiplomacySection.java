package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.PayFine;
import io.github.suhass3106.civilizations.network.RealmPayloads.RenameKingdom;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetBanner;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetKingdomColour;
import io.github.suhass3106.civilizations.sim.kingdom.Banner;
import io.github.suhass3106.civilizations.sim.kingdom.KingdomNames;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.TextBoxComponent;
import io.wispforest.owo.ui.component.UIComponents;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import io.wispforest.owo.ui.core.VerticalAlignment;
import io.wispforest.owo.ui.util.UISounds;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

public final class DiplomacySection {
	private static final int LEFT_WIDTH = 152;
	private static final int RIGHT_WIDTH = 194;
	private static final int GAP = 6;
	private static final int SWATCH_SIZE = 12;

	private DiplomacySection() {
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		FlowLayout root = Sections.fixedRow(Sections.WIDTH, height, GAP);
		root.verticalAlignment(VerticalAlignment.TOP);
		root.child(ownKingdomCard(view, theme, height));
		root.child(knownKingdomsCard(view, theme, height));
		return root;
	}

	private static FlowLayout ownKingdomCard(RealmView view, Theme theme, int height) {
		ViewPart.Header header = view.header();
		int inner = LEFT_WIDTH - 12;
		FlowLayout card = Sections.card(theme, LEFT_WIDTH, height);
		card.child(Sections.cell(theme, "head", Component.literal(header.kingdomName()), inner));

		TextBoxComponent nameBox = UIComponents.textBox(Sizing.fixed(inner - 46), header.kingdomName());
		nameBox.setMaxLength(24);
		FlowLayout nameRow = Sections.fixedRow(inner, 18, 3);
		nameRow.child(nameBox);
		nameRow.child(Sections.button(Component.translatable("civilizations.diplomacy.rename"), 42, 16,
			() -> ClientPlayNetworking.send(new RenameKingdom(nameBox.getValue()))));
		card.child(nameRow);

		card.child(Sections.text(theme, "ink_muted", "civilizations.diplomacy.banner"));
		card.child(bannerControls(header.kingdomBanner(), header.kingdomColour(), inner, theme));

		card.child(Sections.text(theme, "ink_muted", "civilizations.diplomacy.colour"));
		Set<Integer> used = view.kingdoms().rows().stream()
			.map(r -> ARGB.transparent(r.colour()))
			.collect(Collectors.toSet());
		card.child(colourGrid(ARGB.transparent(header.kingdomColour()), used, theme));
		return card;
	}

	private static FlowLayout bannerControls(Banner banner, int kingdomColour, int width, Theme theme) {
		FlowLayout row = Sections.fixedRow(width, 28, 6);
		row.child(bannerSwatch(banner, theme));
		FlowLayout buttons = Sections.column(2);
		buttons.child(Sections.button(Component.translatable("civilizations.diplomacy.pattern"), width - 26, 12,
			() -> ClientPlayNetworking.send(new SetBanner(nextPattern(banner, kingdomColour)))));
		buttons.child(Sections.button(Component.translatable("civilizations.diplomacy.accent"), width - 26, 12,
			() -> ClientPlayNetworking.send(new SetBanner(nextLayerColour(banner, kingdomColour)))));
		row.child(buttons);
		return row;
	}

	private static FlowLayout bannerSwatch(Banner banner, Theme theme) {
		FlowLayout swatch = UIContainers.verticalFlow(Sizing.fixed(16), Sizing.fixed(26));
		swatch.surface(Surface.flat(ARGB.opaque(banner.base())).and(Surface.outline(theme.colour("edge"))));
		swatch.padding(Insets.of(3));
		swatch.gap(2);
		for (Banner.Layer layer : banner.layers()) {
			FlowLayout stripe = UIContainers.verticalFlow(Sizing.fixed(10), Sizing.fixed(4));
			stripe.surface(Surface.flat(ARGB.opaque(layer.colour())));
			swatch.child(stripe);
		}
		return swatch;
	}

	private static Banner nextPattern(Banner current, int kingdomColour) {
		List<String> patterns = Banner.PATTERNS;
		int base = ARGB.transparent(kingdomColour);
		if (current.layers().isEmpty()) {
			return new Banner(base, List.of(new Banner.Layer(patterns.get(0), Banner.DEFAULT_ACCENT)));
		}
		Banner.Layer first = current.layers().get(0);
		int nextIdx = (patterns.indexOf(first.pattern()) + 1) % patterns.size();
		List<Banner.Layer> next = new ArrayList<>(current.layers());
		next.set(0, new Banner.Layer(patterns.get(nextIdx), first.colour()));
		return new Banner(current.base(), next);
	}

	private static Banner nextLayerColour(Banner current, int kingdomColour) {
		List<Integer> palette = KingdomNames.palette();
		int base = ARGB.transparent(kingdomColour);
		if (current.layers().isEmpty()) {
			return new Banner(base, List.of(new Banner.Layer(Banner.PATTERNS.get(0), palette.get(0))));
		}
		Banner.Layer first = current.layers().get(0);
		int nextIdx = (palette.indexOf(ARGB.transparent(first.colour())) + 1) % palette.size();
		List<Banner.Layer> next = new ArrayList<>(current.layers());
		next.set(0, new Banner.Layer(first.pattern(), palette.get(nextIdx)));
		return new Banner(current.base(), next);
	}

	private static FlowLayout colourGrid(int activeRgb, Set<Integer> used, Theme theme) {
		FlowLayout grid = Sections.column(2);
		List<Integer> palette = KingdomNames.palette();
		for (int rowIdx = 0; rowIdx < palette.size(); rowIdx += 8) {
			FlowLayout row = Sections.row(2);
			int end = Math.min(palette.size(), rowIdx + 8);
			for (int i = rowIdx; i < end; i++) {
				int rgb = ARGB.transparent(palette.get(i));
				boolean mine = rgb == activeRgb;
				boolean taken = used.contains(rgb) && !mine;
				FlowLayout box = UIContainers.verticalFlow(Sizing.fixed(SWATCH_SIZE), Sizing.fixed(SWATCH_SIZE));
				int edge = mine ? theme.colour("banner_title")
					: taken ? theme.colour("header") : theme.colour("edge");
				box.surface(Surface.flat(ARGB.opaque(rgb)).and(Surface.outline(edge)));
				if (!taken) {
					box.mouseDown().subscribe((event, doubled) -> {
						UISounds.playButtonSound();
						ClientPlayNetworking.send(new SetKingdomColour(rgb));
						return true;
					});
				}
				row.child(box);
			}
			grid.child(row);
		}
		return grid;
	}

	private static FlowLayout knownKingdomsCard(RealmView view, Theme theme, int height) {
		int inner = RIGHT_WIDTH - 12;
		FlowLayout card = Sections.card(theme, RIGHT_WIDTH, height);
		card.child(Sections.text(theme, "head", "civilizations.diplomacy.kingdoms"));
		FlowLayout list = Sections.column(4);
		if (view.kingdoms().rows().isEmpty()) {
			list.child(Sections.cell(theme, "ink_muted",
				Component.translatable("civilizations.diplomacy.none"), inner - Sections.GUTTER));
		} else {
			for (ViewPart.KingdomRow row : view.kingdoms().rows()) {
				list.child(kingdomRow(row, theme, inner - Sections.GUTTER));
			}
		}
		card.child(Sections.scroll(theme, inner, Math.max(40, height - 24), list));
		return card;
	}

	private static FlowLayout kingdomRow(ViewPart.KingdomRow row, Theme theme, int width) {
		FlowLayout box = Sections.column(2);
		box.sizing(Sizing.fixed(width), Sizing.content());
		box.padding(Insets.of(3));
		box.surface(Surface.flat(theme.colour("stripe")).and(Surface.outline(theme.colour("edge"))));

		FlowLayout top = Sections.fixedRow(width - 6, 12, 4);
		FlowLayout swatch = UIContainers.verticalFlow(Sizing.fixed(8), Sizing.fixed(8));
		swatch.surface(Surface.flat(ARGB.opaque(row.colour())));
		top.child(swatch);
		top.child(Sections.text(theme, "head", Component.literal(row.name())));
		box.child(top);

		String standingKey = "civilizations.standing.label." + row.standing().name().toLowerCase(Locale.ROOT);
		box.child(Sections.text(theme, "ink_muted", "civilizations.diplomacy.summary",
			row.settlements(), Component.translatable(standingKey), row.reputation()));
		if (row.fine() > 0) {
			box.child(Sections.button(Component.translatable("civilizations.diplomacy.pay_fine", row.fine()),
				width - 8, 16, () -> ClientPlayNetworking.send(new PayFine(row.id()))));
		}
		return box;
	}
}
