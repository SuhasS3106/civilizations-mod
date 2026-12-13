package io.github.suhass3106.civilizations.sim.placement;

import io.github.suhass3106.civilizations.sim.Pos;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class EntranceSide {
	private static final List<Pos> SIDES = List.of(new Pos(0, 0, -1), new Pos(1, 0, 0), new Pos(0, 0, 1), new Pos(-1, 0, 0));

	private EntranceSide() {
	}

	public static Optional<Pos> outward(Set<Pos> footprint, Pos entrance) {
		return SIDES.stream()
			.filter(side -> !footprint.contains(new Pos(entrance.x() + side.x(), 0, entrance.z() + side.z())))
			.findFirst();
	}
}
