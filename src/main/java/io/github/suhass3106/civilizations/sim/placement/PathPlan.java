package io.github.suhass3106.civilizations.sim.placement;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record PathPlan(List<Pos> line, Set<Pos> blocks, Set<Pos> deck, String surface) {
	public static final String DEFAULT_SURFACE = "minecraft:dirt_path";
	public static final String DECK_BLOCK = "minecraft:oak_planks";
	public static final int HALF_WIDTH = 1;
	public static final PathPlan NONE = new PathPlan(List.of(), Set.of(), Set.of(), DEFAULT_SURFACE);

	public PathPlan {
		line = List.copyOf(line);
		blocks = Set.copyOf(blocks);
		deck = Set.copyOf(deck);
	}

	public boolean isEmpty() {
		return line.isEmpty();
	}

	public PathPlan withSurface(String block) {
		return new PathPlan(line, blocks, deck, block);
	}

	public Set<Pos> joinedTo(Set<Pos> network) {
		if (isEmpty()) {
			return network;
		}
		Set<Pos> joined = new HashSet<>(network);
		joined.addAll(blocks);
		return joined;
	}

	public int corners() {
		int corners = 0;
		for (int i = 2; i < line.size(); i++) {
			if (turnsAt(i - 1)) {
				corners++;
			}
		}
		return corners;
	}

	public List<Pos> boxes() {
		List<Pos> boxes = new ArrayList<>();
		int start = 0;
		for (int i = 1; i <= line.size(); i++) {
			boolean ends = i == line.size() || line.get(i).y() != line.get(start).y() || i - 1 > start && turnsAt(i - 1);
			if (ends) {
				addBox(boxes, line.get(start), line.get(i - 1));
				start = i;
			}
		}
		return boxes;
	}

	private boolean turnsAt(int index) {
		if (index == 0 || index + 1 >= line.size()) {
			return false;
		}
		Pos before = line.get(index - 1);
		Pos at = line.get(index);
		Pos after = line.get(index + 1);
		return at.x() - before.x() != after.x() - at.x() || at.z() - before.z() != after.z() - at.z();
	}

	private static void addBox(List<Pos> boxes, Pos from, Pos to) {
		boxes.add(new Pos(Math.min(from.x(), to.x()) - HALF_WIDTH, from.y(), Math.min(from.z(), to.z()) - HALF_WIDTH));
		boxes.add(new Pos(Math.max(from.x(), to.x()) + HALF_WIDTH, from.y(), Math.max(from.z(), to.z()) + HALF_WIDTH));
	}
}
