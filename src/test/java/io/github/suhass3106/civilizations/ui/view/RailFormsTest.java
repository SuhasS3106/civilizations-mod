package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.rail.EdgeStatus;
import io.github.suhass3106.civilizations.sim.rail.Joints;
import io.github.suhass3106.civilizations.sim.rail.LineQuote;
import io.github.suhass3106.civilizations.sim.rail.Range;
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
		return line(from, to, status, 0, false);
	}

	private static ViewPart.LineRow line(int from, int to, EdgeStatus status, double length, boolean isABranch) {
		return new ViewPart.LineRow(7, "", "", status, 0, length, 0, List.of(), from, to, 45, true, 1, 0, false,
			List.of(), false, isABranch, 0);
	}

	private static ViewPart.LinesPart part(ViewPart.LineRow... lines) {
		return new ViewPart.LinesPart(List.of(lines), List.of(ALPHA, BETA, FAR), TERMS, List.of());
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
	void stopsAreAddedRemovedAndMoved() {
		assertEquals(List.of(1, 2, 3), RailForms.withStop(List.of(1, 2), 3));
		assertEquals(List.of(1, 3), RailForms.withoutStop(List.of(1, 2, 3), 1));
		assertEquals(List.of(2, 1, 3), RailForms.earlier(List.of(1, 2, 3), 1));
		assertEquals(List.of(1, 2, 3), RailForms.earlier(List.of(1, 2, 3), 0));
	}

	@Test
	void distanceIsTheStraightDistance() {
		assertEquals(500, RailForms.distance(ALPHA, BETA));
	}

	private static Optional<String> note(int tracks, double length, Range... joints) {
		return RailForms.quoteNote(line(1, 2, EdgeStatus.QUOTED, length, false),
			new LineQuote(tracks, 0, 0, 0, 0, 1, new Joints(List.of(joints))));
	}

	@Test
	void anOfferForABranchTellsThatItJoinsALine() {
		assertEquals(Optional.of("civilizations.rail.note.branch"),
			RailForms.quoteNote(line(1, 2, EdgeStatus.QUOTED, 2400, true),
				new LineQuote(1, 0, 0, 0, 0, 1, new Joints(List.of()))));
	}

	@Test
	void anOfferTellsAboutTheBridgeAndThePlacesToPass() {
		assertEquals(Optional.of("civilizations.rail.note.keeps_bridge"), note(2, 2400, new Range(40, 160)));
		assertEquals(Optional.of("civilizations.rail.note.places_to_pass"),
			note(1, 2400, new Range(0, 900), new Range(1100, 2400)));
		assertEquals(Optional.of("civilizations.rail.note.no_place_to_pass"), note(1, 2400));
		assertEquals(Optional.empty(), note(1, 600));
		assertEquals(Optional.empty(), note(2, 2400));
	}

	@Test
	void anOfferTellsAboutTheWiderBridge() {
		assertEquals(Optional.of("civilizations.rail.note.wider_bridge"),
			RailForms.quoteNote(line(1, 2, EdgeStatus.QUOTED, 600, false),
				new LineQuote(1, 0, 0, 0, 0, 1, Joints.NONE, 2)));
	}

	@Test
	void quotePartsSkipZeros() {
		assertEquals(List.of(new RailForms.QuotePart("civilizations.rail.part.track", 1648),
				new RailForms.QuotePart("civilizations.rail.part.earthwork", 860)),
			RailForms.quoteParts(new LineQuote(1, 1648, 860, 0, 0, 1, Joints.NONE)));
	}

	@Test
	void expiryRoundsUpToWholeHours() {
		assertEquals(12, RailForms.hoursLeft(12_000));
		assertEquals(1, RailForms.hoursLeft(1));
		assertEquals(0, RailForms.hoursLeft(0));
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
