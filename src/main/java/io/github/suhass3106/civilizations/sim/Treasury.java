package io.github.suhass3106.civilizations.sim;

public final class Treasury {
	private long balance;

	public long balance() {
		return balance;
	}

	public void deposit(long coins) {
		if (coins < 0) {
			throw new IllegalArgumentException("negative deposit: " + coins);
		}
		balance += coins;
	}

	public boolean withdraw(long coins) {
		if (coins < 0 || coins > balance) {
			return false;
		}
		balance -= coins;
		return true;
	}

	public long withdrawUpTo(long coins) {
		long taken = Math.min(Math.max(coins, 0), balance);
		balance -= taken;
		return taken;
	}

	public long exchangeEmeralds(int emeralds, SimConfig config) {
		long coins = Math.max(emeralds, 0) * config.emeraldRate();
		deposit(coins);
		return coins;
	}

	public Treasury copy() {
		Treasury t = new Treasury();
		t.balance = balance;
		return t;
	}

	@Override
	public boolean equals(Object o) {
		return o instanceof Treasury t && balance == t.balance;
	}

	@Override
	public int hashCode() {
		return Long.hashCode(balance);
	}
}
