package io.github.suhass3106.civilizations.ui.view;

import io.github.suhass3106.civilizations.sim.DayAccount;
import java.util.List;

public final class Meters {
	public enum Tier {
		POSITIVE,
		ACCENT,
		NEGATIVE
	}

	private Meters() {
	}

	public static int percent(long part, long whole) {
		if (whole <= 0) {
			return part > 0 ? 100 : 0;
		}
		return (int) Math.max(0, Math.min(100, part * 100 / whole));
	}

	public static Tier approvalTier(double approval, double strikeThreshold) {
		if (approval >= strikeThreshold + 50) {
			return Tier.POSITIVE;
		}
		return approval > strikeThreshold ? Tier.ACCENT : Tier.NEGATIVE;
	}

	public static int[] ledgerBars(List<DayAccount> ledger, int maxHeight) {
		long largest = ledger.stream().mapToLong(d -> Math.abs(d.net())).max().orElse(0);
		int[] bars = new int[ledger.size()];
		if (largest == 0) {
			return bars;
		}
		for (int i = 0; i < bars.length; i++) {
			bars[i] = (int) (ledger.get(i).net() * maxHeight / largest);
		}
		return bars;
	}
}
