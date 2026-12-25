package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.onKingdom;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Appointment;
import io.github.suhass3106.civilizations.sim.military.Role;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

final class RoleCommands {
	private static final String PLAYER = "player";
	private static final String ARMY = "army";

	private RoleCommands() {
	}

	static LiteralArgumentBuilder<CommandSourceStack> role() {
		return Commands.literal("role")
			.then(Commands.literal("general").then(player()
				.executes(context -> give(context, Role.GENERAL, Optional.empty()))))
			.then(Commands.literal("captain").then(player()
				.then(Commands.argument(ARMY, IntegerArgumentType.integer(1)).executes(context ->
					give(context, Role.CAPTAIN, Optional.of(IntegerArgumentType.getInteger(context, ARMY)))))))
			.then(Commands.literal("member").then(player()
				.executes(context -> give(context, Role.MEMBER, Optional.empty()))))
			.then(Commands.literal("none").then(player()
				.executes(context -> give(context, Role.NONE, Optional.empty()))));
	}

	private static RequiredArgumentBuilder<CommandSourceStack, EntitySelector> player() {
		return Commands.argument(PLAYER, EntityArgument.player());
	}

	private static int give(CommandContext<CommandSourceStack> context, Role role, Optional<Integer> armyId)
			throws CommandSyntaxException {
		CivServer civ = CivServer.get(context.getSource().getServer());
		PlayerRef giver = new PlayerRef(context.getSource().getPlayerOrException().getUUID());
		ServerPlayer target = EntityArgument.getPlayer(context, PLAYER);
		PlayerRef player = new PlayerRef(target.getUUID());
		return onKingdom(context, kingdom -> {
			Optional<String> refusal = Roles.refusal(civ.state(), kingdom.id, giver, player, armyId);
			if (refusal.isPresent()) {
				return fail(context, "civilizations.role.refused." + refusal.get());
			}
			if (role == Role.NONE) {
				Roles.dismiss(civ.state(), player);
			} else {
				Roles.appoint(civ.state(), new Appointment(kingdom.id, player, role, armyId));
			}
			civ.markDirty();
			return succeed(context, Component.translatable("civilizations.role.given." + role.name().toLowerCase(Locale.ROOT),
				target.getName(), kingdom.name, armyId.orElse(0)));
		});
	}
}
