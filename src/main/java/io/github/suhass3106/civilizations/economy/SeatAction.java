package io.github.suhass3106.civilizations.economy;

public enum SeatAction {
	DEPOSIT,
	EXCHANGE,
	WITHDRAW,
	NONE;

	public static SeatAction of(boolean sneaking, boolean holdsCrowns, boolean holdsEmeralds, boolean mainHandEmpty) {
		if (holdsCrowns) {
			return DEPOSIT;
		}
		if (holdsEmeralds) {
			return EXCHANGE;
		}
		if (sneaking && mainHandEmpty) {
			return WITHDRAW;
		}
		return NONE;
	}

	public static long withdrawAmount(long balance, int stack) {
		return Math.min(balance, stack);
	}
}
