package io.github.suhass3106.civilizations.sim;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.suhass3106.civilizations.sim.kingdom.ComplexSettings;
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
	void depositNearTheLimitSaturatesInsteadOfWrapping() {
		Treasury t = new Treasury();
		t.deposit(Long.MAX_VALUE - 1);
		t.deposit(5);
		assertEquals(Long.MAX_VALUE, t.balance());
		t.deposit(Long.MAX_VALUE);
		assertEquals(Long.MAX_VALUE, t.balance());
	}

	@Test
	void canDepositSaysWhetherTheCoinsFit() {
		Treasury t = new Treasury();
		t.deposit(Long.MAX_VALUE - 5);
		assertTrue(t.canDeposit(5));
		assertFalse(t.canDeposit(6));
	}

	@Test
	void hugeEmeraldRateSaturatesInsteadOfWrapping() {
		SimConfig config = new SimConfig(2, 1.5, 1, 1, 2, 1.0, 40, 20, 0.25, 0.05,
			SimConfig.defaults().approvalWeights(), 5, 0.25, Long.MAX_VALUE, 100, 100, 10, 10, 256, 64, 3, 32, 10, 5, -10, 1, 15, 60, 15, 10, 15, 2, 0.9, 3, 50, 2000, 64, 96, ComplexSettings.defaults());
		Treasury t = new Treasury();
		t.exchangeEmeralds(64, config);
		assertEquals(Long.MAX_VALUE, t.balance());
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
