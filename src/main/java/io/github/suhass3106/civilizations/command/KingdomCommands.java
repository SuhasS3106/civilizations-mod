package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Simulation;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.debug.DebugActions;
import io.github.suhass3106.civilizations.economy.CivItems;
import io.github.suhass3106.civilizations.sim.kingdom.Kingdoms;
import io.github.suhass3106.civilizations.sim.kingdom.RelationState;
import io.github.suhass3106.civilizations.sim.kingdom.Relations;
import io.github.suhass3106.civilizations.sim.kingdom.Revolt;
import io.github.suhass3106.civilizations.sim.kingdom.Territory;
import io.github.suhass3106.civilizations.sim.reputation.Standing;
import io.github.suhass3106.civilizations.village.CrowningFlow;
import io.github.suhass3106.civilizations.world.CivServer;
import io.github.suhass3106.civilizations.world.Positions;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class KingdomCommands {
	private KingdomCommands() {
	}

	public static LiteralArgumentBuilder<CommandSourceStack> kingdom() {
		return Commands.literal("kingdom")
			.then(Commands.literal("list").executes(KingdomCommands::list))
			.then(Commands.literal("info")
				.then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(KingdomCommands::info)))
			.then(Commands.literal("crown").executes(KingdomCommands::crown))
			.then(Commands.literal("revolt")
				.then(Commands.argument("id", IntegerArgumentType.integer(1)).executes(KingdomCommands::revolt)));
	}

	public static LiteralArgumentBuilder<CommandSourceStack> relation() {
		return Commands.literal("relation")
			.then(Commands.literal("get")
				.then(Commands.argument("from", IntegerArgumentType.integer(1))
					.then(Commands.argument("to", IntegerArgumentType.integer(1))
						.executes(KingdomCommands::getRelation))))
			.then(Commands.literal("set")
				.then(Commands.argument("from", IntegerArgumentType.integer(1))
					.then(Commands.argument("to", IntegerArgumentType.integer(1))
						.then(Commands.argument("value", IntegerArgumentType.integer(-Relations.LIMIT, Relations.LIMIT))
							.executes(KingdomCommands::setRelation)))));
	}

	public static LiteralArgumentBuilder<CommandSourceStack> flag() {
		return Commands.literal("flag")
			.then(Commands.literal("give").executes(KingdomCommands::giveFlag));
	}

	public static LiteralArgumentBuilder<CommandSourceStack> district() {
		return Commands.literal("district")
			.then(Commands.literal("here").executes(KingdomCommands::districtHere));
	}

	public static LiteralArgumentBuilder<CommandSourceStack> reputation() {
		return Commands.literal("reputation")
			.then(Commands.literal("get")
				.then(Commands.argument("kingdom", IntegerArgumentType.integer(1))
					.then(Commands.argument("player", EntityArgument.player())
						.executes(KingdomCommands::getReputation))))
			.then(Commands.literal("set")
				.then(Commands.argument("kingdom", IntegerArgumentType.integer(1))
					.then(Commands.argument("player", EntityArgument.player())
						.then(Commands.argument("value", IntegerArgumentType.integer())
							.executes(KingdomCommands::setReputation)))));
	}

	private static int revolt(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		int id = IntegerArgumentType.getInteger(context, "id");
		Optional<Kingdom> found = Kingdoms.byId(civ.state(), id);
		if (found.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.message.no_such_kingdom"));
			return 0;
		}
		Kingdom kingdom = found.get();
		if (!kingdom.playerRuled()) {
			source.sendFailure(Component.translatable("civilizations.command.not_player_kingdom"));
			return 0;
		}
		Revolt.overthrow(civ.state(), kingdom);
		civ.markDirty();
		source.sendSuccess(() -> Component.translatable("civilizations.command.revolted", kingdom.name), false);
		return 1;
	}

	private static int getRelation(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		Optional<Kingdom> from = Kingdoms.byId(civ.state(), IntegerArgumentType.getInteger(context, "from"));
		Optional<Kingdom> to = Kingdoms.byId(civ.state(), IntegerArgumentType.getInteger(context, "to"));
		if (from.isEmpty() || to.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.message.no_such_kingdom"));
			return 0;
		}
		int value = from.get().relations.getOrDefault(to.get().id, 0);
		RelationState relation = Relations.state(from.get(), to.get());
		source.sendSuccess(() -> Component.translatable("civilizations.command.relation",
			from.get().name, to.get().name, value, relation.name().toLowerCase(Locale.ROOT)), false);
		return value;
	}

	private static int setRelation(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		Optional<Kingdom> from = Kingdoms.byId(civ.state(), IntegerArgumentType.getInteger(context, "from"));
		Optional<Kingdom> to = Kingdoms.byId(civ.state(), IntegerArgumentType.getInteger(context, "to"));
		if (from.isEmpty() || to.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.message.no_such_kingdom"));
			return 0;
		}
		int value = IntegerArgumentType.getInteger(context, "value");
		from.get().relations.put(to.get().id, value);
		to.get().relations.put(from.get().id, value);
		civ.markDirty();
		RelationState relation = Relations.state(from.get(), to.get());
		source.sendSuccess(() -> Component.translatable("civilizations.command.relation",
			from.get().name, to.get().name, value, relation.name().toLowerCase(Locale.ROOT)), false);
		return 1;
	}

	private static int giveFlag(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerPlayer player = source.getPlayerOrException();
		player.getInventory().add(new ItemStack(CivItems.FLAG));
		source.sendSuccess(() -> Component.translatable("civilizations.command.flag_given"), false);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		List<Kingdom> kingdoms = civ.state().kingdoms.stream()
			.sorted(Comparator.comparingInt(k -> k.id))
			.toList();
		if (kingdoms.isEmpty()) {
			source.sendSuccess(() -> Component.translatable("civilizations.command.kingdom_list_empty"), false);
			return 1;
		}
		List<String> lines = new ArrayList<>(kingdoms.size());
		for (Kingdom k : kingdoms) {
			String owner = k.playerRuled() ? "player" : "NPC";
			lines.add("#" + k.id + " " + k.name + " (" + owner + ", " + k.villageIds.size() + " settlements)");
		}
		source.sendSuccess(() -> Component.literal(String.join("\n", lines)), false);
		return 1;
	}

	private static int info(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		int id = IntegerArgumentType.getInteger(context, "id");
		Optional<Kingdom> found = Kingdoms.byId(civ.state(), id);
		if (found.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.message.no_such_kingdom"));
			return 0;
		}
		Kingdom k = found.get();
		String colourHex = String.format(Locale.ROOT, "#%06X", k.colour & 0xFFFFFF);
		String owner = k.playerRuled() ? k.rulers.size() + " ruler(s)" : "NPC #" + k.npcKingId;
		source.sendSuccess(() -> Component.translatable("civilizations.command.kingdom_info",
			k.id, k.name, owner, colourHex, k.capitalId, k.villageIds.size(), k.era), false);
		return 1;
	}

	private static int crown(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		ServerPlayer player = source.getPlayerOrException();
		CivServer civ = CivServer.get(source.getServer());
		Optional<Village> nearest = Villages.nearest(civ.state(), Positions.toPos(player.blockPosition()));
		if (nearest.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.command.no_village_nearby"));
			return 0;
		}
		Village village = nearest.get();
		var result = CrowningFlow.crown(player, village, true);
		if (result.left().isPresent()) {
			source.sendFailure(Component.literal(result.left().get()));
			return 0;
		}
		source.sendSuccess(() -> Component.translatable("civilizations.command.crowned",
			village.name, village.citizens.size(), village.buildings.size()), false);
		return 1;
	}

	private static int districtHere(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		ServerLevel overworld = source.getServer().overworld();
		CivServer civ = CivServer.get(source.getServer());
		BlockPos pos = BlockPos.containing(source.getPosition());
		int cx = pos.getX() >> 4;
		int cz = pos.getZ() >> 4;
		Optional<Territory> territory = civ.territory().territory(civ, overworld);
		if (territory.isEmpty()) {
			source.sendSuccess(() -> Component.translatable("civilizations.command.district_wilderness", cx, cz), false);
			return 1;
		}
		Optional<Territory.District> district = territory.get().at(cx, cz);
		if (district.isEmpty()) {
			source.sendSuccess(() -> Component.translatable("civilizations.command.district_wilderness", cx, cz), false);
			return 1;
		}
		Territory.District d = district.get();
		String kind = d.resource() == null ? "settlement" : d.resource().name().toLowerCase(Locale.ROOT);
		String owner = territory.get().holder(d.key())
			.map(h -> h.kingdomId() != null ? h.name() + " (#" + h.kingdomId() + ")" : h.name() + " (NPC)")
			.orElse("unclaimed");
		source.sendSuccess(() -> Component.translatable("civilizations.command.district_here",
			d.key(), kind, owner), false);
		return 1;
	}

	private static int getReputation(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		int kingdomId = IntegerArgumentType.getInteger(context, "kingdom");
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		Optional<Kingdom> found = Kingdoms.byId(civ.state(), kingdomId);
		if (found.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.message.no_such_kingdom"));
			return 0;
		}
		Kingdom kingdom = found.get();
		int rep = kingdom.reputation.getOrDefault(new PlayerRef(player.getUUID()), 0);
		Standing standing = Standing.of(rep, civ.kingdomSettings());
		source.sendSuccess(() -> Component.translatable("civilizations.command.reputation_player",
			kingdom.name, player.getName().getString(), rep, standing.name().toLowerCase(Locale.ROOT)), false);
		return rep;
	}

	private static int setReputation(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		int kingdomId = IntegerArgumentType.getInteger(context, "kingdom");
		ServerPlayer player = EntityArgument.getPlayer(context, "player");
		int value = IntegerArgumentType.getInteger(context, "value");
		Optional<Kingdom> found = Kingdoms.byId(civ.state(), kingdomId);
		if (found.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.message.no_such_kingdom"));
			return 0;
		}
		Kingdom kingdom = found.get();
		long day = civ.state().lastTick / Simulation.DAY_TICKS;
		DebugActions.setReputation(kingdom, new PlayerRef(player.getUUID()), value, day);
		civ.markDirty();
		Standing standing = Standing.of(value, civ.kingdomSettings());
		source.sendSuccess(() -> Component.translatable("civilizations.command.reputation_player",
			kingdom.name, player.getName().getString(), value, standing.name().toLowerCase(Locale.ROOT)), false);
		return 1;
	}
}
