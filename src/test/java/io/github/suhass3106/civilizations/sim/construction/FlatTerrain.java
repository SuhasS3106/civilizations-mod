package io.github.suhass3106.civilizations.sim.construction;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

final class FlatTerrain implements TerrainView {
	static final String GRASS = "minecraft:grass_block";
	static final String AIR = "minecraft:air";
	static final String FLOWER = "minecraft:poppy";
	static final String TORCH = "minecraft:torch";

	final int surface;
	final Map<Pos, String> blocks = new HashMap<>();
	final Map<Long, Integer> surfaceOverride = new HashMap<>();

	FlatTerrain(int surface) {
		this.surface = surface;
	}

	@Override
	public String blockAt(Pos p) {
		String placed = blocks.get(p);
		if (placed != null) {
			return placed;
		}
		return p.y() <= surfaceY(p.x(), p.z()) ? GRASS : AIR;
	}

	@Override
	public int surfaceY(int x, int z) {
		return surfaceOverride.getOrDefault(key(x, z), surface);
	}

	@Override
	public boolean isLoose(String block) {
		return Set.of(FLOWER, "minecraft:oak_log", "minecraft:oak_leaves").contains(block);
	}

	@Override
	public boolean isAttachment(String block) {
		return Set.of(TORCH, "minecraft:oak_door", "minecraft:red_bed").contains(block);
	}

	void setSurface(int x, int z, int y) {
		surfaceOverride.put(key(x, z), y);
	}

	private static long key(int x, int z) {
		return ((long) x << 32) ^ (z & 0xffffffffL);
	}
}
