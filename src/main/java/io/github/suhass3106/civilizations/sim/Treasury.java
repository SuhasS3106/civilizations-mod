package io.github.suhass3106.civilizations.sim;

public final class Treasury {
	private long balance;

	public long balance() {
		return balance;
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
