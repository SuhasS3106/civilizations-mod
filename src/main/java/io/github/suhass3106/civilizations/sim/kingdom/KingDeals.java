package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.RailDeal;
import io.github.suhass3106.civilizations.sim.rail.RailDeal.Party;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class KingDeals {
	private static final int FAIR_SHARE = 50;
	private static final int WHOLE = 100;

	private KingDeals() {
	}

	public static void answer(CivWorldState state, RailDeal deal, RailSettings settings) {
		List<Party> waiting = deal.parties.stream().filter(party -> !party.agreed()).toList();
		for (Party party : waiting) {
			Optional<Kingdom> king = Kingdoms.byId(state, party.kingdomId()).filter(kingdom -> !kingdom.playerRuled());
			if (king.isPresent() && state.rail.deals.contains(deal)) {
				answer(state, deal, king.get(), settings);
			}
		}
	}

	private static void answer(CivWorldState state, RailDeal deal, Kingdom king, RailSettings settings) {
		Party party = deal.party(king.id).orElseThrow();
		boolean isCrossed = !deal.ends().contains(party);
		if (others(state, deal, king).anyMatch(other -> Relations.state(king, other) == RelationState.HOSTILE)) {
			RailDeals.refuse(state, deal.id, king.id);
		} else if (isCrossed && party.fee() == 0 && !isFriendlyToAll(state, deal, king)) {
			RailDeals.askFee(state, deal.id, king.id, settings.deals().crossingFee());
		} else if (!isCrossed && !canTrade(state, deal, party)) {
			RailDeals.refuse(state, deal.id, king.id);
		} else if (canPay(state, deal, party) && (isCrossed || party.share() <= FAIR_SHARE)) {
			RailDeals.accept(state, deal.id, king.id, settings);
		} else if (!isCrossed && highestShare(state, deal, party) > 0 && highestShare(state, deal, party) < party.share()) {
			RailDeals.setShare(state, deal.id, king.id, king.id, highestShare(state, deal, party));
		} else {
			RailDeals.refuse(state, deal.id, king.id);
		}
	}

	public static boolean allowsPassage(Kingdom host, int guestId) {
		return host.relations.getOrDefault(guestId, 0) >= Relations.TRADE_AT;
	}

	public static boolean isFriendlyToAll(CivWorldState state, RailDeal deal, Kingdom king) {
		return others(state, deal, king).allMatch(other -> king.relations.getOrDefault(other.id, 0) >= 0);
	}

	private static Stream<Kingdom> others(CivWorldState state, RailDeal deal, Kingdom king) {
		return deal.parties.stream().filter(party -> party.kingdomId() != king.id)
			.flatMap(party -> Kingdoms.byId(state, party.kingdomId()).stream());
	}

	private static long spare(CivWorldState state, Party party) {
		return RailDeals.payer(state, party)
			.map(village -> Math.max(0, village.treasury.balance() - KingTrade.RESERVE)).orElse(0L);
	}

	private static boolean canPay(CivWorldState state, RailDeal deal, Party party) {
		return RailDeals.due(state, deal, party.kingdomId()) <= spare(state, party);
	}

	private static int highestShare(CivWorldState state, RailDeal deal, Party party) {
		long total = RailDeals.total(state, deal);
		return total == 0 ? FAIR_SHARE : (int) Math.min(FAIR_SHARE, spare(state, party) * WHOLE / total);
	}

	private static boolean canTrade(CivWorldState state, RailDeal deal, Party own) {
		Optional<Village> mine = Villages.byId(state, own.villageId());
		Optional<Village> theirs = deal.ends().stream().filter(party -> party.kingdomId() != own.kingdomId())
			.findFirst().flatMap(party -> Villages.byId(state, party.villageId()));
		return mine.isPresent() && theirs.isPresent()
			&& (KingTrade.canSupply(theirs.get(), mine.get()) || KingTrade.canSupply(mine.get(), theirs.get()));
	}
}
