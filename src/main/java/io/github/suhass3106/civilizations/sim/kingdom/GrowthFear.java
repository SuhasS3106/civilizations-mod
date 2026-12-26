package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.kingdom.war.WarDifficulty;
import java.util.Optional;

public final class GrowthFear {
	public static final int MINIMUM_SETTLEMENTS = 4;
	public static final double MULTIPLE = 2.0;
	public static final double RANGE = 1500.0;

	private GrowthFear() {
	}

	public static boolean growsQuickly(CivWorldState state, Kingdom kingdom) {
		int size = kingdom.villageIds.size();
		if (size < MINIMUM_SETTLEMENTS) {
			return false;
		}
		long others = state.kingdoms.stream().filter(k -> k.id != kingdom.id).count();
		if (others == 0) {
			return false;
		}
		double mean = state.kingdoms.stream()
			.filter(k -> k.id != kingdom.id)
			.mapToInt(k -> k.villageIds.size())
			.average()
			.orElse(0.0);
		return size >= MULTIPLE * mean;
	}

	public static int change(CivWorldState state, Kingdom a, Kingdom b) {
		if (a.id == b.id || a.playerRuled()) {
			return 0;
		}
		int fear = WarDifficulty.of(state).fear();
		if (fear == 0) {
			return 0;
		}
		if (fears(state, a, b)) {
			return -fear;
		}
		if (!b.playerRuled()) {
			for (Kingdom large : state.kingdoms) {
				if (large.id != a.id && large.id != b.id
						&& fears(state, a, large) && fears(state, b, large)) {
					return fear;
				}
			}
		}
		return 0;
	}

	private static boolean fears(CivWorldState state, Kingdom observer, Kingdom large) {
		return !observer.playerRuled()
			&& growsQuickly(state, large)
			&& Relations.state(observer, large) != RelationState.ALLIANCE
			&& near(state, observer, large);
	}

	private static boolean near(CivWorldState state, Kingdom a, Kingdom b) {
		Optional<Village> capA = Villages.byId(state, a.capitalId);
		Optional<Village> capB = Villages.byId(state, b.capitalId);
		return capA.isPresent() && capB.isPresent()
			&& capA.get().centre.horizontalDistance(capB.get().centre) <= RANGE;
	}
}
