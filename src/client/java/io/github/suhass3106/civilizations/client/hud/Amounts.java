package io.github.suhass3106.civilizations.client.hud;

import java.util.Locale;

public final class Amounts {
	private static final long SHORT_FROM = 100_000;
	private static final long THOUSAND = 1_000;
	private static final long MILLION = 1_000_000;

	private Amounts() {
	}

	public static String compact(long amount) {
		if (amount < SHORT_FROM) {
			return full(amount);
		}
		return amount < MILLION ? amount / THOUSAND + "K"
			: String.format(Locale.ROOT, "%.1fM", Math.floor(amount / (double) (MILLION / 10)) / 10);
	}

	public static String full(long amount) {
		return String.format(Locale.ROOT, "%,d", amount);
	}

	public static String signed(long amount) {
		return amount == 0 ? "0" : String.format(Locale.ROOT, "%+,d", amount);
	}
}
