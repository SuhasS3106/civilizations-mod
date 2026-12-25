package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.citizen.DoorwayTraffic;
import io.github.suhass3106.civilizations.sim.military.mind.SquadGround;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

public final class LevelGround implements SquadGround {
	private static final int HEIGHT_SEARCH = 3;
	private static final double EYES = 1.6;

	private final ServerLevel level;

	public LevelGround(ServerLevel level) {
		this.level = level;
	}

	public static Vec3d vector(Vec3 v) {
		return new Vec3d(v.x, v.y, v.z);
	}

	public static Vec3 vector(Vec3d v) {
		return new Vec3(v.x(), v.y(), v.z());
	}

	public static BlockPos block(Vec3d v) {
		return BlockPos.containing(v.x(), v.y(), v.z());
	}

	public boolean canStand(BlockPos feet) {
		return level.isLoaded(feet) && level.getFluidState(feet).isEmpty()
			&& !level.getBlockState(feet.below()).getCollisionShape(level, feet.below()).isEmpty()
			&& DoorwayTraffic.hasRoomToStand(level, feet);
	}

	@Override
	public boolean canStand(Vec3d place) {
		return canStand(block(place));
	}

	@Override
	public boolean narrow(Vec3d place) {
		BlockPos feet = block(place);
		return level.isLoaded(feet) && (closed(feet, Direction.EAST) || closed(feet, Direction.SOUTH));
	}

	private boolean closed(BlockPos feet, Direction side) {
		return !DoorwayTraffic.hasRoomToStand(level, feet.relative(side))
			&& !DoorwayTraffic.hasRoomToStand(level, feet.relative(side.getOpposite()));
	}

	@Override
	public double height(Vec3d place) {
		BlockPos feet = block(place);
		for (int i = 0; i <= HEIGHT_SEARCH; i++) {
			if (canStand(feet.above(i))) {
				return feet.getY() + i;
			}
			if (canStand(feet.below(i))) {
				return feet.getY() - i;
			}
		}
		return place.y();
	}

	@Override
	public boolean hides(Vec3d place, Vec3d danger, double height) {
		return !free(vector(danger).add(0, EYES, 0), vector(place).add(0, height, 0));
	}

	public boolean free(Vec3 from, Vec3 to) {
		return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
			CollisionContext.empty())).getType() == HitResult.Type.MISS;
	}
}
