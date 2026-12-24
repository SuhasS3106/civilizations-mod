package io.github.suhass3106.civilizations.military.bench;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.military.bench.TickSections.Section;
import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;

class TickSectionsTest {
	private static final long MS = 1_000_000L;

	private final AtomicLong clock = new AtomicLong();
	private final TickSections sections = new TickSections(clock::get);

	private void spend(Section section, long milliseconds) {
		sections.time(section, () -> clock.addAndGet(milliseconds * MS));
	}

	@Test
	void percentilesOfAKnownList() {
		for (int tick = 1; tick <= 100; tick++) {
			spend(Section.HITS, tick);
			sections.endTick();
		}
		EnumSet<Section> hits = EnumSet.of(Section.HITS);
		assertEquals(50.0, sections.percentile(hits, 50));
		assertEquals(95.0, sections.percentile(hits, 95));
		assertEquals(100.0, sections.percentile(hits, 100));
	}

	@Test
	void ticksWithoutASectionCountAsZero() {
		for (int tick = 0; tick < 100; tick++) {
			if (tick < 4) {
				spend(Section.BLASTS, 10);
			}
			sections.endTick();
		}
		assertEquals(0.0, sections.percentile(EnumSet.of(Section.BLASTS), 95));
		assertEquals(10.0, sections.percentile(EnumSet.of(Section.BLASTS), 100));
	}

	@Test
	void theCurrentTickStartsAtZeroAfterTheEndOfATick() {
		spend(Section.HITS, 10);
		spend(Section.ARROWS, 5);
		assertEquals(15.0, sections.current(EnumSet.of(Section.HITS, Section.ARROWS)));
		sections.endTick();
		assertEquals(0.0, sections.current(EnumSet.of(Section.HITS, Section.ARROWS)));
	}

	@Test
	void sectionsOfOneTickAreAddedBeforeThePercentile() {
		spend(Section.HITS, 10);
		sections.endTick();
		spend(Section.ARROWS, 10);
		sections.endTick();
		assertEquals(10.0, sections.percentile(EnumSet.of(Section.HITS, Section.ARROWS), 100));
	}
}
