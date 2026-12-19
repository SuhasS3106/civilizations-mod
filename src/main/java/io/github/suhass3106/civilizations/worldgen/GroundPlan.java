package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.GroundPad;
import io.github.suhass3106.civilizations.sim.world.RoadPlan.RoadColumn;
import java.util.List;
import net.minecraft.world.level.ChunkPos;

public interface GroundPlan {
	GroundPlan NONE = (chunk, reach) -> List.of();

	List<GroundPad> padsNear(ChunkPos chunk, int reach);

	default boolean hasRoomForPlant(int x, int z, int radius) {
		return false;
	}

	default List<RoadColumn> roadColumns(int minX, int minZ, int maxX, int maxZ) {
		return List.of();
	}

	default List<RoadColumn> roadColumns(ChunkPos chunk, int reach) {
		return roadColumns(chunk.getMinBlockX() - reach, chunk.getMinBlockZ() - reach,
			chunk.getMaxBlockX() + reach, chunk.getMaxBlockZ() + reach);
	}

	static GroundPlan of(List<GroundPad> pads) {
		List<GroundPad> all = List.copyOf(pads);
		return (chunk, reach) -> all.stream().filter(pad -> distance(pad, chunk) <= reach).toList();
	}

	static double distance(GroundPad pad, ChunkPos chunk) {
		return pad.distance(
			Math.clamp(pad.centreX(), chunk.getMinBlockX(), chunk.getMaxBlockX()),
			Math.clamp(pad.centreZ(), chunk.getMinBlockZ(), chunk.getMaxBlockZ()));
	}
}
