package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.craft.CraftMoves.Step;
import org.junit.jupiter.api.Test;

class CraftMovesTest {
	private static final int LONG = 200;

	private static CraftMoves after(int ticks, Step step) {
		CraftMoves moves = new CraftMoves();
		for (int i = 0; i < ticks; i++) {
			moves.tick(step);
		}
		return moves;
	}

	@Test
	void stillCraftWithoutPowerDoesNotMoveItsParts() {
		assertEquals(CraftMoves.View.STILL, after(LONG, new Step(0, 0, 0, 0, 0, 0, false)).view(1));
	}

	@Test
	void wheelsKeepTheTravelledDistance() {
		assertEquals(5, after(10, new Step(0.5, 0, 0, 0, 0, 0, false)).view(1).distance(), 1e-4);
		assertEquals(-5, after(10, new Step(-0.5, 0, 0, 0, 0, 0, false)).view(1).distance(), 1e-4);
	}

	@Test
	void gearGoesInOnlyHighAboveTheGround() {
		assertEquals(1, after(LONG, new Step(1, 0, 20, 1, 0, 0, false)).view(1).gear());
		assertEquals(0, after(LONG, new Step(1, 0, 3, 1, 0, 0, false)).view(1).gear());
	}

	@Test
	void turretTurnsTheShortWayToTheLook() {
		CraftMoves moves = after(LONG, new Step(0, 0, 0, 0, 170, 0, false));
		for (int i = 0; i < LONG; i++) {
			moves.tick(new Step(0, 0, 0, 0, -170, 0, false));
		}
		assertEquals(190, moves.view(1).aimYaw(), 1e-3);
	}

	@Test
	void rampOpensAtTheShoreAndClosesAtSea() {
		CraftMoves moves = after(LONG, new Step(0, 0, 0, 0, 0, 0, true));
		assertEquals(1, moves.view(1).ramp());
		moves.tick(new Step(0, 0, 0, 0, 0, 0, false));
		assertTrue(moves.view(1).ramp() < 1);
	}

	@Test
	void viewLiesBetweenTwoTicks() {
		CraftMoves moves = after(2, new Step(1, 0, 0, 0, 0, 0, false));
		assertEquals(1.5, moves.view(0.5F).distance(), 1e-4);
	}
}
