package io.github.suhass3106.civilizations.rail;

import io.github.suhass3106.civilizations.citizen.CivEntities;
import io.github.suhass3106.civilizations.citizen.SpawnSpots;
import io.github.suhass3106.civilizations.sim.rail.RailEdge;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.world.LoadedLand;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

public final class RailCamps {
	public static final double BEHIND_FRONTIER = 8;
	public static final int MAX_DISTANCE = 64;

	private RailCamps() {
	}

	public static BlockPos spot(ServerLevel level, RailEdge edge) {
		Vec3d at = edge.spline().sampleAt(Math.max(0, edge.builtDistance - BEHIND_FRONTIER));
		BlockPos point = BlockPos.containing(at.x(), at.y(), at.z());
		if (!LoadedLand.isLoaded(level, point)) {
			return point;
		}
		return SpawnSpots.near(level, point, CivEntities.CITIZEN);
	}
}
