package io.github.suhass3106.civilizations.sim.placement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.Pos;
import io.github.suhass3106.civilizations.sim.placement.PathGround.Column;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PathWalkTest {
	private static final int Y = 64;
	private static final Pos TOWN = new Pos(0, Y + 1, 0);
	private static final Pos DOCK = new Pos(80, Y + 1, 102);
	private static final Set<Pos> PATH = PathPlanner.plan(new Pos(80, Y + 1, 100), new Pos(0, 0, -1),
		Set.of(new Pos(0, Y, 0)), (x, z) -> Column.land(Y)).orElseThrow().blocks();

	private static void walks(Pos from, Pos to) {
		Pos at = from;
		for (int legs = 0; legs < 20; legs++) {
			Optional<Pos> next = PathWalk.next(PATH, at, to);
			if (next.isEmpty()) {
				assertTrue(at.horizontalDistance(to) <= PathWalk.SHORT_WALK, "the walk ends at " + at);
				return;
			}
			assertTrue(PATH.contains(next.get().offset(0, -1, 0)), "a leg ends beside the path");
			at = next.get();
		}
		throw new AssertionError("the walk does not end");
	}

	@Test
	void walkFollowsThePathInBothDirections() {
		walks(TOWN, DOCK);
		walks(DOCK, TOWN);
	}

	@Test
	void shortWalkAndTownWithoutAPathNeedNoHelp() {
		assertEquals(Optional.empty(), PathWalk.next(PATH, new Pos(70, Y + 1, 95), DOCK));
		assertEquals(Optional.empty(), PathWalk.next(Set.of(), TOWN, DOCK));
	}

	@Test
	void walkAwayFromThePathNeedsNoHelp() {
		assertEquals(Optional.empty(), PathWalk.next(PATH, TOWN, new Pos(-60, Y + 1, -60)));
	}
}
