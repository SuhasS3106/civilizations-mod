package io.github.suhass3106.civilizations.construction;

import io.github.suhass3106.civilizations.citizen.CitizenEntity;
import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;

public final class StandFinder {
	private static final float SEARCH_EFFORT = 4.0F;
	private static final double ARRIVAL_MARGIN = 0.4;
	private static final int MAX_STANDS = 32;
	private static final double LEG_DISTANCE = 16;
	private static final double LEG_PROGRESS = 4;

	private StandFinder() {
	}

	public static boolean reaches(double feetX, double feetY, double feetZ, BlockPos target, double reach) {
		double dx = target.getX() + 0.5 - feetX;
		double dy = target.getY() + 0.5 - (feetY + CivEntities.CITIZEN.getDimensions().eyeHeight());
		double dz = target.getZ() + 0.5 - feetZ;
		return dx * dx + dy * dy + dz * dz <= reach * reach;
	}

	public static boolean reaches(CitizenEntity body, BlockPos target, double reach) {
		return reaches(body.getX(), body.getY(), body.getZ(), target, reach);
	}

	public static Optional<Path> pathInReach(ServerLevel level, CitizenEntity body, BlockPos target, double reach,
			Set<Pos> occupiedColumns) {
		Set<BlockPos> stands = stands(level, body, target, reach - ARRIVAL_MARGIN, occupiedColumns);
		if (stands.isEmpty()) {
			return Optional.empty();
		}
		return Optional.ofNullable(search(body, stands)).filter(Path::canReach);
	}

	public static Optional<Path> pathTo(CitizenEntity body, BlockPos spot) {
		return Optional.ofNullable(search(body, Set.of(spot))).filter(Path::canReach);
	}

	public static Optional<Path> pathTowards(CitizenEntity body, BlockPos target) {
		return Optional.ofNullable(search(body, Set.of(target)));
	}

	public static Optional<Path> legTowards(CitizenEntity body, BlockPos target) {
		double now = Math.sqrt(body.blockPosition().distSqr(target));
		if (now < LEG_DISTANCE) {
			return Optional.empty();
		}
		return pathTowards(body, target)
			.filter(path -> path.getEndNode() != null
				&& Math.sqrt(path.getEndNode().asBlockPos().distSqr(target)) <= now - LEG_PROGRESS);
	}

	private static Path search(CitizenEntity body, Set<BlockPos> targets) {
		body.getNavigation().setMaxVisitedNodesMultiplier(SEARCH_EFFORT);
		try {
			return body.getNavigation().createPath(targets, 0);
		} finally {
			body.getNavigation().resetMaxVisitedNodesMultiplier();
		}
	}

	private static Set<BlockPos> stands(ServerLevel level, CitizenEntity body, BlockPos target, double reach,
			Set<Pos> occupiedColumns) {
		List<BlockPos> found = new ArrayList<>(standsInReach(level, target, reach));
		found.removeIf(stand -> occupiedColumns.contains(new Pos(stand.getX(), 0, stand.getZ())));
		found.sort(Comparator.comparingDouble(stand -> stand.distSqr(body.blockPosition())));
		return new HashSet<>(found.subList(0, Math.min(MAX_STANDS, found.size())));
	}

	static Optional<BlockPos> nearestReachable(CitizenEntity body, Set<BlockPos> spots) {
		if (spots.isEmpty()) {
			return Optional.empty();
		}
		return Optional.ofNullable(search(body, spots)).filter(Path::canReach).map(Path::getTarget);
	}

	static List<BlockPos> standsInReach(ServerLevel level, BlockPos target, double reach) {
		int radius = (int) Math.ceil(reach);
		List<BlockPos> found = new ArrayList<>();
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dz = -radius; dz <= radius; dz++) {
				for (int dy = -radius - 2; dy <= radius; dy++) {
					BlockPos stand = target.offset(dx, dy, dz);
					boolean touchesTarget = dx == 0 && dz == 0 && dy >= -1 && dy <= 1;
					if (!touchesTarget && reaches(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, target, reach)
							&& standable(level, stand)) {
						found.add(stand);
					}
				}
			}
		}
		return found;
	}

	private static boolean standable(ServerLevel level, BlockPos stand) {
		boolean insideTower = level.getBlockState(stand).is(Blocks.SCAFFOLDING)
			&& level.getBlockState(stand.below()).is(Blocks.SCAFFOLDING);
		return !insideTower && ScaffoldingSupport.isStand(level, stand);
	}

	public static boolean touches(CitizenEntity body, BlockPos target) {
		return body.getBoundingBox().intersects(new AABB(target));
	}
}
