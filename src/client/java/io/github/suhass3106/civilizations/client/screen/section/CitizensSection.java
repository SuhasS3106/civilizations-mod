package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobOverride;
import io.github.suhass3106.civilizations.network.RealmPayloads.SetJobTarget;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Mood;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.component.LabelComponent;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.core.Insets;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.chat.Component;

public final class CitizensSection {
	private static final int BOX_WIDTH = (Sections.WIDTH - 8) / 2;
	private static final int FACE_SPACE = 8;
	private static final int NAME_WIDTH = 94;
	private static final int JOB_WIDTH = 74;
	private static final int MOOD_WIDTH = 94;
	private static final int BUTTON_WIDTH = 60;
	private static final int ABOVE_LIST = 111;

	private CitizensSection() {
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		ViewPart.CitizensPart part = view.citizens();
		FlowLayout root = Sections.column(3);
		FlowLayout topTargets = Sections.row(8);
		topTargets.child(target(theme, part, Job.BUILDER));
		topTargets.child(target(theme, part, Job.FARMER));
		root.child(topTargets);
		FlowLayout middleTargets = Sections.row(8);
		middleTargets.child(target(theme, part, Job.GUARD));
		middleTargets.child(target(theme, part, Job.STAFF));
		root.child(middleTargets);
		FlowLayout bottomTargets = Sections.row(8);
		bottomTargets.child(target(theme, part, Job.GUNSMITH));
		bottomTargets.child(traders(theme, part));
		root.child(bottomTargets);
		root.child(idle(theme, part));
		root.child(headings(theme));
		root.child(Sections.rule(theme, Sections.WIDTH));
		FlowLayout list = Sections.column(0);
		List<ViewPart.CitizenRow> rows = part.rows();
		for (int i = 0; i < rows.size(); i++) {
			list.child(row(theme, rows.get(i), i));
		}
		root.child(Sections.scroll(theme, height - ABOVE_LIST, list));
		return root;
	}

	private static FlowLayout target(Theme theme, ViewPart.CitizensPart part, Job job) {
		int count = part.targets().getOrDefault(job, 0);
		long working = working(part, job);
		FlowLayout box = Sections.fixedRow(BOX_WIDTH, 24, 5);
		box.surface(Sections.boxed(theme, "card", "edge"));
		box.padding(Insets.left(5));
		box.child(Sections.cell(theme, "ink", jobName(job), 52));
		box.child(Sections.button(Component.literal("-"), 16, 16,
			() -> ClientPlayNetworking.send(new SetJobTarget(job, Math.max(0, count - 1)))));
		LabelComponent amount = Sections.cellRight(theme, working < count ? "negative" : "ink",
			Component.translatable("civilizations.citizens.working_of", working, count), 42);
		FlowLayout amountBox = Sections.row(0);
		amountBox.child(amount);
		amountBox.tooltip(Component.translatable("civilizations.citizens.working_tooltip", working, count));
		box.child(amountBox);
		box.child(Sections.button(Component.literal("+"), 16, 16,
			() -> ClientPlayNetworking.send(new SetJobTarget(job, count + 1))));
		return box;
	}

	private static FlowLayout traders(Theme theme, ViewPart.CitizensPart part) {
		FlowLayout box = Sections.fixedRow(BOX_WIDTH, 24, 0);
		box.surface(Sections.boxed(theme, "card", "edge"));
		box.padding(Insets.left(5));
		box.child(Sections.cell(theme, "ink", jobName(Job.TRADER), 52));
		box.child(Sections.cellRight(theme, "ink_muted",
			Component.translatable("civilizations.citizens.fixed", working(part, Job.TRADER)), BOX_WIDTH - 64));
		return box;
	}

	static long working(ViewPart.CitizensPart part, Job job) {
		return part.rows().stream().filter(row -> row.job() == job).count();
	}

	private static FlowLayout idle(Theme theme, ViewPart.CitizensPart part) {
		long adults = part.rows().stream().filter(row -> !row.child()).count();
		long idle = part.rows().stream().filter(row -> !row.child() && row.job() == Job.IDLE).count();
		return Sections.fixedRow(Sections.WIDTH, 10, 0).child(Sections.text(theme, "ink_muted",
			"civilizations.citizens.summary", adults, idle));
	}

	private static FlowLayout headings(Theme theme) {
		FlowLayout line = Sections.fixedRow(Sections.ROW_WIDTH, 12, 0);
		line.padding(Insets.left(3 + FACE_SPACE + 6));
		line.child(heading(theme, "name", NAME_WIDTH));
		line.child(heading(theme, "job", JOB_WIDTH));
		line.child(heading(theme, "mood", MOOD_WIDTH));
		line.child(heading(theme, "assigned", BUTTON_WIDTH));
		return line;
	}

	private static LabelComponent heading(Theme theme, String key, int width) {
		return Sections.cell(theme, "head", Component.translatable("civilizations.citizens." + key), width);
	}

	private static FlowLayout row(Theme theme, ViewPart.CitizenRow row, int index) {
		FlowLayout line = Sections.stripedRow(theme, index, 22, 0);
		FlowLayout face = Sections.face();
		face.margins(Insets.right(6));
		line.child(face);
		line.child(Sections.cell(theme, "ink", Component.literal(row.name()), NAME_WIDTH));
		line.child(Sections.cell(theme, "ink", jobName(row.job()), JOB_WIDTH));
		FlowLayout marker = Sections.block(theme, moodToken(row.mood()), 5, 5);
		marker.margins(Insets.right(4));
		line.child(marker);
		line.child(Sections.cell(theme, moodToken(row.mood()), moodName(row.mood()), MOOD_WIDTH - 9));
		if (!row.child()) {
			Component label = row.override().map(CitizensSection::jobName)
				.orElse(Component.translatable("civilizations.citizens.auto"));
			line.child(Sections.button(label, BUTTON_WIDTH, 18, () -> ClientPlayNetworking.send(
				new SetJobOverride(row.id(), next(row.override(), row.canTrade())))));
		}
		return line;
	}

	static Optional<Job> next(Optional<Job> current, boolean canTrade) {
		Job[] jobs = Job.values();
		int index = current.map(j -> j.ordinal() + 1).orElse(0);
		while (index < jobs.length && (jobs[index] == Job.TRADER && !canTrade || !jobs[index].canBeChosen())) {
			index++;
		}
		return index < jobs.length ? Optional.of(jobs[index]) : Optional.empty();
	}

	private static String moodToken(Mood mood) {
		return switch (mood) {
			case HAPPY -> "positive";
			case CONTENT -> "ink_muted";
			case UNHAPPY, ANGRY -> "negative";
		};
	}

	private static Component jobName(Job job) {
		return Component.translatable("civilizations.job." + name(job));
	}

	private static Component moodName(Mood mood) {
		return Component.translatable("civilizations.mood." + name(mood));
	}

	private static String name(Enum<?> value) {
		return value.name().toLowerCase(Locale.ROOT);
	}
}
