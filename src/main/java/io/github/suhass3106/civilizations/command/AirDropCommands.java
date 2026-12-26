package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.onKingdom;
import static io.github.suhass3106.civilizations.command.ArmyCommands.position;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.DryGround;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.Right;
import io.github.suhass3106.civilizations.sim.military.Armies;
import io.github.suhass3106.civilizations.sim.military.Army;
import io.github.suhass3106.civilizations.sim.military.air.AirDrop;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

final class AirDropCommands {
	private static final String ARMY = "army";

	private AirDropCommands() {
	}

	static void addTo(LiteralArgumentBuilder<CommandSourceStack> army) {
		army.then(Commands.literal("drop").then(Commands.argument(ARMY, IntegerArgumentType.integer(1))
				.executes(AirDropCommands::drop)))
			.then(Commands.literal("feed").then(Commands.argument(ARMY, IntegerArgumentType.integer(1))
				.executes(AirDropCommands::feed)))
			.then(Commands.literal("pick_up").then(Commands.argument(ARMY, IntegerArgumentType.integer(1))
				.executes(AirDropCommands::pickUp)));
	}

	private static int pickUp(CommandContext<CommandSourceStack> context) {
		ServerLevel level = context.getSource().getServer().overworld();
		return order(context, "army_is_picked_up", (state, army) -> AirDrop.pickUp(state,
			CivilizationsMod.MILITARY.catalog(), army, new DryGround(level), level.getGameTime()));
	}

	private static int drop(CommandContext<CommandSourceStack> context) {
		ServerLevel level = context.getSource().getServer().overworld();
		return order(context, "army_jumps", (state, army) -> AirDrop.order(state, CivilizationsMod.MILITARY.catalog(),
			army, position(context.getSource()), new DryGround(level), level.getGameTime()));
	}

	private static int feed(CommandContext<CommandSourceStack> context) {
		long tick = context.getSource().getServer().overworld().getGameTime();
		CivServer civ = CivServer.get(context.getSource().getServer());
		int id = IntegerArgumentType.getInteger(context, ARMY);
		return onKingdom(context, kingdom -> {
			if (!ArmyCommands.hasRight(context.getSource(), civ.state(), kingdom.id, Right.SUPPLIES)) {
				return ArmyCommands.noRight(context, Right.SUPPLIES);
			}
			Optional<Army> army = Armies.byId(civ.state(), id).filter(own -> own.kingdomId == kingdom.id);
			if (army.isEmpty()) {
				return fail(context, "civilizations.command.no_army", id);
			}
			Optional<String> refusal = AirDrop.feed(civ.state(), CivilizationsMod.MILITARY.catalog(), army.get(), tick);
			civ.markDirty();
			return refusal.isPresent() ? fail(context, "civilizations.command." + refusal.get())
				: succeed(context, Component.translatable("civilizations.command.army_is_fed", army.get().name));
		});
	}

	private static int order(CommandContext<CommandSourceStack> context, String key,
			BiFunction<CivWorldState, Army, Optional<String>> order) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		int id = IntegerArgumentType.getInteger(context, ARMY);
		return onKingdom(context, kingdom -> {
			Optional<Army> army = Armies.byId(civ.state(), id).filter(own -> own.kingdomId == kingdom.id);
			if (army.isEmpty()) {
				return fail(context, "civilizations.command.no_army", id);
			}
			Optional<String> refusal = order.apply(civ.state(), army.get());
			civ.markDirty();
			return refusal.isPresent() ? fail(context, "civilizations.command." + refusal.get())
				: succeed(context, Component.translatable("civilizations.command." + key, army.get().name));
		});
	}
}
