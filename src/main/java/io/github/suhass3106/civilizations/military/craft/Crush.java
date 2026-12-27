package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.CivilizationsMod;
import io.github.suhass3106.civilizations.military.Attackers;
import io.github.suhass3106.civilizations.military.siege.Blasts;
import io.github.suhass3106.civilizations.military.siege.Structures;
import io.github.suhass3106.civilizations.sim.military.craft.CraftKind;
import io.github.suhass3106.civilizations.sim.military.craft.CraftMotion;
import io.github.suhass3106.civilizations.sim.military.craft.CraftShape;
import io.github.suhass3106.civilizations.sim.military.craft.DeckSpot;
import io.github.suhass3106.civilizations.sim.military.craft.Weight;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.CivServer;
import java.util.List;
import java.util.OptionalInt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

final class Crush {
	private static final TagKey<Block> CRUSHED = TagKey.create(Registries.BLOCK,
		Identifier.fromNamespaceAndPath(CivilizationsMod.MOD_ID, "crushed_by_tanks"));
	private static final int MOST_BLOCKS = 12;
	private static final double AHEAD = 0.5;

	private Crush() {
	}

	static void under(ServerLevel level, CraftBody body) {
		CraftShape shape = body.shape();
		if (shape.kind() != CraftKind.TRACK || shape.weight() != Weight.HEAVY || body.motion().speed() == 0) {
			return;
		}
		List<BlockPos> blocks = blocks(level, shape, body.motion());
		if (blocks.isEmpty()) {
			return;
		}
		Entity attacker = body.driver().<Entity>map(driver -> driver).orElse(body);
		OptionalInt kingdom = Attackers.kingdom(CivServer.get(level.getServer()).state(), attacker);
		Blasts.crush(level, blocks, body, kingdom, body.driver().isPresent());
	}

	private static List<BlockPos> blocks(ServerLevel level, CraftShape shape, CraftMotion motion) {
		Vec3d place = motion.position();
		double reach = (shape.length() + shape.width()) / 2;
		BlockPos low = BlockPos.containing(place.x() - reach, place.y() - 1, place.z() - reach);
		BlockPos high = BlockPos.containing(place.x() + reach, place.y() + shape.height(), place.z() + reach);
		return BlockPos.betweenClosedStream(low, high)
			.filter(pos -> isUnder(shape, motion, pos))
			.filter(pos -> isCrushed(level.getBlockState(pos)))
			.map(BlockPos::immutable).limit(MOST_BLOCKS).toList();
	}

	private static boolean isUnder(CraftShape shape, CraftMotion motion, BlockPos pos) {
		Vec3d middle = new Vec3d(pos.getX() + 0.5, motion.position().y(), pos.getZ() + 0.5);
		DeckSpot spot = DeckSpot.at(middle, motion.position(), motion.yaw());
		return Math.abs(spot.along()) <= shape.length() / 2.0 + AHEAD && Math.abs(spot.across()) <= shape.width() / 2;
	}

	private static boolean isCrushed(BlockState state) {
		return state.is(CRUSHED) && Structures.mayBreak(state);
	}
}
