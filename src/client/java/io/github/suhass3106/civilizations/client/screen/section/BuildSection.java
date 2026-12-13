package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.BuildRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.DemolishRequest;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetAutoGrowth;
import io.github.suhass3106.civilizations.network.RealmPayloads.UpgradeRequest;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.ButtonComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Sizing;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class BuildSection {
	private static final Set<Integer> ARMED = new HashSet<>();
	private static final int LIST_HEIGHT = 150;

	private BuildSection() {
	}

	public static void disarm() {
		ARMED.clear();
	}

	public static FlowLayout build(RealmView view, Runnable closeScreen, Runnable refresh) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.BuildPart part = view.build();
		FlowLayout list = Sections.column(3);
		list.child(growth(theme, part.growth()));
		list.child(Sections.text(theme, "accent", "civilizations.build.catalogue"));
		part.catalogue().forEach(entry -> list.child(catalogue(theme, entry, closeScreen)));
		list.child(Sections.text(theme, "accent", "civilizations.build.queue"));
		if (part.jobs().isEmpty()) {
			list.child(Sections.text(theme, "ink_muted", "civilizations.build.queue_empty"));
		}
		part.jobs().forEach(job -> list.child(job(theme, job, part.growth())));
		list.child(Sections.text(theme, "accent", "civilizations.build.buildings"));
		part.buildings().forEach(building -> list.child(building(theme, building, refresh)));
		FlowLayout root = Sections.column(0);
		root.horizontalSizing(Sizing.fill());
		root.child(UIContainers.verticalScroll(Sizing.fill(), Sizing.fixed(LIST_HEIGHT), list));
		return root;
	}

	private static FlowLayout growth(Theme theme, ViewPart.GrowthRow growth) {
		FlowLayout row = Sections.row(8);
		String stateKey = growth.on() ? "civilizations.growth.on" : "civilizations.growth.off";
		row.child(Sections.button(Component.translatable(stateKey),
			() -> ClientPlayNetworking.send(new SetAutoGrowth(!growth.on()))));
		Component need = growth.need()
			.map(n -> (Component) Component.translatable("civilizations.need." + n.name().toLowerCase(Locale.ROOT)))
			.orElse(Component.translatable("civilizations.need.nothing"));
		row.child(Sections.text(theme, "ink", "civilizations.growth.needs", need));
		return row;
	}

	private static FlowLayout catalogue(Theme theme, ViewPart.CatalogueEntry entry, Runnable closeScreen) {
		FlowLayout row = Sections.row(6);
		row.child(Sections.text(theme, "ink", Component.translatable("civilizations.build.entry",
			Sections.buildingName(entry.id()), entry.cost())));
		row.child(Sections.text(theme, "ink_muted", Component.literal(effects(entry.effects()))));
		String requirements = requirements(entry.requirements());
		if (!requirements.isEmpty()) {
			row.child(Sections.text(theme, "ink_muted", Component.literal(requirements)));
		}
		ButtonComponent order = Sections.button(Component.translatable("civilizations.build.order"), () -> {
			ClientPlayNetworking.send(new BuildRequest(entry.id()));
			closeScreen.run();
		});
		boolean ready = entry.affordable() && entry.requirements().stream().allMatch(r -> r.have() >= r.min());
		order.active(ready);
		if (!ready) {
			order.tooltip(Component.translatable(entry.affordable() ? "civilizations.invalid.requirements"
				: "civilizations.invalid.cannot_afford"));
		}
		row.child(order);
		return row;
	}

	private static FlowLayout job(Theme theme, ViewPart.JobRow job, ViewPart.GrowthRow growth) {
		FlowLayout row = Sections.row(6);
		row.child(Sections.text(theme, "ink", Component.translatable("civilizations.build.job",
			Sections.buildingName(job.definitionId()), job.level(),
			Component.translatable("civilizations.stage." + job.stage().name().toLowerCase(Locale.ROOT)),
			job.next(), job.total())));
		if (growth.jobId().filter(id -> id == job.id()).isPresent()) {
			row.child(Sections.text(theme, "accent", "civilizations.build.planned"));
		}
		return row;
	}

	private static FlowLayout building(Theme theme, ViewPart.BuildingRow building, Runnable refresh) {
		FlowLayout row = Sections.row(6);
		row.child(Sections.text(theme, "ink", Component.translatable("civilizations.build.building",
			Sections.buildingName(building.definitionId()), building.level())));
		ButtonComponent upgrade = Sections.button(Component.translatable("civilizations.build.upgrade"),
			() -> ClientPlayNetworking.send(new UpgradeRequest(building.id())));
		upgrade.active(building.upgradable());
		row.child(upgrade);
		boolean armed = ARMED.contains(building.id());
		ButtonComponent demolish = Sections.button(Component.translatable(
			armed ? "civilizations.build.demolish_confirm" : "civilizations.build.demolish"), () -> {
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

	private static String requirements(List<ViewPart.RequirementRow> requirements) {
		return requirements.stream()
			.map(r -> Component.translatable("civilizations.build.requirement", Sections.buildingName(r.building()),
				r.have(), r.min()).getString())
			.collect(Collectors.joining(", "));
	}

	private static String effects(Effects effects) {
		return Component.translatable("civilizations.build.effects", effects.beds(), effects.jobSlots(),
			effects.foodPerDay(), effects.buildRadius()).getString();
	}
}
