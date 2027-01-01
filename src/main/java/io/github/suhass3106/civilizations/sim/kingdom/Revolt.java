package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Citizen;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.PlayerRef;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.VillageKind;
import io.github.suhass3106.civilizations.sim.Villages;
import java.util.Comparator;
import java.util.Optional;

public final class Revolt {
	public static final double SAFE_APPROVAL = 15;
	public static final int REVOLT_DAYS = 5;
	public static final int EXILE_REPUTATION = -100;
	private static final String CROWN_LOST_NOTICE = "crown-lost";
	private static final double FULL_APPROVAL = 100;

	private Revolt() {
	}

	public static Optional<PlayerRef> daily(CivWorldState state, Kingdom kingdom) {
		if (!kingdom.playerRuled()) {
			return Optional.empty();
		}
		if (meanApproval(state, kingdom) >= SAFE_APPROVAL) {
			kingdom.unrestDays = 0;
			return Optional.empty();
		}
		kingdom.unrestDays++;
		if (kingdom.unrestDays < REVOLT_DAYS) {
			return Optional.empty();
		}
		return Optional.ofNullable(overthrow(state, kingdom));
	}

	static double meanApproval(CivWorldState state, Kingdom kingdom) {
		double weighted = 0;
		long weight = 0;
		for (Village v : kingdom.villageIds.stream().flatMap(id -> Villages.byId(state, id).stream()).toList()) {
			if (!v.kind.has(VillageKind.Trait.HAS_CIVILIANS)) {
				continue;
			}
			long citizens = v.citizens.stream().filter(c -> !c.dead).count();
			weighted += v.approval.value() * citizens;
			weight += citizens;
		}
		return weight == 0 ? FULL_APPROVAL : weighted / weight;
	}

	public static PlayerRef overthrow(CivWorldState state, Kingdom kingdom) {
		if (kingdom.rulers.isEmpty()) {
			return null;
		}
		PlayerRef former = kingdom.rulers.get(0);
		for (PlayerRef ruler : kingdom.rulers) {
			kingdom.exiles.add(ruler);
			kingdom.reputation.put(ruler, EXILE_REPUTATION);
			kingdom.pendingNotices.add(crownLostNotice(ruler));
		}
		kingdom.rulers.clear();
		kingdom.unrestDays = 0;
		kingdom.npcKingId = oldestAdult(state, kingdom).orElse(null);
		return former;
	}

	public static String crownLostNotice(PlayerRef ruler) {
		return CROWN_LOST_NOTICE + ":" + ruler.id();
	}

	private static Optional<Integer> oldestAdult(CivWorldState state, Kingdom kingdom) {
		return Villages.byId(state, kingdom.capitalId)
			.flatMap(v -> v.citizens.stream()
				.filter(Citizen::livingAdult)
				.min(Comparator.comparingInt(c -> c.id)))
			.map(c -> c.id);
	}
}
