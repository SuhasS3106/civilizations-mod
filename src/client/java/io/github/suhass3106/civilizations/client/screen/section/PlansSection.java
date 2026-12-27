package io.github.suhass3106.civilizations.client.screen.section;

import io.github.suhass3106.civilizations.client.screen.Sections;
import io.github.suhass3106.civilizations.client.theme.Theme;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords.SavedReport;
import io.github.suhass3106.civilizations.ui.view.RealmView;
import io.github.suhass3106.civilizations.ui.view.ViewPart;
import io.wispforest.owo.ui.container.FlowLayout;
import io.wispforest.owo.ui.container.UIContainers;
import io.wispforest.owo.ui.core.Insets;
import io.wispforest.owo.ui.core.Sizing;
import io.wispforest.owo.ui.core.Surface;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;

public final class PlansSection {
	private static final int STRONG_CHANCE = 65;
	private static final int EVEN_CHANCE = 45;
	private static final int CHANCE_WIDTH = 96;

	private PlansSection() {
	}

	public static FlowLayout build(RealmView view, int height) {
		Theme theme = Theme.forEra(view.header().era());
		FlowLayout root = Sections.column(4);
		root.horizontalSizing(Sizing.fixed(Sections.WIDTH));
		root.child(Sections.text(theme, "head", "civilizations.plans.heading"));
		List<ViewPart.ArmyPlansRow> armies = view.plans().armies();
		FlowLayout list = Sections.column(6);
		int cardWidth = Sections.ROW_WIDTH;
		if (armies.isEmpty()) {
			list.child(emptyCard(theme, "civilizations.plans.empty", cardWidth));
		}
		for (ViewPart.ArmyPlansRow army : armies) {
			list.child(armyCard(theme, army, cardWidth));
		}
		list.child(Sections.text(theme, "head", "civilizations.battle_reports.heading"));
		List<ViewPart.ReportRow> reports = view.plans().reports();
		list.child(reports.isEmpty() ? emptyCard(theme, "civilizations.battle_reports.empty", cardWidth)
			: reportCard(theme, reports, cardWidth));
		root.child(Sections.scroll(theme, Sections.WIDTH, Math.max(40, height - 14), list));
		return root;
	}

	private static FlowLayout emptyCard(Theme theme, String key, int width) {
		FlowLayout card = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.content());
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.of(8));
		card.child(Sections.text(theme, "ink_muted", key));
		return card;
	}

	private static FlowLayout reportCard(Theme theme, List<ViewPart.ReportRow> reports, int width) {
		FlowLayout card = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.content());
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.of(5));
		card.gap(3);
		int inner = width - 12;
		for (ViewPart.ReportRow report : reports) {
			card.child(Sections.cell(theme, resultToken(report.winnerSide()), Component.translatable(
				"civilizations.battle_reports." + resultWord(report.winnerSide()), report.day(), report.enemy()), inner));
			card.child(Sections.cell(theme, "ink_muted", Component.translatable("civilizations.battle_reports.losses",
				report.ownLosses(), report.enemyLosses()), inner));
		}
		return card;
	}

	private static String resultWord(int winnerSide) {
		return switch (winnerSide) {
			case SavedReport.OWN -> "won";
			case SavedReport.ENEMY -> "lost";
			default -> "no_winner";
		};
	}

	private static String resultToken(int winnerSide) {
		return switch (winnerSide) {
			case SavedReport.OWN -> "positive";
			case SavedReport.ENEMY -> "negative";
			default -> "ink";
		};
	}

	private static FlowLayout armyCard(Theme theme, ViewPart.ArmyPlansRow army, int width) {
		FlowLayout card = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.content());
		card.surface(Sections.boxed(theme, "card", "edge"));
		card.padding(Insets.of(5));
		card.gap(3);
		int inner = width - 12;
		card.child(Sections.cell(theme, "head", Component.literal(army.armyName()), inner));
		List<ViewPart.PlanRow> plans = army.plans();
		for (int i = 0; i < plans.size(); i++) {
			card.child(planRow(theme, plans.get(i), inner, i));
		}
		return card;
	}

	private static FlowLayout planRow(Theme theme, ViewPart.PlanRow plan, int width, int index) {
		FlowLayout box = UIContainers.verticalFlow(Sizing.fixed(width), Sizing.content());
		box.padding(Insets.of(3, 3, 4, 4));
		box.gap(1);
		if (index % 2 == 0) {
			box.surface(Surface.flat(theme.colour("stripe")));
		}
		FlowLayout top = Sections.fixedRow(width - 8, 10, 4);
		int nameWidth = Math.max(60, width - 8 - CHANCE_WIDTH - 4);
		top.child(Sections.cell(theme, "ink",
			Component.translatable("civilizations.strategy." + plan.strategyId()), nameWidth));
		top.child(Sections.cellRight(theme, chanceToken(plan.chancePercent()),
			Component.translatable("civilizations.plans.chance", plan.chancePercent()), CHANCE_WIDTH));
		box.child(top);
		box.child(Sections.cell(theme, "ink_muted",
			Component.translatable("civilizations.plan_reason." + plan.reason().name().toLowerCase(Locale.ROOT)),
			width - 8));
		return box;
	}

	private static String chanceToken(int chancePercent) {
		if (chancePercent >= STRONG_CHANCE) {
			return "positive";
		}
		if (chancePercent >= EVEN_CHANCE) {
			return "accent";
		}
		return "negative";
	}
}
