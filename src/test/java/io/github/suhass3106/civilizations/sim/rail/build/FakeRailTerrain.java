package io.github.suhass3106.civilizations.sim.rail.build;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.IntBinaryOperator;

final class FakeRailTerrain implements RailTerrain {
	static final String STONE = "minecraft:stone";
	static final String AIR = "minecraft:air";
	static final String WATER = "minecraft:water";

	private final IntBinaryOperator ground;
	final Map<Pos, String> blocks = new HashMap<>();
	final Set<Long> waterColumns = new HashSet<>();

	FakeRailTerrain(IntBinaryOperator ground) {
		this.ground = ground;
	}

	static FakeRailTerrain flat(int surface) {
		return new FakeRailTerrain((x, z) -> surface);
	}

	@Override
	public String blockAt(Pos pos) {
		String set = blocks.get(pos);
		if (set != null) {
			return set;
		}
		return pos.y() < groundY(pos.x(), pos.z()) ? STONE : AIR;
	}

	@Override
	public int groundY(int x, int z) {
		return ground.applyAsInt(x, z);
	}

	@Override
	public boolean removable(Pos pos, String block) {
		return !block.startsWith("minecraft:chest");
	}

	@Override
	public boolean fluid(String block) {
		return block.equals(WATER) || block.equals("minecraft:lava");
	}

	@Override
	public boolean gravity(String block) {
		return block.equals("minecraft:gravel") || block.equals("minecraft:sand");
	}

	@Override
	public boolean water(int x, int z) {
		return waterColumns.contains(((long) x << 32) | (z & 0xFFFFFFFFL));
	}

	void setWater(int x, int z) {
		waterColumns.add(((long) x << 32) | (z & 0xFFFFFFFFL));
	}
}
