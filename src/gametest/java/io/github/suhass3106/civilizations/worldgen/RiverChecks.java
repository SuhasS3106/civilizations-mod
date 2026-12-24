package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.river.RiverCurrent;
import io.github.suhass3106.civilizations.river.RiverMap;
import io.github.suhass3106.civilizations.river.RiverTile;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;

final class RiverChecks {
	private static final int TILES_FROM_START = 4;
	private static final int CELL = 4;
	private static final int CLEAR = 8;
	private static final int DRIFTS = 10;
	private static final int DRIFT_TICKS = 60;
	private static final double LEAST_DRIFT = 0.5;

	private RiverChecks() {
	}

	static void register() {
		WorldgenCheck.register("riversCarryThings", RiverChecks::carry);
	}

	private static void carry(CheckContext context) {
		ServerLevel level = context.level();
		RiverMap map = RiverCurrent.map(level).orElseThrow();
		List<BlockPos> middles = new ArrayList<>();
		List<Long> millis = new ArrayList<>();
		int flowing = 0;
		for (int x = -TILES_FROM_START; x <= TILES_FROM_START; x++) {
			for (int z = -TILES_FROM_START; z <= TILES_FROM_START; z++) {
				long start = System.nanoTime();
				RiverTile tile = map.request(ChunkPos.pack(x, z)).join();
				millis.add((System.nanoTime() - start) / 1_000_000);
				if (!tile.isStill()) {
					flowing++;
					middle(tile, x * RiverTile.BLOCKS, z * RiverTile.BLOCKS).ifPresent(middles::add);
				}
			}
		}
		context.note(millis.size() + " tiles, " + flowing + " with a current; the first took " + millis.getFirst()
			+ " ms, the slowest " + millis.stream().mapToLong(Long::longValue).max().orElseThrow() + " ms, all "
			+ millis.stream().mapToLong(Long::longValue).sum() + " ms");
		if (middles.isEmpty()) {
			context.fail("no river near the start has a current");
			return;
		}
		middles.stream().limit(DRIFTS).forEach(middle -> drift(context, middle));
	}

	private static Optional<BlockPos> middle(RiverTile tile, int firstX, int firstZ) {
		int surface = tile.seaLevel() - 1;
		for (int x = CLEAR; x < RiverTile.BLOCKS - CLEAR; x += CELL) {
			for (int z = CLEAR; z < RiverTile.BLOCKS - CLEAR; z += CELL) {
				BlockPos pos = new BlockPos(firstX + x, surface, firstZ + z);
				if (flowsAround(tile, pos)) {
					return Optional.of(pos);
				}
			}
		}
		return Optional.empty();
	}

	private static boolean flowsAround(RiverTile tile, BlockPos pos) {
		for (int dx = -CLEAR; dx <= CLEAR; dx += CELL) {
			for (int dz = -CLEAR; dz <= CLEAR; dz += CELL) {
				if (tile.currentAt(pos.offset(dx, 0, dz)).lengthSqr() == 0) {
					return false;
				}
			}
		}
		return true;
	}

	private static void drift(CheckContext context, BlockPos pos) {
		ServerLevel level = context.level();
		context.generate(pos.getX(), pos.getZ(), CLEAR);
		if (!level.getFluidState(pos).is(Fluids.WATER)) {
			context.note("no open water at " + pos + ", but " + level.getBlockState(pos) + " under "
				+ level.getBlockState(pos.above()) + " in " + level.getBiome(pos).getRegisteredName());
			return;
		}
		Vec3 current = level.getFluidState(pos).getFlow(level, pos);
		if (Math.abs(current.length() - RiverTile.STRENGTH) > 0.001) {
			context.fail("the water at " + pos + " has the flow " + current);
		}
		Vec3 start = Vec3.atCenterOf(pos);
		ItemEntity item = new ItemEntity(level, start.x, start.y, start.z, new ItemStack(Items.OAK_LOG), 0, 0, 0);
		for (int tick = 0; tick < DRIFT_TICKS; tick++) {
			item.tick();
		}
		Vec3 moved = item.position().subtract(start);
		double along = moved.dot(current.normalize());
		context.note(String.format("an item at %s drifts %.2f blocks downstream in %d ticks", pos, along, DRIFT_TICKS));
		if (along < LEAST_DRIFT) {
			context.fail("the item at " + pos + " moved " + moved + " in the current " + current);
		}
	}
}
