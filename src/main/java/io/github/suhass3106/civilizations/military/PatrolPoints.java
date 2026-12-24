package io.github.suhass3106.civilizations.military;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import io.github.suhass3106.civilizations.sim.world.SettlementPlan;
import io.github.suhass3106.civilizations.sim.world.SiteKey;
import io.github.suhass3106.civilizations.worldgen.WorldPlan;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;

public final class PatrolPoints {
	private static final int SMALLEST_EDGE = 8;
	private static final int LARGEST_EDGE = 24;
	private static final int INSIDE = 4;

	private PatrolPoints() {
	}

	public static List<Vec3d> of(ServerLevel level, Village village) {
		List<Vec3d> points = new ArrayList<>();
		int y = village.centre.y();
		points.add(new Vec3d(village.centre.x() + 0.5, y, village.centre.z() + 0.5));
		Optional<SettlementPlan> layout = village.siteKey == null ? Optional.empty()
			: WorldPlan.of(level).map(plan -> plan.settlement(SiteKey.parse(village.siteKey)));
		if (layout.isPresent()) {
			layout.get().exits().forEach(exit -> points.add(onGround(level, exit.x(), y, exit.z())));
			for (SettlementPlan.Street street : layout.get().streets()) {
				points.add(onGround(level, street.minX(), y, street.minZ()));
				points.add(onGround(level, street.maxX(), y, street.maxZ()));
			}
			return List.copyOf(points);
		}
		for (Building building : village.buildings) {
			points.add(new Vec3d(building.origin().x() + 0.5, building.origin().y(), building.origin().z() + 0.5));
		}
		int edge = Math.clamp(village.buildRadius - INSIDE, SMALLEST_EDGE, LARGEST_EDGE);
		points.add(onGround(level, village.centre.x() + edge, y, village.centre.z()));
		points.add(onGround(level, village.centre.x() - edge, y, village.centre.z()));
		points.add(onGround(level, village.centre.x(), y, village.centre.z() + edge));
		points.add(onGround(level, village.centre.x(), y, village.centre.z() - edge));
		return List.copyOf(points);
	}

	private static Vec3d onGround(ServerLevel level, int x, int y, int z) {
		int height = level.isLoaded(new BlockPos(x, y, z))
			? level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) : y;
		return new Vec3d(x + 0.5, height, z + 0.5);
	}
}
