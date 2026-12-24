package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.construction.TerrainView;
import java.util.Optional;

public final class FlagGround {
	public static final int RADIUS = 24;
	public static final int MAX_HEIGHT_DIFFERENCE = 8;
	private static final int WET_PARTS = 4;

	private FlagGround() {
	}

	public static Optional<FlagRefusal> refusal(TerrainView terrain, Pos flag) {
		int ground = terrain.surfaceY(flag.x(), flag.z());
		if (ground + 1 != flag.y()) {
			return Optional.of(FlagRefusal.NOT_ON_GROUND);
		}
		if (OutpostGround.isWet(terrain, flag, ground)) {
			return Optional.of(FlagRefusal.WET_GROUND);
		}
		int columns = 0;
		int wet = 0;
		int lowest = ground;
		int highest = ground;
		for (int dx = -RADIUS; dx <= RADIUS; dx++) {
			for (int dz = -RADIUS; dz <= RADIUS; dz++) {
				if (dx * dx + dz * dz > RADIUS * RADIUS) {
					continue;
				}
				columns++;
				Pos column = flag.offset(dx, 0, dz);
				int height = terrain.surfaceY(column.x(), column.z());
				if (OutpostGround.isWet(terrain, column, height)) {
					wet++;
				} else {
					lowest = Math.min(lowest, height);
					highest = Math.max(highest, height);
				}
			}
		}
		if (wet * WET_PARTS > columns) {
			return Optional.of(FlagRefusal.WET_GROUND);
		}
		return highest - lowest > MAX_HEIGHT_DIFFERENCE
			? Optional.of(FlagRefusal.UNEVEN_GROUND) : Optional.empty();
	}
}
