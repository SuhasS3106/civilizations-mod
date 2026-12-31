package io.github.suhass3106.civilizations.sim.military.march;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.economy.Link;
import io.github.suhass3106.civilizations.sim.economy.LinkKind;
import io.github.suhass3106.civilizations.sim.economy.LinkState;
import io.github.suhass3106.civilizations.sim.world.GridCell;
import io.github.suhass3106.civilizations.sim.world.Land;
import java.util.HashSet;
import java.util.Set;

public record MarchCosts(Set<Cell> roads) {
	public static final double ROAD = 1.0;
	public static final double OPEN = 0.7;
	public static final double ROUGH = 0.5;
	public static final double FORD = 0.25;
	public static final double NO_WAY = 0;

	public record Cell(int x, int z) implements GridCell {
		public static final int SIZE = 16;

		public static Cell of(int blockX, int blockZ) {
			return new Cell(Math.floorDiv(blockX, SIZE), Math.floorDiv(blockZ, SIZE));
		}

		public int middleX() {
			return x * SIZE + SIZE / 2;
		}

		public int middleZ() {
			return z * SIZE + SIZE / 2;
		}
	}

	public MarchCosts {
		roads = Set.copyOf(roads);
	}

	public static MarchCosts of(CivWorldState state) {
		Set<Cell> roads = new HashSet<>();
		for (Link link : state.links) {
			if (link.kind == LinkKind.ROAD && link.state == LinkState.WORKING) {
				for (Pos pos : link.path) {
					roads.add(Cell.of(pos.x(), pos.z()));
				}
			}
		}
		return new MarchCosts(roads);
	}

	public double speed(Cell cell, Land land) {
		if (roads.contains(cell)) {
			return ROAD;
		}
		return switch (land) {
			case OCEAN -> NO_WAY;
			case RIVER -> FORD;
			case FOREST, JUNGLE, ROCKY -> ROUGH;
			case FARMLAND, OTHER -> OPEN;
		};
	}
}
