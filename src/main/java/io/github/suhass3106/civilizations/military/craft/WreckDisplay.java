package io.github.suhass3106.civilizations.military.craft;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarRecords;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;

public final class WreckDisplay {
	private static final Map<ServerLevel, Set<BlockPos>> PLACED = new WeakHashMap<>();

	private WreckDisplay() {
	}

	public static void tick(ServerLevel level, CivWorldState state) {
		Set<BlockPos> placed = PLACED.computeIfAbsent(level, ignored -> new HashSet<>());
		Set<BlockPos> active = new HashSet<>();
		for (WarRecords.Wreck wreck : state.military.records.wrecks) {
			BlockPos pos = BlockPos.containing(wreck.position().x(), wreck.position().y(), wreck.position().z());
			active.add(pos);
			if (!level.isLoaded(pos)) {
				continue;
			}
			if (level.getBlockState(pos).isAir()) {
				level.setBlockAndUpdate(pos, Blocks.IRON_BLOCK.defaultBlockState());
				placed.add(pos);
			} else if (level.getBlockState(pos).is(Blocks.IRON_BLOCK)) {
				placed.add(pos);
			}
			level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
				wreck.position().x(), wreck.position().y() + 1.2, wreck.position().z(), 1, 0.2, 0.2, 0.2, 0.01);
		}
		Iterator<BlockPos> iterator = placed.iterator();
		while (iterator.hasNext()) {
			BlockPos pos = iterator.next();
			if (active.contains(pos)) {
				continue;
			}
			if (level.isLoaded(pos)) {
				if (level.getBlockState(pos).is(Blocks.IRON_BLOCK)) {
					level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
				iterator.remove();
			}
		}
	}
}
