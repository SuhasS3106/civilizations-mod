package io.github.suhass3106.civilizations.citizen;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;

public final class DoorClosing {
	private static final double NEAR = 2.0;
	private static final double APPROACH = 8.0;
	private static final int LOOKAHEAD_NODES = 4;
	private static final Map<Level, Set<BlockPos>> PENDING = new WeakHashMap<>();
	private static final Map<Level, Long> LAST_TICK = new WeakHashMap<>();

	private DoorClosing() {
	}

	public static void remember(Level level, BlockPos door) {
		PENDING.computeIfAbsent(level, l -> new HashSet<>()).add(door.immutable());
	}

	public static void tick(Level level) {
		long now = level.getGameTime();
		Long last = LAST_TICK.put(level, now);
		if (last != null && last == now) {
			return;
		}
		Set<BlockPos> doors = PENDING.get(level);
		if (doors != null) {
			doors.removeIf(pos -> settle(level, pos));
		}
	}

	private static boolean settle(Level level, BlockPos pos) {
		if (!level.isLoaded(pos)) {
			return true;
		}
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof DoorBlock door) || !door.isOpen(state)) {
			return true;
		}
		if (inUse(level, pos)) {
			return false;
		}
		door.setOpen(null, level, state, pos, false);
		return true;
	}

	public static boolean inUse(Level level, BlockPos door) {
		AABB near = new AABB(door).inflate(NEAR);
		if (!level.getEntitiesOfClass(LivingEntity.class, near, LivingEntity::isAlive).isEmpty()) {
			return true;
		}
		AABB approach = new AABB(door).inflate(APPROACH);
		return !level.getEntitiesOfClass(Mob.class, approach, mob -> headsThrough(mob, door)).isEmpty();
	}

	private static boolean headsThrough(Mob mob, BlockPos door) {
		Path path = mob.getNavigation().getPath();
		if (path == null || path.isDone()) {
			return false;
		}
		int from = path.getNextNodeIndex();
		int to = Math.min(path.getNodeCount() - 1, from + LOOKAHEAD_NODES);
		for (int i = from; i <= to; i++) {
			BlockPos node = path.getNode(i).asBlockPos();
			if (node.equals(door) || node.equals(door.below())) {
				return true;
			}
		}
		return false;
	}
}
