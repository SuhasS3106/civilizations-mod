package io.github.suhass3106.civilizations.command;

import static io.github.suhass3106.civilizations.command.ArmyCommands.fail;
import static io.github.suhass3106.civilizations.command.ArmyCommands.onKingdom;
import static io.github.suhass3106.civilizations.command.ArmyCommands.succeed;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.military.siege.Minefields;
import io.github.suhass3106.civilizations.sim.military.type.MilitaryCatalog;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;

final class MineCommands {
	private static final String WEAPON = "weapon";
	private static final String MINES = "mines";
	private static final int MOST_MINES = 64;

	private MineCommands() {
	}

	static LiteralArgumentBuilder<CommandSourceStack> mine() {
		return Commands.literal("mine").then(Commands.argument(WEAPON, IdentifierArgument.id())
			.then(Commands.argument(MINES, IntegerArgumentType.integer(1, MOST_MINES))
				.executes(context -> onKingdom(context, kingdom -> lay(context, kingdom)))));
	}

	private static int lay(CommandContext<CommandSourceStack> context, Kingdom kingdom) {
		CivServer civ = CivServer.get(context.getSource().getServer());
		MilitaryCatalog catalog = CivilizationsMod.MILITARY.catalog();
		String weapon = IdentifierArgument.getId(context, WEAPON).toString();
		int mines = IntegerArgumentType.getInteger(context, MINES);
		boolean isAMine = catalog.weapon(weapon).filter(type -> type.heavy()).isPresent()
			&& catalog.units().stream().noneMatch(unit -> unit.weapons().contains(weapon));
		if (!isAMine) {
			return fail(context, "civilizations.mine.refused.not_a_mine", weapon);
		}
		Vec3 place = context.getSource().getPosition();
		Minefields.Result result = Minefields.lay(civ.state(), catalog, CivilizationsMod.TOPICS.tree(), kingdom, weapon,
			new Vec3d(place.x, place.y, place.z), mines);
		civ.markDirty();
		return result == Minefields.Result.LAID
			? succeed(context, Component.translatable("civilizations.mine.laid", mines))
			: fail(context, "civilizations.mine.refused." + result.name().toLowerCase(Locale.ROOT));
	}
}
