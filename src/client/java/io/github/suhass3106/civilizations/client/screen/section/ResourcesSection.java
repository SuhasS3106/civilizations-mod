package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.kingdom.StationTowns.Stage;
import io.github.suhass3106.civilizations.sim.world.ResourceLands.Resource;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.container.FlowLayout;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import net.minecraft.network.chat.Component;

public final class ResourcesSection {
	private static final int ROW_GAP = 4;

	private ResourcesSection() {
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.ResourcesPart part = view.resources();
		Map<Integer, String> names = names(view);
		FlowLayout list = Sections.column(5);
		list.child(Sections.text(theme, "head", "civilizations.resources.goods"));
		list.child(goods(theme, part));
		list.child(Sections.cell(theme, "ink", Component.translatable("civilizations.resources.energy",
			String.format(Locale.ROOT, "%,d", part.energy())), Sections.ROW_WIDTH));
		list.child(Sections.text(theme, "head", "civilizations.resources.outposts"));
		if (part.outposts().isEmpty()) {
			list.child(Sections.text(theme, "ink_muted", "civilizations.resources.no_outposts"));
		}
		part.outposts().forEach(outpost -> list.child(outpost(theme, outpost)));
		list.child(Sections.text(theme, "head", "civilizations.resources.links"));
		if (part.links().isEmpty()) {
			list.child(Sections.text(theme, "ink_muted", "civilizations.resources.no_links"));
		}
		part.links().forEach(link -> list.child(link(theme, link, names)));
		FlowLayout root = Sections.column(0);
		root.child(Sections.scroll(theme, height, list));
		return root;
	}

	private static FlowLayout goods(Theme theme, ViewPart.ResourcesPart part) {
		FlowLayout column = Sections.column(ROW_GAP);
		part.goods().forEach((good, amount) -> {
			FlowLayout row = Sections.row(5);
			row.child(Sections.icon(GoodLabels.icon(good), 16));
			row.child(Sections.cell(theme, "ink", GoodLabels.name(good).copy()
				.append(Component.literal(": " + String.format(Locale.ROOT, "%,d", amount))), Sections.ROW_WIDTH));
			column.child(row);
		});
		return column;
	}

	private static FlowLayout outpost(Theme theme, ViewPart.OutpostRow outpost) {
		FlowLayout column = Sections.column(1);
		column.child(Sections.cell(theme, "ink", Component.translatable("civilizations.resources.outpost_line",
			outpost.name(), stage(outpost.stage()), resource(outpost.resource()), outpost.workers(),
			outpost.workerSlots(), outpost.stored(), outpost.capacity()), Sections.ROW_WIDTH));
		return column;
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
		return column;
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
		return Component.translatable("civilizations.resource." + resource.name().toLowerCase(Locale.ROOT));
	}

	private static String token(LinkState state) {
		return switch (state) {
			case WORKING -> "positive";
			case BROKEN -> "negative";
			case NO_ROUTE -> "ink_muted";
		};
	}
}
