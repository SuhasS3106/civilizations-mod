package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.onKingdom;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.air.Mission;
import io.github.suhass3106.civilizations.sim.military.air.Missions;
import io.github.suhass3106.civilizations.sim.military.craft.Crew;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

final class FlightCommands {
	private static final String CRAFT = "craft";
	private static final String TOWN = "town";

	private FlightCommands() {
	}

	static LiteralArgumentBuilder<CommandSourceStack> fly() {
		RequiredArgumentBuilder<CommandSourceStack, Integer> craft = Commands.argument(CRAFT, IntegerArgumentType.integer(1));
		for (Mission.Kind kind : Mission.Kind.values()) {
			if (!kind.isForATown()) {
				continue;
			}
			craft.then(Commands.literal(word(kind)).then(Commands.argument(TOWN, IntegerArgumentType.integer(1))
				.executes(context -> onKingdom(context, kingdom -> give(context, kingdom, kind)))));
		}
		return Commands.literal("fly").then(craft);
	}

	private static int give(CommandContext<CommandSourceStack> context, Kingdom kingdom, Mission.Kind kind) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		CivWorldState state = civ.state();
		int craftId = IntegerArgumentType.getInteger(context, CRAFT);
		int townId = IntegerArgumentType.getInteger(context, TOWN);
		Optional<Craft> craft = Crew.craft(state, craftId).filter(own -> own.kingdomId == kingdom.id);
		Optional<Village> town = Villages.byId(state, townId);
		if (craft.isEmpty()) {
			return fail(context, "civilizations.command.no_craft", craftId);
		}
		if (town.isEmpty()) {
			return fail(context, "civilizations.command.no_town", townId);
		}
		Missions.Result result = Missions.give(state, CivilizationsMod.MILITARY.catalog(), craft.get(), kind, town.get(),
			context.getSource().getServer().overworld().getGameTime());
		civ.markDirty();
		return result == Missions.Result.GIVEN
			? succeed(context, Component.translatable("civilizations.flight.given." + word(kind), town.get().name))
			: fail(context, "civilizations.flight.refused." + result.name().toLowerCase(Locale.ROOT));
	}

	private static String word(Mission.Kind kind) {
		return kind.name().toLowerCase(Locale.ROOT);
	}
}
