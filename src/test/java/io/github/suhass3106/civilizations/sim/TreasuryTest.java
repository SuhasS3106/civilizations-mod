package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TreasuryTest {
	@Test
	void withdrawMoreThanBalanceIsRefused() {
		Treasury t = new Treasury();
		t.deposit(10);
		assertFalse(t.withdraw(11));
		assertEquals(10, t.balance());
	}

	@Test
	void withdrawWithinBalanceSucceeds() {
		Treasury t = new Treasury();
		t.deposit(10);
		assertTrue(t.withdraw(10));
		assertEquals(0, t.balance());
	}

	@Test
	void withdrawUpToStopsAtZero() {
		Treasury t = new Treasury();
		t.deposit(3);
		assertEquals(3, t.withdrawUpTo(5));
		assertEquals(0, t.balance());
	}

	@Test
	void emeraldsExchangeAtRate() {
		Treasury t = new Treasury();
		assertEquals(15, t.exchangeEmeralds(3, SimConfig.defaults()));
		assertEquals(15, t.balance());
	}

	@Test
	void negativeAmountsAreRejected() {
		Treasury t = new Treasury();
		t.deposit(5);
		assertFalse(t.withdraw(-1));
		org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class, () -> t.deposit(-1));
		assertEquals(5, t.balance());
	}
}
