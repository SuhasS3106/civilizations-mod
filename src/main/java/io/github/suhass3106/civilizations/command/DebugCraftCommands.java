package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.LevelGround;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.ui.ReadableIds;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.Optional;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class DebugCraftCommands {
	private static final double SPACE = 3;

	private DebugCraftCommands() {
	}

	static int give(CommandContext<CommandSourceStack> context, String unitId) {
		CommandSourceStack source = context.getSource();
		Optional<UnitType> unit = CivilizationsMod.MILITARY.catalog().unit(unitId).filter(UnitType::isCraft);
		if (unit.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.command.unknown_unit", unitId));
			return 0;
		}
		CivServer civ = CivServer.get(source.getServer());
		ServerLevel level = source.getLevel();
		CraftMotion place = inFront(source, unit.get());
		Optional<Kingdom> kingdom = Optional.ofNullable(source.getPlayer())
			.flatMap(player -> Roles.kingdomOf(civ.state(), new PlayerRef(player.getUUID())));
		if (kingdom.isPresent()) {
			DebugCraft.give(civ.state(), unit.get(), kingdom.get(), place);
			civ.markDirty();
			civ.craftBodies().update(civ, level);
		} else if (CraftBody.spawn(level, CraftShape.of(unit.get()), place).isEmpty()) {
			return 0;
		}
		source.sendSuccess(() -> Component.translatable(kingdom.isPresent()
			? "civilizations.command.debug_craft"
			: "civilizations.command.debug_craft_unarmed", ReadableIds.unit(unitId)), false);
		return 1;
	}

	private static CraftMotion inFront(CommandSourceStack source, UnitType unit) {
		Vec3 from = source.getPosition();
		float yaw = Mth.wrapDegrees(source.getRotation().y);
		Vec3d centre = new DeckSpot(unit.body().length() / 2.0 + SPACE, 0)
			.world(new Vec3d(from.x, from.y, from.z), yaw, 0);
		double height = new LevelGround(source.getLevel(), from.y).height(centre.x(), centre.z());
		return CraftMotion.at(new Vec3d(centre.x(), height, centre.z()), yaw);
	}
}
