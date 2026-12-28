package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.craft.LevelGround;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.military.Craft;
import io.github.suhass3106.civilizations.sim.military.Production;
import io.github.suhass3106.civilizations.sim.military.Roles;
import io.github.suhass3106.civilizations.sim.military.air.AirWing;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DebugCraft;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.RailMovement;
import io.github.suhass3106.civilizations.sim.military.type.UnitType;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.ui.ReadableIds;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class DebugCraftCommands {
	private static final double SPACE = 3;
	private static final double LINE_DISTANCE = 8;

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
		Optional<CraftMotion> found = place(source, civ, unit.get());
		if (found.isEmpty()) {
			source.sendFailure(Component.translatable("civilizations.command.no_rails", ReadableIds.unit(unitId)));
			return 0;
		}
		CraftMotion place = found.get();
		Optional<Kingdom> kingdom = Optional.ofNullable(source.getPlayer())
			.flatMap(player -> Roles.kingdomOf(civ.state(), new PlayerRef(player.getUUID())));
		give(civ, unit.get(), kingdom, place);
		civ.markDirty();
		civ.craftBodies().update(civ, level);
		source.sendSuccess(() -> Component.translatable("civilizations.command.debug_craft", ReadableIds.unit(unitId)),
			false);
		return 1;
	}

	static int giveAll(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		CivServer civ = CivServer.get(source.getServer());
		ServerLevel level = source.getLevel();
		List<VehicleLine.Slot> slots = VehicleLine.arrange(CivilizationsMod.MILITARY.catalog().units());
		slots.forEach(slot -> give(civ, slot.unit(), Optional.empty(), inLine(source, slot)));
		civ.markDirty();
		civ.craftBodies().update(civ, level);
		source.sendSuccess(() -> Component.translatable("civilizations.command.debug_vehicles", slots.size()), false);
		return slots.size();
	}

	private static void give(CivServer civ, UnitType unit, Optional<Kingdom> kingdom, CraftMotion place) {
		Craft craft = DebugCraft.give(civ.state(), unit, kingdom, place);
		AirWing.embark(civ.state(), CivilizationsMod.MILITARY.catalog(), craft, unit, kingdom);
	}

	private static CraftMotion inLine(CommandSourceStack source, VehicleLine.Slot slot) {
		Vec3 from = source.getPosition();
		float yaw = Direction.fromYRot(source.getRotation().y).toYRot();
		Vec3d centre = new DeckSpot(slot.unit().body().length() / 2.0 + LINE_DISTANCE, slot.across())
			.world(new Vec3d(from.x, from.y, from.z), yaw, 0);
		double height = new LevelGround(source.getLevel(), from.y).height(centre.x(), centre.z());
		return CraftMotion.at(new Vec3d(centre.x(), height, centre.z()), Mth.wrapDegrees(yaw + 180));
	}

	private static Optional<CraftMotion> place(CommandSourceStack source, CivServer civ, UnitType unit) {
		CraftMotion inFront = inFront(source, unit);
		if (!Production.needsRails(unit)) {
			return Optional.of(inFront);
		}
		Vec3 here = source.getPosition();
		CraftMotion atThePlayer = CraftMotion.at(new Vec3d(here.x, here.y, here.z), inFront.yaw());
		return Stream.of(atThePlayer, inFront)
			.flatMap(wanted -> Production.onTheRails(civ.state(), unit, wanted, RailMovement.REACH).stream()).findFirst();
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
