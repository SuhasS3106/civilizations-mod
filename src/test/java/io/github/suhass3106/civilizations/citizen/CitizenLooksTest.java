package io.github.suhass3106.civilizations.citizen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.suhass3106.civilizations.sim.Job;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CitizenLooksTest {
	@Test
	void builderLooksLikeMason() {
		assertEquals("minecraft:mason", CitizenLooks.profession(Job.BUILDER, false, false, Optional.empty()));
	}

	@Test
	void traderKeepsItsProfession() {
		assertEquals("minecraft:librarian",
			CitizenLooks.profession(Job.TRADER, false, false, Optional.of("minecraft:librarian")));
	}

	@Test
	void traderWithoutDataIsNone() {
		assertEquals("minecraft:none", CitizenLooks.profession(Job.TRADER, false, false, Optional.empty()));
	}

	@Test
	void childIsNone() {
		assertEquals("minecraft:none", CitizenLooks.profession(Job.BUILDER, true, false, Optional.empty()));
	}

	@Test
	void idleNitwitIsNitwit() {
		assertEquals("minecraft:nitwit", CitizenLooks.profession(Job.IDLE, false, true, Optional.empty()));
	}

	@Test
	void idleIsNone() {
		assertEquals("minecraft:none", CitizenLooks.profession(Job.IDLE, false, false, Optional.empty()));
	}

	@Test
	void staffHasProfessionLook() {
		assertEquals("minecraft:librarian", CitizenLooks.profession(Job.STAFF, false, false, Optional.empty()));
	}

	@Test
	void guardLooksLikeArmorer() {
		assertEquals("minecraft:armorer", CitizenLooks.profession(Job.GUARD, false, false, Optional.empty()));
	}
}
