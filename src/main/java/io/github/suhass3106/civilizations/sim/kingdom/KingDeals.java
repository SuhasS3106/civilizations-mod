package io.github.suhass3106.civilizations.sim.kingdom;

import io.github.suhass3106.civilizations.sim.CivWorldState;
import io.github.suhass3106.civilizations.sim.Kingdom;
import io.github.suhass3106.civilizations.sim.Village;
import io.github.suhass3106.civilizations.sim.Villages;
import io.github.suhass3106.civilizations.sim.rail.RailDeal;
import io.github.suhass3106.civilizations.sim.rail.RailDeal.Party;
import io.github.suhass3106.civilizations.sim.rail.RailDeals;
import io.github.suhass3106.civilizations.sim.rail.RailSettings;
import io.github.suhass3106.civilizations.sim.rail.RailOrders;
import io.github.suhass3106.civilizations.sim.rail.RailPaths;
import io.github.suhass3106.civilizations.sim.military.Wars;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

public final class KingDeals {
	private KingDeals() {
	}

	static Optional<KingOrder> propose(CivWorldState state, Kingdom king, KingdomSettings settings) {
		if (state.rail.deals.stream().anyMatch(deal -> deal.stage == RailDeal.Stage.PROPOSED
				&& deal.party(king.id).isPresent())) {
			return Optional.empty();
		}
		for (int id : king.villageIds) {
			Optional<Village> mine = Villages.byId(state, id);
			if (mine.isEmpty() || mine.get().treasury.balance() <= KingTrade.RESERVE
					|| RailOrders.stationNodes(state, id).isEmpty()) {
				continue;
			}
			for (Kingdom other : state.kingdoms) {
				if (other.id == king.id || Relations.lower(king, other) < settings.proposalRelation()
						|| Relations.state(king, other) == RelationState.HOSTILE || Wars.atWar(state, king.id, other.id)) {
					continue;
				}
				for (int target : other.villageIds) {
					if (!RailOrders.stationNodes(state, target).isEmpty()
							&& Villages.byId(state, target).filter(town -> canTrade(mine.get(), town)).isPresent()
							&& !RailPaths.reachable(state.rail, id, target)
							&& (!RailOrders.hasDirectLine(state, id, target) || RailDeals.lineBetween(state, id, target).isPresent())) {
						return Optional.of(new KingOrder.Propose(id, target));
					}
				}
			}
		}
		return Optional.empty();
	}

	public static void answer(CivWorldState state, RailDeal deal, RailSettings settings) {
		List<Party> waiting = deal.parties.stream().filter(party -> !party.agreed()).toList();
		for (Party party : waiting) {
			Optional<Kingdom> king = Kingdoms.byId(state, party.kingdomId()).filter(kingdom -> !kingdom.playerRuled());
			if (king.isPresent() && state.rail.deals.contains(deal)) {
				KingOrders.reply(state, deal, king.get(), decide(state, deal, king.get(), settings), settings);
			}
		}
	}

	static KingOrder.Reply decide(CivWorldState state, RailDeal deal, Kingdom king, RailSettings settings) {
		Party party = deal.party(king.id).orElseThrow();
		boolean isCrossed = !deal.ends().contains(party);
		if (RailDeals.hasWar(state, deal) || RailDeals.hasHostility(state, deal)
				|| !isCrossed && !canTrade(state, deal, party)) {
			return new KingOrder.Refuse();
		}
		if (isCrossed && party.fee() == 0 && !isFriendlyToAll(state, deal, king)) {
			return new KingOrder.CrossingFee(settings.deals().crossingFee());
		}
		long available = spare(state, party);
		if (RailDeals.due(state, deal, king.id) <= available) {
			return new KingOrder.Accept();
		}
		if (isCrossed) {
			return new KingOrder.Refuse();
		}
		Optional<RailDeal> possible = RailDeals.affordableOffer(state, deal, party, available);
		if (possible.isEmpty()) {
			return new KingOrder.Refuse();
		}
		RailDeal offer = possible.get();
		boolean impossible = offer.ends().stream().filter(end -> end.kingdomId() != king.id && end.agreed())
			.anyMatch(end -> Kingdoms.byId(state, end.kingdomId()).filter(other -> !other.playerRuled()).isPresent()
				&& spare(state, end) < RailDeals.due(state, offer, end.kingdomId()));
		return impossible ? new KingOrder.Refuse() : new KingOrder.Counter(offer.party(king.id).orElseThrow().share());
	}

	public static KingOrder.Passage passage(Kingdom host, int guestId, int warId) {
		return new KingOrder.Passage(warId, host.relations.getOrDefault(guestId, 0) >= Relations.TRADE_AT);
	}

	public static KingOrder.SoldierVote vote(CivWorldState state, RailDeal deal, Kingdom king, boolean allowed) {
		return new KingOrder.SoldierVote(!allowed || isFriendlyToAll(state, deal, king));
	}

	private static boolean isFriendlyToAll(CivWorldState state, RailDeal deal, Kingdom king) {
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

	private static boolean canTrade(Village mine, Village theirs) {
		return KingTrade.canSupply(theirs, mine) || KingTrade.canSupply(mine, theirs);
	}

	private static boolean canTrade(CivWorldState state, RailDeal deal, Party own) {
		Optional<Village> mine = Villages.byId(state, own.villageId());
		Optional<Village> theirs = deal.ends().stream().filter(party -> party.kingdomId() != own.kingdomId())
			.findFirst().flatMap(party -> Villages.byId(state, party.villageId()));
		return mine.isPresent() && theirs.isPresent() && canTrade(mine.get(), theirs.get());
	}
}
