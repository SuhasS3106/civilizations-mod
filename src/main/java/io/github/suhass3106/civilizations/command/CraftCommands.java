package io.github.suhass3106.civilizations.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import io.github.suhass3106.civilizations.military.craft.CraftBody;
import io.github.suhass3106.civilizations.military.craft.LevelGround;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.SampleCraft;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class CraftCommands {
	private static final double SPACE = 3;

	private CraftCommands() {
	}

	static LiteralArgumentBuilder<CommandSourceStack> craft() {
		LiteralArgumentBuilder<CommandSourceStack> craft = Commands.literal("craft");
		for (SampleCraft sample : SampleCraft.values()) {
			LiteralArgumentBuilder<CommandSourceStack> kind = Commands.literal(sample.id())
				.executes(context -> place(context, sample, sample.length()));
			if (sample == SampleCraft.SHIP) {
				kind.then(Commands.argument("length",
						IntegerArgumentType.integer(SampleCraft.SHORTEST_SHIP, SampleCraft.LONGEST_SHIP))
					.executes(context -> place(context, sample, IntegerArgumentType.getInteger(context, "length"))));
			}
			craft.then(kind);
		}
		return craft;
	}

	private static int place(CommandContext<CommandSourceStack> context, SampleCraft sample, int length) {
		CommandSourceStack source = context.getSource();
		ServerLevel level = source.getLevel();
		Vec3 from = source.getPosition();
		float yaw = Mth.wrapDegrees(source.getRotation().y);
		LevelGround ground = new LevelGround(level, from.y);
		Vec3d centre = new DeckSpot(length / 2.0 + SPACE, 0).world(new Vec3d(from.x, from.y, from.z), yaw, 0);
		if (sample == SampleCraft.SHIP && !floats(ground, centre, yaw, length)) {
			source.sendFailure(Component.translatable("civilizations.command.craft_needs_water",
				sample.profile(length).waterDepth()));
			return 0;
		}
		Vec3d place = new Vec3d(centre.x(), ground.height(centre.x(), centre.z()), centre.z());
		if (CraftBody.spawn(level, sample.shape(length), CraftMotion.at(place, yaw)).isEmpty()) {
			return 0;
		}
		source.sendSuccess(() -> Component.translatable("civilizations.command.craft_placed." + sample.id()), false);
		return 1;
	}

	private static boolean floats(LevelGround ground, Vec3d centre, double yaw, int length) {
		int depth = SampleCraft.SHIP.profile(length).waterDepth();
		for (double along : new double[] {-length / 2.0, 0, length / 2.0}) {
			Vec3d at = new DeckSpot(along, 0).world(centre, yaw, 0);
			if (ground.waterDepth(at.x(), at.z()) < depth) {
				return false;
			}
		}
		return true;
	}
}
