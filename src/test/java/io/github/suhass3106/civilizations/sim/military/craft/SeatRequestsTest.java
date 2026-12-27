package io.github.suhass3106.civilizations.sim.military.craft;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.military.craft.SeatRequests.Request;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SeatRequestsTest {
	private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-000000000001");
	private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-000000000002");
	private static final UUID CHARLIE = UUID.fromString("00000000-0000-0000-0000-000000000003");

	@Test
	void aRequestEndsAfterTenSeconds() {
		SeatRequests requests = new SeatRequests();
		assertTrue(requests.ask(ALICE, BOB, 7, "gunner", 0));
		assertTrue(requests.answer(BOB, true, 201).isEmpty());
	}

	@Test
	void oneRequestInFiveSeconds() {
		SeatRequests requests = new SeatRequests();
		assertTrue(requests.ask(ALICE, BOB, 7, "gunner", 10));
		Optional<Request> accepted = requests.answer(BOB, true, 20);
		assertTrue(accepted.isPresent());
		assertEquals(ALICE, accepted.get().from());
		assertFalse(requests.ask(ALICE, CHARLIE, 7, "loader", 109));
		assertTrue(requests.ask(ALICE, CHARLIE, 7, "loader", 110));
	}

	@Test
	void aPlayerWhoLeavesEndsTheRequest() {
		SeatRequests requests = new SeatRequests();
		assertTrue(requests.ask(ALICE, BOB, 7, "gunner", 0));
		requests.drop(ALICE);
		assertTrue(requests.answer(BOB, true, 10).isEmpty());

		assertTrue(requests.ask(ALICE, BOB, 7, "gunner", 100));
		requests.drop(BOB);
		assertTrue(requests.answer(BOB, true, 110).isEmpty());
	}
}
