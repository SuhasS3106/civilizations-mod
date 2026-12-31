package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.rail.Vec3d;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PosTest {
	@Test
	void theMiddleOfABlockIsInThatBlock() {
		Pos block = new Pos(-3, 64, 7);
		assertEquals(new Vec3d(-2.5, 64, 7.5), block.middle());
		assertEquals(block, Pos.containing(block.middle()));
	}

	@Test
	void theCircleStartsInTheEastAndGoesToTheSouth() {
		Pos centre = new Pos(100, 64, -20);
		assertEquals(List.of(new Pos(110, 64, -20), new Pos(100, 64, -10), new Pos(90, 64, -20), new Pos(100, 64, -30)),
			centre.circle(10, 4).toList());
	}

	@Test
	void blocksAboveEachOtherAreOneColumn() {
		assertEquals(Set.of(new Pos(1, 0, 2), new Pos(3, 0, 2)),
			Pos.columns(List.of(new Pos(1, 64, 2), new Pos(1, 70, 2), new Pos(3, -5, 2))));
	}
}
