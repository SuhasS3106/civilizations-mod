package io.github.suhass3106.civilizations.ui.view;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Building;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Job;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.construction.ConstructionJob;
import io.github.suhass3106.civilizations.sim.construction.Effects;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class HintsTest {
	@Test
	void orderAfterCrown() {
		Village v = RealmViewsTest.village();
		assertEquals(Optional.of("open_screen"), Hints.next(v, Set.of()));
		assertEquals(Optional.of("build_town_hall"), Hints.next(v, Set.of("open_screen")));
	}

	@Test
	void buildersHintWhenJobHasNoBuilder() {
		Village v = RealmViewsTest.village();
		Building hall = RealmViewsTest.townHall(v);
		v.constructionQueue.add(new ConstructionJob(9, ConstructionJob.Type.BUILD, hall, Effects.NONE, List.of()));
		assertEquals(Optional.of("builders"), Hints.next(v, Set.of("open_screen", "build_town_hall")));
		Citizen builder = new Citizen(v.newId(), "B", false, false);
		builder.job = Job.BUILDER;
		v.citizens.add(builder);
		assertEquals(Optional.of("seat_moved"), Hints.next(v, Set.of("open_screen", "build_town_hall")));
	}

	@Test
	void noHintForUnclaimed() {
		Village v = RealmViewsTest.village();
		v.status = Village.Status.UNCLAIMED;
		assertEquals(Optional.empty(), Hints.next(v, Set.of()));
	}

	@Test
	void growthHintAfterFirstGrowthJob() {
		Village v = RealmViewsTest.village();
		Set<String> seen = Set.of("open_screen", "build_town_hall", "seat_moved", "houses_and_field", "upgrade_town_hall");
		RealmViewsTest.townHall(v);
		RealmViewsTest.house(v, false);
		v.autoGrowth = true;
		assertEquals(Optional.empty(), Hints.next(v, seen));
		v.growthJobId = 4;
		assertEquals(Optional.of("growth"), Hints.next(v, seen));
		v.autoGrowth = false;
		assertEquals(Optional.empty(), Hints.next(v, seen));
	}

	@Test
	void seenHintsAreSkipped() {
		Village v = RealmViewsTest.village();
		RealmViewsTest.townHall(v);
		Set<String> seen = Set.of("open_screen", "build_town_hall", "seat_moved");
		assertEquals(Optional.of("houses_and_field"), Hints.next(v, seen));
		RealmViewsTest.house(v, false);
		RealmViewsTest.house(v, false);
		assertEquals(Optional.of("upgrade_town_hall"), Hints.next(v, seen));
	}
}
