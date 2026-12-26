package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.onKingdom;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.craft.CraftReserve;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.ui.ReadableIds;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

final class ReserveCommands {
	private static final String CRAFT = "craft";

	private ReserveCommands() {
	}

	static LiteralArgumentBuilder<CommandSourceStack> reserve() {
		return Commands.literal("reserve").then(Commands.argument(CRAFT, IntegerArgumentType.integer(1))
			.suggests((context, builder) -> crafts(context, builder, false))
			.executes(context -> onCraft(context, craft -> put(context, craft))));
	}

	static LiteralArgumentBuilder<CommandSourceStack> wake() {
		return Commands.literal("wake").then(Commands.argument(CRAFT, IntegerArgumentType.integer(1))
			.suggests((context, builder) -> crafts(context, builder, true))
			.executes(context -> onCraft(context, craft -> wake(context, craft))));
	}

	private static CivServer civ(CommandContext<CommandSourceStack> context) {
		return CivServer.get(context.getSource().getServer());
	}

	private static CompletableFuture<Suggestions> crafts(CommandContext<CommandSourceStack> context,
			SuggestionsBuilder builder, boolean inReserve) {
		civ(context).state().military.crafts.stream()
			.filter(craft -> craft.care.inReserve() == inReserve)
			.filter(craft -> Integer.toString(craft.id).startsWith(builder.getRemaining()))
			.forEach(craft -> builder.suggest(craft.id, name(craft)));
		return builder.buildFuture();
	}

	private static Component name(Craft craft) {
		return ReadableIds.unit(craft.typeId);
	}

	private static int onCraft(CommandContext<CommandSourceStack> context, Function<Craft, Integer> action) {
		int id = IntegerArgumentType.getInteger(context, CRAFT);
		return onKingdom(context, kingdom -> {
			Optional<Craft> own = Crew.craft(civ(context).state(), id).filter(craft -> craft.kingdomId == kingdom.id);
			return own.map(action).orElseGet(() -> fail(context, "civilizations.command.no_craft", id));
		});
	}

	private static int put(CommandContext<CommandSourceStack> context, Craft craft) {
		CivServer civ = civ(context);
		Optional<String> refusal = CraftReserve.refusal(civ.state(), craft);
		if (refusal.isPresent()) {
			return fail(context, "civilizations.reserve.refused." + refusal.get());
		}
		CraftReserve.put(civ.state(), craft);
		civ.markDirty();
		return succeed(context, Component.translatable("civilizations.command.craft_in_reserve", name(craft), craft.id));
	}

	private static int wake(CommandContext<CommandSourceStack> context, Craft craft) {
		if (!CraftReserve.wake(craft)) {
			return fail(context, "civilizations.reserve.refused.not_in_reserve");
		}
		civ(context).markDirty();
		return succeed(context, Component.translatable("civilizations.command.craft_wakes", name(craft), craft.id));
	}
}
