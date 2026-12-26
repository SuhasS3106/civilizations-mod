package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.config.WeaponTuning;
import io.github.suhass3106.civilizations.sim.military.type.WeaponChange;
import io.github.suhass3106.civilizations.sim.military.type.WeaponType;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

public final class WeaponCommands {
	private WeaponCommands() {
	}

	public static LiteralArgumentBuilder<CommandSourceStack> weapon() {
		return Commands.literal("weapon")
			.requires(source -> source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))
			.then(Commands.argument("id", StringArgumentType.string())
				.executes(WeaponCommands::show)
				.then(Commands.literal("reset").executes(WeaponCommands::reset))
				.then(Commands.argument("field", StringArgumentType.word())
					.then(Commands.argument("value", DoubleArgumentType.doubleArg())
						.executes(WeaponCommands::set))));
	}

	private static String normalize(String raw) {
		return raw.contains(":") ? raw : "civilizations:" + raw;
	}

	private static int show(CommandContext<CommandSourceStack> context) {
		String id = normalize(StringArgumentType.getString(context, "id"));
		Optional<WeaponType> weapon = CivilizationsMod.MILITARY.catalog().weapon(id);
		if (weapon.isEmpty()) {
			context.getSource().sendFailure(Component.translatable("civilizations.command.unknown_weapon", id));
			return 0;
		}
		WeaponType w = weapon.get();
		StringBuilder info = new StringBuilder(w.id())
			.append(" damage=").append(w.damage())
			.append(" interval=").append(w.interval())
			.append(" reach=").append(w.reach());
		w.gun().ifPresent(g -> info
			.append(" shots=").append(g.shots())
			.append(" reload_ticks=").append(g.reloadTicks())
			.append(" good_range=").append(g.goodRange())
			.append(" spread_aimed=").append(g.spreadAimed()));
		context.getSource().sendSuccess(() -> Component.literal(info.toString()), false);
		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> context) {
		String id = normalize(StringArgumentType.getString(context, "id"));
		String field = StringArgumentType.getString(context, "field");
		double value = DoubleArgumentType.getDouble(context, "value");
		if (CivilizationsMod.MILITARY.catalog().weapon(id).isEmpty()) {
			context.getSource().sendFailure(Component.translatable("civilizations.command.unknown_weapon", id));
			return 0;
		}
		if (!WeaponTuning.FIELDS.contains(field)) {
			context.getSource().sendFailure(Component.translatable("civilizations.command.unknown_weapon_field", field));
			return 0;
		}
		Map<String, WeaponChange> map = new LinkedHashMap<>(CivilizationsMod.MILITARY.tuning());
		WeaponChange current = map.getOrDefault(id, WeaponChange.NONE);
		Optional<WeaponChange> updated = current.withField(field, value);
		if (updated.isEmpty()) {
			context.getSource().sendFailure(
				Component.translatable("civilizations.command.invalid_weapon_value", field, value));
			return 0;
		}
		map.put(id, updated.get());
		try {
			CivilizationsMod.MILITARY.updateTuning(map);
		} catch (IOException e) {
			context.getSource().sendFailure(
				Component.translatable("civilizations.command.weapon_write_failed", e.getMessage()));
			return 0;
		}
		context.getSource().sendSuccess(
			() -> Component.translatable("civilizations.command.weapon_set", id, field, value), false);
		return 1;
	}

	private static int reset(CommandContext<CommandSourceStack> context) {
		String id = normalize(StringArgumentType.getString(context, "id"));
		if (CivilizationsMod.MILITARY.catalog().weapon(id).isEmpty()) {
			context.getSource().sendFailure(Component.translatable("civilizations.command.unknown_weapon", id));
			return 0;
		}
		Map<String, WeaponChange> map = new LinkedHashMap<>(CivilizationsMod.MILITARY.tuning());
		map.remove(id);
		try {
			CivilizationsMod.MILITARY.updateTuning(map);
		} catch (IOException e) {
			context.getSource().sendFailure(
				Component.translatable("civilizations.command.weapon_write_failed", e.getMessage()));
			return 0;
		}
		context.getSource().sendSuccess(() -> Component.translatable("civilizations.command.weapon_reset", id), false);
		return 1;
	}
}
