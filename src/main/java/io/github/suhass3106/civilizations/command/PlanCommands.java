package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.onKingdom;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.tactic.SuggestedPlan;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;

final class PlanCommands {
	private static final int PERCENT = 100;

	private PlanCommands() {
	}

	static LiteralArgumentBuilder<CommandSourceStack> plans() {
		return Commands.literal("plans").executes(PlanCommands::show);
	}

	private static int show(CommandContext<CommandSourceStack> context) {
		CivWorldState state = CivServer.get(context.getSource().getServer()).state();
		return onKingdom(context, kingdom -> {
			List<Component> lines = state.military.armies.stream()
				.filter(army -> army.kingdomId == kingdom.id && !army.garrison)
				.flatMap(army -> lines(state, kingdom, army)).toList();
			return lines.isEmpty() ? fail(context, "civilizations.command.no_plans")
				: succeed(context, ComponentUtils.formatList(lines, Component.literal("\n"), line -> line));
		});
	}

	private static Stream<Component> lines(CivWorldState state, Kingdom kingdom, Army army) {
		return SuggestedPlan.of(state, CivilizationsMod.MILITARY.catalog(), CivilizationsMod.STRATEGIES.strategies(),
			kingdom.personality, army).stream().map(plan -> Component.translatable("civilizations.command.plan", army.name,
				Component.translatable("civilizations.strategy." + plan.strategyId()),
				Component.translatable("civilizations.plan_reason." + plan.reason().name().toLowerCase(Locale.ROOT)),
				Math.round(plan.chance() * PERCENT)));
	}
}
