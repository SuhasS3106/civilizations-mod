package io.github.suhass3106.civilizations.sim.economy;

import io.github.suhass3106.civilizations.sim.Village;

public final class Energy {
	public static final long LIMIT = 6600;

	public enum Source {
		WOOD(1),
		LAVA_BUCKET(66);

		private final long units;

		Source(long units) {
			this.units = units;
		}

		public long units() {
			return units;
		}
	}

	private Energy() {
	}

	public static void store(Village village, Source source) {
		village.energy = Math.min(LIMIT, village.energy + source.units());
	}
}
