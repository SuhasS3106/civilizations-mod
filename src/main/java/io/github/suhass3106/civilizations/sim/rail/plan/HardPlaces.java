package io.github.suhass3106.civilizations.sim.rail.plan;

import io.github.suhass3106.civilizations.sim.rail.ChunkKey;
import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

final class HardPlaces {
	private final Set<Long> crossedStraight = new HashSet<>();
	private final Set<Long> avoided = new HashSet<>();

	boolean learn(List<Vec3d> withoutABridge) {
		Set<Long> cells = withoutABridge.stream()
			.map(at -> ChunkKey.ofBlock((int) Math.floor(at.x()), (int) Math.floor(at.z())).packed())
			.collect(Collectors.toSet());
		boolean isNews = false;
		for (long cell : cells) {
			isNews |= crossedStraight.add(cell) || avoided.add(cell);
		}
		return isNews;
	}

	boolean isCrossedStraight(int cellX, int cellZ) {
		return crossedStraight.contains(new ChunkKey(cellX, cellZ).packed());
	}

	boolean isAvoided(int cellX, int cellZ) {
		return avoided.contains(new ChunkKey(cellX, cellZ).packed());
	}
}
