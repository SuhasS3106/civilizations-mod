package io.github.suhass3106.civilizations.sim.show;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.show.PartBudget.Candidate;
import io.github.suhass3106.civilizations.sim.show.PartMove.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PartMoveTest {
	private static final BuildingShow WORKS = new BuildingShow(Activity.WORKING, 4, 0);
	private static final double EXACT = 1e-6;

	private long tick = 5000;

	private void run(PartClock clock, PartMove move, BuildingShow show, int ticks) {
		for (int i = 0; i < ticks; i++) {
			clock.tick(move, show, tick++);
		}
	}

	private static PartPlace place(PartClock clock, PartMove move) {
		return move.place().apply(clock.at(1, 0, 0, 0));
	}

	@Test
	void damageStopsAConstantPart() {
		PartMove wheel = PartMove.turns(Axis.X, 10);
		PartClock clock = new PartClock();
		run(clock, wheel, BuildingShow.IDLE, 10);
		double before = place(clock, wheel).turnX();
		run(clock, wheel, BuildingShow.IDLE, 10);
		double after = place(clock, wheel).turnX();
		assertTrue(after != before);
		run(clock, wheel, BuildingShow.DAMAGED, 30);
		assertEquals(after, place(clock, wheel).turnX(), EXACT);
	}

	@Test
	void allPlayersSeeTheSameAngleOfAConstantPart() {
		PartMove wheel = PartMove.turns(Axis.X, 10);
		PartClock early = new PartClock();
		run(early, wheel, BuildingShow.IDLE, 77);
		PartClock late = new PartClock();
		late.tick(wheel, BuildingShow.IDLE, tick - 1);
		assertEquals(place(early, wheel), place(late, wheel));
	}

	@Test
	void workPartStopsSlowlyAndThenRests() {
		PartMove saw = PartMove.turnsAtWork(Axis.Z, 10);
		PartClock clock = new PartClock();
		run(clock, saw, WORKS, 100);
		double working = place(clock, saw).turnZ();
		run(clock, saw, BuildingShow.IDLE, 10);
		assertTrue(place(clock, saw).turnZ() > working);
		run(clock, saw, BuildingShow.IDLE, 60);
		double still = place(clock, saw).turnZ();
		run(clock, saw, BuildingShow.IDLE, 60);
		assertEquals(still, place(clock, saw).turnZ(), EXACT);
	}

	@Test
	void crateMakesOneTripForAChangeAndNoneForAnOldChange() {
		PartMove hoist = PartMove.hoist(5);
		PartClock clock = new PartClock();
		run(clock, hoist, new BuildingShow(Activity.WORKING, 4, 900), 40);
		assertEquals(PartPlace.REST, place(clock, hoist));
		run(clock, hoist, new BuildingShow(Activity.WORKING, 4, 950), 10);
		assertTrue(place(clock, hoist).moveY() < 0);
		run(clock, hoist, new BuildingShow(Activity.WORKING, 4, 990), PartMove.TRIP_TICKS + 5);
		assertEquals(PartPlace.REST, place(clock, hoist));
	}

	@Test
	void signalArmGoesUpInTwoSeconds() {
		PartMove arm = PartMove.raised(Axis.Z, 0, 45, show -> (show.pose() & TownShow.SIGNAL_ARM_UP) != 0);
		PartClock clock = new PartClock();
		run(clock, arm, BuildingShow.IDLE, 5);
		assertEquals(0, place(clock, arm).turnZ(), EXACT);
		run(clock, arm, new BuildingShow(Activity.IDLE, 0, 1), 20);
		assertEquals(22.5, place(clock, arm).turnZ(), 1);
		run(clock, arm, new BuildingShow(Activity.IDLE, 0, 1), 30);
		assertEquals(45, place(clock, arm).turnZ(), EXACT);
	}

	@Test
	void clockHandsShowTheTime() {
		PartMoment sunrise = new PartMoment(0, 0, 0, 0, 0, false, 0, 0, 0, 0);
		PartMoment noon = new PartMoment(0, 0, 0, 0, 0, false, 0, 6000, 0, 0);
		assertEquals(180, PartMove.hourHand(Axis.Z).place().apply(sunrise).turnZ(), EXACT);
		assertEquals(0, PartMove.hourHand(Axis.Z).place().apply(noon).turnZ(), EXACT);
		assertEquals(0, PartMove.minuteHand(Axis.Z).place().apply(noon).turnZ(), EXACT);
	}

	@Test
	void theNearestPartsWin() {
		List<Candidate<Integer>> all = new ArrayList<>();
		for (int i = 0; i < 60; i++) {
			all.add(new Candidate<>(i, 60 - i, 100, 128));
		}
		Set<Integer> drawn = PartBudget.nearest(all);
		assertEquals(PartBudget.MAX_PARTS, drawn.size());
		assertTrue(drawn.contains(59));
		assertEquals(Set.of(1), PartBudget.nearest(List.of(new Candidate<>(1, 5, 7000, 128), new Candidate<>(2, 6, 7000, 128),
			new Candidate<>(3, 100, 10, 64))));
	}
}
