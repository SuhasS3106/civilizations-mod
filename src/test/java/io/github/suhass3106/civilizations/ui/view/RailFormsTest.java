package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.train.CarKind;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class RailFormsTest {
	private static final ViewPart.RailTerms TERMS = new ViewPart.RailTerms(2, 500, 256, 8);
	private static final ViewPart.StationRow ALPHA = new ViewPart.StationRow(1, "Alpha", 0, 0);
	private static final ViewPart.StationRow BETA = new ViewPart.StationRow(2, "Beta", 300, 400);
	private static final ViewPart.StationRow FAR = new ViewPart.StationRow(3, "Far", 1000, 0);

	private static ViewPart.LineRow line(int from, int to, EdgeStatus status) {
		return new ViewPart.LineRow(7, "", "", status, 0, 0, 0, List.of(), from, to, 45, 1);
	}

	private static ViewPart.LinesPart part(ViewPart.LineRow... lines) {
		return new ViewPart.LinesPart(List.of(lines), List.of(ALPHA, BETA, FAR), TERMS);
	}

	@Test
	void theLocomotiveIsFirst() {
		assertEquals(List.of(CarKind.LOCOMOTIVE, CarKind.WAGON, CarKind.COACH), RailForms.train(1, 1));
	}

	@Test
	void aTrainLongerThanThePlatformDoesNotFit() {
		ViewPart.LineRow line = line(1, 2, EdgeStatus.ACTIVE);
		assertTrue(RailForms.fits(line, RailForms.train(2, 0)));
		assertFalse(RailForms.fits(line, RailForms.train(4, 0)));
	}

	@Test
	void theEstimateUsesTheStraightDistance() {
		assertEquals(500, RailForms.distance(ALPHA, BETA));
		assertEquals(1000, RailForms.estimate(ALPHA, BETA, TERMS));
	}

	@Test
	void problemsAreFound() {
		assertEquals(Optional.of(RailForms.LineProblem.SAME_VILLAGE), RailForms.problem(part(), ALPHA, ALPHA));
		assertEquals(Optional.of(RailForms.LineProblem.ALREADY_LINKED),
			RailForms.problem(part(line(2, 1, EdgeStatus.BUILDING)), ALPHA, BETA));
		assertEquals(Optional.of(RailForms.LineProblem.TOO_FAR), RailForms.problem(part(), ALPHA, FAR));
		assertEquals(Optional.empty(), RailForms.problem(part(line(1, 2, EdgeStatus.FAILED)), ALPHA, BETA));
	}
}
