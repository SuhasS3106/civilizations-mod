package io.github.suhass3106.civilizations.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class PayloadGuardTest {
	private final PayloadGuard guard = new PayloadGuard();

	@Test
	void aPlayerHasALimitForEachSecond() {
		UUID player = new UUID(0, 1);
		for (int i = 0; i < PayloadGuard.MAX_PER_SECOND; i++) {
			assertTrue(guard.allowRate(player, 5_000));
		}
		assertFalse(guard.allowRate(player, 5_999));
		assertTrue(guard.allowRate(player, 6_000));
	}

	@Test
	void playersWhoAreSilentAreForgotten() {
		for (int player = 0; player < 100; player++) {
			guard.allowRate(new UUID(0, player), 1_000L * player);
			guard.logThrottled(new UUID(0, player), "test", 100_000L * (player + 1));
		}
		assertEquals(1, guard.rememberedPlayers());
	}
}
