package io.github.suhass3106.civilizations.sim.military.siege;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class RuinBlocks {
	private static final double HEIGHT_OF_ONE_NEIGHBOUR = 0.5;

	private RuinBlocks() {
	}

	public static Set<Pos> missing(Map<Pos, String> blocks, Predicate<String> mayFall, Stage stage) {
		List<Pos> falling = blocks.entrySet().stream().filter(entry -> mayFall.test(entry.getValue()))
			.map(Map.Entry::getKey)
			.sorted(Comparator.comparingDouble((Pos pos) -> hold(blocks, mayFall, pos)).thenComparingInt(Pos::x)
				.thenComparingInt(Pos::z).thenComparingInt(Pos::y))
			.toList();
		return falling.stream().limit(Math.round(falling.size() * stage.missingBlocks())).collect(Collectors.toSet());
	}

	private static double hold(Map<Pos, String> blocks, Predicate<String> mayFall, Pos pos) {
		long neighbours = Stream.of(pos.offset(1, 0, 0), pos.offset(-1, 0, 0), pos.offset(0, 0, 1),
				pos.offset(0, 0, -1))
			.filter(side -> blocks.containsKey(side) && mayFall.test(blocks.get(side))).count();
		return neighbours * HEIGHT_OF_ONE_NEIGHBOUR - pos.y();
	}
}
