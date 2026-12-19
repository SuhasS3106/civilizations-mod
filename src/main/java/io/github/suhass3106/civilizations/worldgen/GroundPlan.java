package io.github.suhass3106.civilizations.worldgen;

import io.github.suhass3106.civilizations.sim.world.GroundPad;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.level.ChunkPos;

public interface GroundPlan {
	GroundPlan NONE = (chunk, reach) -> List.of();

	List<GroundPad> padsNear(ChunkPos chunk, int reach);

	static GroundPlan of(List<GroundPad> pads) {
		List<GroundPad> all = List.copyOf(pads);
		return (chunk, reach) -> all.stream().filter(pad -> distance(pad, chunk) <= reach).toList();
	}

	static GroundPlan parse(String text) {
		if (text.isBlank()) {
			return NONE;
		}
		return of(Arrays.stream(text.split(";")).map(GroundPlan::parsePad).toList());
	}

	private static GroundPad parsePad(String entry) {
		int[] values = Arrays.stream(entry.split(",")).map(String::trim).mapToInt(Integer::parseInt).toArray();
		return new GroundPad(values[0], values[1], values[2], values[3], values[4]);
	}

	private static double distance(GroundPad pad, ChunkPos chunk) {
		return pad.distance(
			Math.clamp(pad.centreX(), chunk.getMinBlockX(), chunk.getMaxBlockX()),
			Math.clamp(pad.centreZ(), chunk.getMinBlockZ(), chunk.getMaxBlockZ()));
	}
}
