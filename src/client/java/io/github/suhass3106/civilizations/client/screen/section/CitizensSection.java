package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobOverride;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobTarget;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Mood;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Sizing;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class CitizensSection {
	private static final List<Job> TARGET_JOBS = List.of(Job.BUILDER, Job.FARMER);
	private static final int NAME_WIDTH = 90;

	private CitizensSection() {
	}

	public static FlowLayout build(RealmView view) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.CitizensPart part = view.citizens();
		FlowLayout root = Sections.column(4);
		root.horizontalSizing(Sizing.fill());
		FlowLayout targets = Sections.row(10);
		for (Job job : TARGET_JOBS) {
			targets.child(target(theme, part, job));
		}
		int traders = part.targets().getOrDefault(Job.TRADER, 0);
		targets.child(Sections.text(theme, "ink_muted", "civilizations.citizens.trader_target", traders));
		root.child(targets);
		FlowLayout list = Sections.column(2);
		for (ViewPart.CitizenRow row : part.rows()) {
			list.child(row(theme, row));
		}
		root.child(UIContainers.verticalScroll(Sizing.fill(), Sizing.fixed(140), list));
		return root;
	}

	private static FlowLayout target(Theme theme, ViewPart.CitizensPart part, Job job) {
		int count = part.targets().getOrDefault(job, 0);
		FlowLayout box = Sections.row(3);
		box.child(Sections.text(theme, "ink", "civilizations.citizens.target",
			Component.translatable("civilizations.job." + name(job)), count));
		box.child(Sections.button(Component.literal("-"),
			() -> ClientPlayNetworking.send(new SetJobTarget(job, Math.max(0, count - 1)))));
		box.child(Sections.button(Component.literal("+"),
			() -> ClientPlayNetworking.send(new SetJobTarget(job, count + 1))));
		return box;
	}

	private static FlowLayout row(Theme theme, ViewPart.CitizenRow row) {
		FlowLayout line = Sections.row(6);
		var name = Sections.text(theme, "ink", Component.literal(row.name()));
		name.horizontalSizing(Sizing.fixed(NAME_WIDTH));
		line.child(name);
		line.child(Sections.text(theme, "ink", "civilizations.job." + name(row.job())));
		line.child(Sections.text(theme, moodToken(row.mood()), "civilizations.mood." + name(row.mood())));
		if (!row.child()) {
			Component label = row.override().map(j -> (Component) Component.translatable("civilizations.job." + name(j)))
				.orElse(Component.translatable("civilizations.citizens.auto"));
			line.child(Sections.button(label, () -> ClientPlayNetworking.send(
				new SetJobOverride(row.id(), next(row.override(), row.canTrade())))));
		}
		return line;
	}

	static Optional<Job> next(Optional<Job> current, boolean canTrade) {
		Job[] jobs = Job.values();
		int index = current.map(j -> j.ordinal() + 1).orElse(0);
		if (index < jobs.length && jobs[index] == Job.TRADER && !canTrade) {
			index++;
		}
		return index < jobs.length ? Optional.of(jobs[index]) : Optional.empty();
	}

	private static String moodToken(Mood mood) {
		return switch (mood) {
			case HAPPY -> "positive";
			case CONTENT -> "ink";
			case UNHAPPY, ANGRY -> "negative";
		};
	}

	private static String name(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}
}
