package io.github.suhass3106.civilizations.realm;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.realm.BorderTitles.Announcement;
import io.github.suhass3106.civilizations.realm.BorderTitles.Tracker;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BorderTitlesTest {
	@Test
	void borderTitleDoesNotRepeat() {
		Tracker tracker = new Tracker();
		assertEquals(Optional.empty(), tracker.update(0L, BorderTitles.WILDERNESS, ""));
		assertEquals(Optional.empty(), tracker.update(10L, "k:1", "Arden"));
		assertEquals(Optional.empty(), tracker.update(20L, "k:1", "Arden"));
		Optional<Announcement> first = tracker.update(30L, "k:1", "Arden");
		assertEquals(Optional.of(new Announcement("k:1", "civilizations.territory.kingdom", "Arden")), first);
		assertEquals(Optional.empty(), tracker.update(40L, "k:1", "Arden"));
		assertEquals(Optional.empty(), tracker.update(100L, "k:1", "Arden"));
	}

	@Test
	void briefVisitDoesNotFlicker() {
		Tracker tracker = new Tracker();
		tracker.update(0L, BorderTitles.WILDERNESS, "");
		tracker.update(10L, "k:1", "Arden");
		tracker.update(30L, "k:1", "Arden");
		assertEquals(Optional.empty(), tracker.update(40L, "k:2", "Beren"));
		assertEquals(Optional.empty(), tracker.update(50L, "k:1", "Arden"));
		assertEquals(Optional.empty(), tracker.update(70L, "k:1", "Arden"));
	}

	@Test
	void leavingToWildernessShowsTitleAfter20Ticks() {
		Tracker tracker = new Tracker();
		tracker.update(0L, BorderTitles.WILDERNESS, "");
		tracker.update(10L, "k:1", "Arden");
		assertTrue(tracker.update(30L, "k:1", "Arden").isPresent());
		assertEquals(Optional.empty(), tracker.update(40L, BorderTitles.WILDERNESS, ""));
		assertEquals(Optional.empty(), tracker.update(50L, BorderTitles.WILDERNESS, ""));
		Optional<Announcement> wilderness = tracker.update(60L, BorderTitles.WILDERNESS, "");
		assertEquals(Optional.of(new Announcement(BorderTitles.WILDERNESS, "civilizations.territory.wilderness", "")),
			wilderness);
		assertEquals(Optional.empty(), tracker.update(80L, BorderTitles.WILDERNESS, ""));
	}
}
