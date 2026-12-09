package io.github.suhass3106.civilizations.economy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SeatActionTest {
	@Test
	void crownsDepositEvenWhenSneaking() {
		assertEquals(SeatAction.DEPOSIT, SeatAction.of(true, true, false, false));
		assertEquals(SeatAction.DEPOSIT, SeatAction.of(false, true, false, false));
	}

	@Test
	void emeraldsExchange() {
		assertEquals(SeatAction.EXCHANGE, SeatAction.of(false, false, true, false));
		assertEquals(SeatAction.EXCHANGE, SeatAction.of(true, false, true, false));
	}

	@Test
	void sneakEmptyHandWithdraws() {
		assertEquals(SeatAction.WITHDRAW, SeatAction.of(true, false, false, true));
	}

	@Test
	void otherwiseNone() {
		assertEquals(SeatAction.NONE, SeatAction.of(false, false, false, true));
		assertEquals(SeatAction.NONE, SeatAction.of(true, false, false, false));
		assertEquals(SeatAction.NONE, SeatAction.of(false, false, false, false));
	}

	@Test
	void withdrawNeverExceedsBalance() {
		assertEquals(10, SeatAction.withdrawAmount(10, 64));
		assertEquals(64, SeatAction.withdrawAmount(500, 64));
		assertEquals(0, SeatAction.withdrawAmount(0, 64));
	}
}
