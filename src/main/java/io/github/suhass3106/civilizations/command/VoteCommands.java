package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Ballot;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Vote;
import io.github.suhass3106.civilizations.sim.kingdom.vote.Votes;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.server.level.ServerPlayer;

public final class VoteCommands {
	private VoteCommands() {
	}

	public static LiteralArgumentBuilder<CommandSourceStack> vote() {
		return Commands.literal("vote")
			.then(Commands.literal("list").executes(VoteCommands::list))
			.then(Commands.literal("yes")
				.then(Commands.argument("id", IntegerArgumentType.integer(1))
					.executes(context -> cast(context, Ballot.YES))))
			.then(Commands.literal("no")
				.then(Commands.argument("id", IntegerArgumentType.integer(1))
					.executes(context -> cast(context, Ballot.NO))));
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		ServerPlayer player = context.getSource().getPlayer();
		if (player == null) {
			return fail(context, "civilizations.command.player_only");
		}
		CivWorldState state = CivServer.get(context.getSource().getServer()).state();
		Optional<Kingdom> kingdom = Roles.kingdomOf(state, new PlayerRef(player.getUUID()));
		if (kingdom.isEmpty()) {
			return fail(context, "civilizations.command.no_kingdom");
		}
		List<Vote> votes = state.military.records.votes.stream()
			.filter(v -> v.kingdomId() == kingdom.get().id)
			.toList();
		if (votes.isEmpty()) {
			return succeed(context, Component.translatable("civilizations.command.vote.none"));
		}
		return succeed(context, ComponentUtils.formatList(votes, Component.literal("\n"),
			v -> describe(v, state.lastTick)));
	}

	private static Component describe(Vote vote, long tick) {
		long yes = vote.ballots().values().stream().filter(b -> b == Ballot.YES).count();
		long no = vote.ballots().values().stream().filter(b -> b == Ballot.NO).count();
		long left = Math.max(0L, vote.endsAt() - tick);
		return Component.translatable("civilizations.command.vote.row", vote.id(),
			vote.subject().name().toLowerCase(Locale.ROOT), yes, no, left);
	}

	private static int cast(CommandContext<CommandSourceStack> context, Ballot ballot) {
		ServerPlayer player = context.getSource().getPlayer();
		if (player == null) {
			return fail(context, "civilizations.command.player_only");
		}
		CivServer civ = CivServer.get(context.getSource().getServer());
		int id = IntegerArgumentType.getInteger(context, "id");
		if (!Votes.cast(civ.state(), id, new PlayerRef(player.getUUID()), ballot)) {
			return fail(context, "civilizations.command.vote.refused");
		}
		civ.markDirty();
		return succeed(context, Component.translatable("civilizations.command.vote.cast", id,
			ballot.name().toLowerCase(Locale.ROOT)));
	}
}
